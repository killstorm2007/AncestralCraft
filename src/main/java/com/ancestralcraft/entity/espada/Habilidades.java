package com.ancestralcraft.entity.espada;

import com.ancestralcraft.entity.custom.GargolaEntity;
import com.ancestralcraft.entity.hidra.HidraCabezaEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.player.Player;

/** Reglas comunes de las habilidades de las espadas: a quién pueden dañar y cómo. */
final class Habilidades {

    private Habilidades() {
    }

    /** Lo que corta el Tajo: cualquier mob y las cabezas de la hidra. Nunca jugadores, mascotas ni aldeanos. */
    static boolean cortable(Entity e) {
        if (!e.isAlive()) return false;
        if (e instanceof HidraCabezaEntity) return true;
        if (!(e instanceof Mob)) return false;
        if (atacaJugadores(e)) return true;
        return !(e instanceof Npc) && !(e instanceof AbstractGolem)
                && !(e instanceof OwnableEntity mascota && mascota.getOwnerReference() != null);
    }

    /**
     * Lo que muerden solas las cabezas: monstruos hostiles, lo que ataque a un jugador y lo último que
     * golpeó su dueño. No provocan a los neutrales (endermen...) ni despiertan gárgolas.
     */
    static boolean enPelea(Entity e, ServerPlayer dueno) {
        if (!cortable(e)) return false;
        if (e instanceof HidraCabezaEntity || atacaJugadores(e) || dueno.getLastHurtMob() == e) return true;
        return e instanceof Enemy && !(e instanceof NeutralMob) && !(e instanceof GargolaEntity g && g.isDormida());
    }

    private static boolean atacaJugadores(Entity e) {
        return e instanceof Mob m && m.getTarget() instanceof Player;
    }

    /** Daña sin chocar con la inmunidad breve que deja un golpe de espada, ni consumirla. */
    static boolean danar(ServerLevel level, ServerPlayer dueno, Entity objetivo, float cantidad) {
        DamageSource fuente = level.damageSources().playerAttack(dueno);
        if (!(objetivo instanceof LivingEntity vivo)) {
            return objetivo.hurtServer(level, fuente, cantidad);
        }
        int previa = vivo.damageCooldownTime;
        vivo.damageCooldownTime = 0;
        boolean hecho = vivo.hurtServer(level, fuente, cantidad);
        vivo.damageCooldownTime = previa;
        return hecho;
    }
}
