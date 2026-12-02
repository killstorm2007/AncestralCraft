package com.ancestralcraft.entity.hidra;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.limbo.LimboArenaJefe;
import com.ancestralcraft.limbo.LimboAtalayaGenerator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * IA de combate de la hidra: elige objetivo, se mueve y ejecuta los ataques de cada fase.
 * Fase 1 en el suelo (garras, mordidas, aliento en cono); fase 2 alterna vuelo con bolas de
 * aliento y picado; fase 3 (furia) en el suelo, más rápida, todas las cabezas en cono y coletazo.
 */
final class AtaquesHidra {

    // Daños (ya multiplicados x1,5 sobre la primera propuesta).
    private static final float DANO_GARRAS = 27F;
    private static final float DANO_MORDIDA = 15F;
    private static final float DANO_CONO = 6F;
    private static final float DANO_PICADO = 24F;
    private static final float DANO_COLETAZO = 20F;
    // Tiempos (ticks).
    private static final int ESPERA_GARRAS = 40;
    private static final int ESPERA_MORDIDA = 30;
    private static final int ESPERA_CONO = 120;
    private static final int DURACION_CONO = 60;
    private static final int PULSO_CONO = 10;
    private static final int VUELO_FASE2 = 200;
    private static final int SUELO_FASE2 = 160;
    private static final int ESPERA_BOLA = 30;
    private static final int ESPERA_COLETAZO = 160;
    private static final int ESPERA_RUGIDO = 200;
    // Distancias (bloques).
    private static final double ALCANCE_GARRAS = 4.0;
    private static final double ALCANCE_MORDIDA = 4.5;
    private static final double CONO_MIN = 5.0;
    private static final double CONO_MAX = 16.0;
    private static final double LARGO_CONO = 8.0;
    private static final double ANGULO_CONO = Math.cos(Math.toRadians(30));
    private static final double RADIO_PICADO = 4.0;
    private static final double RADIO_COLETAZO = 6.0;
    private static final double RADIO_CIRCULO = 64.0;                  // entre las islas aéreas
    private static final int ALTURA_VUELO = 14;
    private static final double LIMITE_ARENA = 82.0;                   // arena + islas
    private static final double RANGO_FUERA_ARENA = 32.0;

    private static final net.minecraft.resources.Identifier FURIA = AncestralCraft.id("furia_hidra");

    private final HidraEntity hidra;
    private int fase = 0;
    private int esperaGarras;
    private int esperaMordida;
    private int esperaCono = 60;
    private int cono;                                       // ticks de aliento restantes
    private final List<Integer> cabezasCono = new ArrayList<>();
    private int ciclo;                                      // fase 2: ticks dentro del ciclo vuelo/suelo
    private boolean picando;
    private int esperaBola;
    private int esperaColetazo = ESPERA_COLETAZO;
    private int esperaRugido;
    private boolean regresando;
    private Vec3 ultimaPos = Vec3.ZERO;
    private int atascada;

    AtaquesHidra(HidraEntity hidra) {
        this.hidra = hidra;
    }

    void tick(ServerLevel server) {
        int f = hidra.fase();
        if (f != fase) {
            cambiarFase(server, f);
        }
        Vec3 centro = centroPelea();
        LivingEntity objetivo = buscarObjetivo(server);
        hidra.setTarget(objetivo);
        mirarObjetivo(objetivo);

        if (fueraDeLimites(centro)) {
            regresar(centro);
            return;
        }
        if (cono > 0) {
            alentar(server, objetivo);
        }
        if (fase == 2 && !picando && ciclo < VUELO_FASE2) {
            volarEnCirculo(server, centro, objetivo);
            ciclo++;
            return;
        }
        if (picando) {
            picar(server, objetivo);
            return;
        }
        if (hidra.volando()) {
            aterrizar();
        }
        if (fase == 2 && ++ciclo >= VUELO_FASE2 + SUELO_FASE2) {
            ciclo = 0;
        }
        if (objetivo == null) {
            hidra.getMoveControl().setWantedPosition(centro.x, centro.y, centro.z, 0.6);
            if (--esperaRugido <= 0) {
                rugir(server, 1.0F);
                esperaRugido = ESPERA_RUGIDO;
            }
            return;
        }
        pelearEnSuelo(server, objetivo);
    }

    // =========================================================
    // FASES
    // =========================================================

    private void cambiarFase(ServerLevel server, int nueva) {
        boolean inicio = fase == 0;
        fase = nueva;
        if (!inicio) {
            AncestralCraft.LOGGER.info("Hidra: fase {}", nueva);
        }
        AttributeInstance velocidad = hidra.getAttribute(Attributes.MOVEMENT_SPEED);
        if (nueva == 3) {
            if (velocidad != null) {
                velocidad.addOrReplacePermanentModifier(
                        new AttributeModifier(FURIA, 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
            picando = false;
            aterrizar();
            if (!inicio) rugir(server, 0.6F);
        } else if (velocidad != null) {
            velocidad.removeModifier(FURIA);
        }
        if (nueva == 2) {
            ciclo = 0;
        } else {
            aterrizar();
        }
    }

    private void rugir(ServerLevel server, float tono) {
        server.broadcastEntityEvent(hidra, HidraEntity.EV_RUGIDO);
        server.playSound(null, hidra.getX(), hidra.getY(), hidra.getZ(), com.ancestralcraft.sound.ModSounds.HIDRA_RUGIDO,
                SoundSource.HOSTILE, 4.0F, tono);
    }

    // =========================================================
    // OBJETIVO Y MOVIMIENTO
    // =========================================================

    /** Centro de la arena si la hidra está en ella; si no, donde apareció. */
    private Vec3 centroPelea() {
        Vec3 arena = LimboArenaJefe.centro();
        return hidra.position().distanceTo(arena) < 110 ? arena : hidra.hogar();
    }

    private boolean enZona(Vec3 p) {
        if (centroPelea().equals(LimboArenaJefe.centro())) {
            return LimboArenaJefe.enArena(p);
        }
        return p.distanceTo(hidra.position()) < RANGO_FUERA_ARENA;
    }

    private @Nullable LivingEntity buscarObjetivo(ServerLevel server) {
        Player jugador = null;
        double mejor = Double.MAX_VALUE;
        for (Player p : server.players()) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative() || !enZona(p.position())) continue;
            double d = p.distanceToSqr(hidra);
            if (d < mejor) {
                mejor = d;
                jugador = p;
            }
        }
        if (jugador != null) {
            return jugador;
        }
        // Solo para pruebas en el servidor sin jugadores: un mob marcado con la etiqueta objetivo_prueba
        // (se busca una vez por segundo, no en cada tick).
        if (hidra.tickCount % 20 != 0) {
            return hidra.getTarget() instanceof Mob m && m.isAlive() ? m : null;
        }
        List<Mob> prueba = server.getEntitiesOfClass(Mob.class, hidra.getBoundingBox().inflate(RANGO_FUERA_ARENA),
                m -> m.isAlive() && m.entityTags().contains("objetivo_prueba"));
        return prueba.stream().min(Comparator.comparingDouble(m -> m.distanceToSqr(hidra))).orElse(null);
    }

    private boolean fueraDeLimites(Vec3 centro) {
        if (regresando) {
            return true;
        }
        if (!centro.equals(LimboArenaJefe.centro())) {
            return false;
        }
        double dx = hidra.getX() - centro.x;
        double dz = hidra.getZ() - centro.z;
        if (dx * dx + dz * dz > LIMITE_ARENA * LIMITE_ARENA || hidra.getY() < LimboAtalayaGenerator.CIMA_Y - 12) {
            regresando = true;
            picando = false;
            return true;
        }
        return false;
    }

    private void regresar(Vec3 centro) {
        Vec3 destino = centro.add(0, 4, 0);
        hidra.setVolando(true);
        volarHacia(destino, 0.8);
        // Si se queda encajada en la roca de la caverna, vuelve de un salto al centro.
        if (hidra.position().distanceToSqr(ultimaPos) < 0.01) {
            if (++atascada > 20) {
                hidra.teleportTo(destino.x, destino.y, destino.z);
                atascada = 0;
            }
        } else {
            atascada = 0;
        }
        ultimaPos = hidra.position();
        if (hidra.position().distanceTo(destino) < 3.0) {
            regresando = false;
            if (fase != 2 || ciclo >= VUELO_FASE2) {
                aterrizar();
            }
        }
    }

    private void aterrizar() {
        hidra.setVolando(false);
    }

    private void volarHacia(Vec3 destino, double velocidadMax) {
        Vec3 dir = destino.subtract(hidra.position());
        double dist = dir.length();
        if (dist < 1.0E-3) return;
        Vec3 deseada = dir.normalize().scale(Math.min(velocidadMax, dist * 0.2));
        hidra.setDeltaMovement(hidra.getDeltaMovement().scale(0.7).add(deseada.scale(0.3)));
        mirarHacia(destino, 6F);
    }

    private void mirarHacia(Vec3 p, float maxGiro) {
        double dx = p.x - hidra.getX();
        double dz = p.z - hidra.getZ();
        if (dx * dx + dz * dz < 0.01) return;
        float deseado = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        float giro = Mth.approachDegrees(hidra.getYRot(), deseado, maxGiro);
        hidra.setYRot(giro);
        hidra.yBodyRot = giro;
    }

    /** Las cabezas (yHeadRot / xRot, que lee el modelo) siguen al objetivo aunque el cuerpo gire más lento. */
    private void mirarObjetivo(@Nullable LivingEntity objetivo) {
        if (objetivo == null) {
            hidra.yHeadRot = Mth.approachDegrees(hidra.yHeadRot, hidra.yBodyRot, 3F);
            hidra.setXRot(Mth.approach(hidra.getXRot(), 0F, 2F));
            return;
        }
        double dx = objetivo.getX() - hidra.getX();
        double dz = objetivo.getZ() - hidra.getZ();
        double dy = objetivo.getEyeY() - (hidra.getY() + 5.0);           // las cabezas están a ~5 bloques
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG);
        hidra.yHeadRot = Mth.approachDegrees(hidra.yHeadRot, yaw, 8F);
        hidra.setXRot(Mth.approach(hidra.getXRot(), pitch, 5F));
    }

    private double distanciaBorde(LivingEntity objetivo) {
        double dx = objetivo.getX() - hidra.getX();
        double dz = objetivo.getZ() - hidra.getZ();
        return Math.sqrt(dx * dx + dz * dz) - hidra.getBbWidth() / 2;
    }

    // =========================================================
    // SUELO: GARRAS, MORDIDAS, CONO, COLETAZO
    // =========================================================

    private void pelearEnSuelo(ServerLevel server, LivingEntity objetivo) {
        double borde = distanciaBorde(objetivo);
        mirarHacia(objetivo.position(), fase == 3 ? 8F : 5F);
        if (borde > ALCANCE_GARRAS - 1 && cono <= 0) {
            hidra.getMoveControl().setWantedPosition(objetivo.getX(), objetivo.getY(), objetivo.getZ(), 1.0);
        }
        if (--esperaGarras <= 0 && borde < ALCANCE_GARRAS) {
            server.broadcastEntityEvent(hidra, HidraEntity.EV_GARRA);
            if (objetivo.hurtServer(server, hidra.damageSources().mobAttack(hidra), DANO_GARRAS)) {
                // Empujón corto: aparta sin lanzar al jugador fuera de la arena.
                Vec3 empuje = objetivo.position().subtract(hidra.position()).multiply(1, 0, 1).normalize().scale(0.8);
                objetivo.push(empuje.x, 0.25, empuje.z);
            }
            server.playSound(null, hidra.blockPosition(), SoundEvents.RAVAGER_ATTACK, SoundSource.HOSTILE, 2.0F, 0.6F);
            esperaGarras = ESPERA_GARRAS;
        }
        if (--esperaMordida <= 0) {
            morder(server, objetivo);
        }
        if (--esperaCono <= 0 && cono <= 0 && borde > CONO_MIN && borde < CONO_MAX
                && distanciaCabezaMasCercana(objetivo) <= LARGO_CONO) {
            empezarCono(server, objetivo);
        }
        if (fase == 3 && --esperaColetazo <= 0) {
            coletazo(server);
        }
        if (fase == 3 && hidra.tickCount % 4 == 0) {
            server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, hidra.getX(), hidra.getY() + 2.5, hidra.getZ(), 8,
                    hidra.getBbWidth() / 2, 2.0, hidra.getBbWidth() / 2, 0.02);
        }
    }

    private double distanciaCabezaMasCercana(LivingEntity objetivo) {
        double mejor = Double.MAX_VALUE;
        for (int i = 0; i < EstadoCabezas.CABEZAS; i++) {
            if (hidra.cabezas().estado(i) == EstadoCabezas.Estado.VIVA) {
                mejor = Math.min(mejor, hidra.posCabeza(i).distanceTo(objetivo.getBoundingBox().getCenter()));
            }
        }
        return mejor;
    }

    private void morder(ServerLevel server, LivingEntity objetivo) {
        EstadoCabezas cabezas = hidra.cabezas();
        for (int i = 0; i < EstadoCabezas.CABEZAS; i++) {
            if (cabezas.estado(i) != EstadoCabezas.Estado.VIVA) continue;
            // Las cabezas están a ~5 bloques de altura: la mordida se lanza hacia abajo (horizontal + altura).
            Vec3 c = hidra.posCabeza(i);
            double h = Math.hypot(c.x - objetivo.getX(), c.z - objetivo.getZ());
            if (h < ALCANCE_MORDIDA && Math.abs(c.y - objetivo.getY()) < 6.5) {
                server.broadcastEntityEvent(hidra, HidraEntity.EV_MORDIDA);
                objetivo.hurtServer(server, hidra.damageSources().mobAttack(hidra), DANO_MORDIDA);
                server.playSound(null, objetivo.blockPosition(), com.ancestralcraft.sound.ModSounds.HIDRA_MORDIDA, SoundSource.HOSTILE, 1.5F, 0.7F);
                esperaMordida = ESPERA_MORDIDA;
                return;                                     // una cabeza por mordida
            }
        }
    }

    private void empezarCono(ServerLevel server, LivingEntity objetivo) {
        cabezasCono.clear();
        EstadoCabezas cabezas = hidra.cabezas();
        List<Integer> vivas = new ArrayList<>();
        for (int i = 0; i < EstadoCabezas.CABEZAS; i++) {
            if (cabezas.estado(i) == EstadoCabezas.Estado.VIVA) vivas.add(i);
        }
        if (vivas.isEmpty()) {
            return;
        }
        vivas.sort(Comparator.comparingDouble(i -> hidra.posCabeza(i).distanceToSqr(objetivo.position())));
        int n = fase == 3 ? vivas.size() : 1 + hidra.getRandom().nextInt(3);
        cabezasCono.addAll(vivas.subList(0, Math.min(n, vivas.size())));
        cono = DURACION_CONO;
        esperaCono = ESPERA_CONO;
        server.broadcastEntityEvent(hidra, HidraEntity.EV_ALIENTO);
        server.playSound(null, hidra.blockPosition(), com.ancestralcraft.sound.ModSounds.HIDRA_ALIENTO, SoundSource.HOSTILE, 3.0F, 0.5F);
    }

    private void alentar(ServerLevel server, @Nullable LivingEntity objetivo) {
        cono--;
        if (objetivo == null) {
            cono = 0;
            return;
        }
        EstadoCabezas cabezas = hidra.cabezas();
        for (int i : cabezasCono) {
            if (cabezas.estado(i) != EstadoCabezas.Estado.VIVA) continue;
            Vec3 boca = hidra.posCabeza(i);
            Vec3 dir = objetivo.getBoundingBox().getCenter().subtract(boca).normalize();
            if (cono % 2 == 0) {
                for (int k = 1; k <= 4; k++) {
                    Vec3 p = boca.add(dir.scale(k * 1.8));
                    server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 3, 0.25 * k, 0.25 * k, 0.25 * k, 0.02);
                }
            }
            if (cono % PULSO_CONO != 0) continue;
            AABB zona = new AABB(boca, boca).inflate(LARGO_CONO);
            for (LivingEntity v : server.getEntitiesOfClass(LivingEntity.class, zona, e -> e != hidra && esVictima(e))) {
                Vec3 hacia = v.getBoundingBox().getCenter().subtract(boca);
                double largo = hacia.length();
                if (largo <= LARGO_CONO && hacia.normalize().dot(dir) >= ANGULO_CONO) {
                    if (v.hurtServer(server, hidra.damageSources().mobAttack(hidra), DANO_CONO)) {
                        v.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), hidra);
                    }
                }
            }
        }
    }

    private void coletazo(ServerLevel server) {
        esperaColetazo = ESPERA_COLETAZO;
        server.broadcastEntityEvent(hidra, HidraEntity.EV_COLETAZO);
        server.playSound(null, hidra.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 3.0F, 0.5F);
        server.sendParticles(ParticleTypes.SWEEP_ATTACK, hidra.getX(), hidra.getY() + 1, hidra.getZ(), 12,
                RADIO_COLETAZO / 2, 0.3, RADIO_COLETAZO / 2, 0);
        for (LivingEntity v : server.getEntitiesOfClass(LivingEntity.class,
                hidra.getBoundingBox().inflate(RADIO_COLETAZO, 2, RADIO_COLETAZO), e -> e != hidra && esVictima(e))) {
            if (v.distanceTo(hidra) - hidra.getBbWidth() / 2 <= RADIO_COLETAZO
                    && v.hurtServer(server, hidra.damageSources().mobAttack(hidra), DANO_COLETAZO)) {
                v.push(0, 0.5, 0);
            }
        }
    }

    // =========================================================
    // FASE 2: VUELO, BOLAS Y PICADO
    // =========================================================

    private void volarEnCirculo(ServerLevel server, Vec3 centro, @Nullable LivingEntity objetivo) {
        hidra.setVolando(true);
        if (hidra.tickCount % 24 == 0) {
            server.playSound(null, hidra.getX(), hidra.getY(), hidra.getZ(), com.ancestralcraft.sound.ModSounds.HIDRA_ALETEO,
                    SoundSource.HOSTILE, 3.0F, 0.8F + hidra.getRandom().nextFloat() * 0.2F);
        }
        double ang = hidra.tickCount * 0.03;
        Vec3 punto = new Vec3(centro.x + Math.cos(ang) * RADIO_CIRCULO, LimboAtalayaGenerator.CIMA_Y + ALTURA_VUELO,
                centro.z + Math.sin(ang) * RADIO_CIRCULO);
        volarHacia(punto, 0.6);
        if (objetivo != null) {
            mirarHacia(objetivo.position(), 10F);
            if (--esperaBola <= 0) {
                lanzarBola(server, objetivo);
                esperaBola = ESPERA_BOLA;
            }
        }
        if (ciclo == VUELO_FASE2 - 1 && objetivo != null) {
            picando = true;
        }
    }

    private void lanzarBola(ServerLevel server, LivingEntity objetivo) {
        EstadoCabezas cabezas = hidra.cabezas();
        List<Integer> vivas = new ArrayList<>();
        for (int i = 0; i < EstadoCabezas.CABEZAS; i++) {
            if (cabezas.estado(i) == EstadoCabezas.Estado.VIVA) vivas.add(i);
        }
        if (vivas.isEmpty()) {
            return;
        }
        Vec3 boca = hidra.posCabeza(vivas.get(hidra.getRandom().nextInt(vivas.size())));
        Vec3 dir = objetivo.getBoundingBox().getCenter().subtract(boca).normalize();
        BolaAlientoHidra bola = new BolaAlientoHidra(server, hidra, dir);
        bola.setPos(boca.x, boca.y, boca.z);
        server.addFreshEntity(bola);
        server.broadcastEntityEvent(hidra, HidraEntity.EV_ALIENTO);
        server.playSound(null, boca.x, boca.y, boca.z, com.ancestralcraft.sound.ModSounds.HIDRA_ALIENTO, SoundSource.HOSTILE, 2.5F, 0.7F);
    }

    private void picar(ServerLevel server, @Nullable LivingEntity objetivo) {
        hidra.setVolando(true);
        Vec3 destino = objetivo != null ? objetivo.position() : centroPelea();
        Vec3 dir = destino.subtract(hidra.position());
        hidra.setDeltaMovement(dir.normalize().scale(Math.min(1.0, dir.length() * 0.3 + 0.4)));
        mirarHacia(destino, 15F);
        if (hidra.onGround() || hidra.getY() <= destino.y + 0.5 || dir.length() < 2.0) {
            picando = false;
            aterrizar();
            ciclo = VUELO_FASE2;
            server.playSound(null, hidra.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.5F, 0.6F);
            server.sendParticles(ParticleTypes.EXPLOSION, hidra.getX(), hidra.getY(), hidra.getZ(), 6, 2, 0.3, 2, 0);
            for (LivingEntity v : server.getEntitiesOfClass(LivingEntity.class,
                    hidra.getBoundingBox().inflate(RADIO_PICADO, 2, RADIO_PICADO), e -> e != hidra && esVictima(e))) {
                v.hurtServer(server, hidra.damageSources().mobAttack(hidra), DANO_PICADO);
            }
        }
    }

    private static boolean esVictima(LivingEntity e) {
        if (e instanceof Player p) {
            return !p.isSpectator() && !p.isCreative();
        }
        return e.entityTags().contains("objetivo_prueba");
    }
}
