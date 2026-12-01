# Hidra del Limbo: plan de implementación

> **Para agentes:** SUB-SKILL REQUERIDA: usa superpowers:subagent-driven-development (recomendado) o superpowers:executing-plans para implementar este plan tarea por tarea. Los pasos usan casillas (`- [ ]`) para el seguimiento.

**Objetivo:** añadir el jefe de la atalaya: una hidra de 8 cabezas golpeables, alas y 3 fases. Las cabezas cortadas renacen si sus muñones no se queman. La hidra suelta escamas, que sustituyen a la Ceniza de Alma en la mejora a la armadura del Limbo, y su cabeza como trofeo.

**Arquitectura:**
- El cuerpo es un `Monster` (`HidraEntity`) con IA propia en `aiStep`, como la gárgola.
- Cada cabeza es una entidad real e invisible (`HidraCabezaEntity`). El cuerpo la crea y la mueve cada tick. No se usa el multiparte del dragón porque `Level.getEntities` solo reconoce las partes de `EnderDragon`.
- El estado de las 8 cabezas vive en una clase Java pura (`EstadoCabezas`), probada con JUnit, y se sincroniza al cliente en un entero.
- La arena se controla desde `LimboArenaJefe`, que guarda su estado en un *attachment* persistente del `ServerLevel`.

**Tecnología:** Fabric 26.3 (mojmap), Fabric API 0.162.0+26.3, Java 25, Blockbench MCP (`scratchpad/bb/bb.py`) para el modelo y las animaciones, y Pillow para la textura.

**Especificación:** `docs/superpowers/specs/2026-11-08-hidra-jefe-design.md`

## Restricciones globales

- **Sin commits:** no hacer commit salvo que el usuario lo pida. Los pasos de "commit" de la plantilla se omiten.
- **Idioma:** nombres de clases, campos y comentarios en español, como el resto del mod. Cada texto visible va en `en_us`, `es_es` y `es_mx`.
- **Centro de la arena:** bloque `(ISLA_X, CIMA_Y - 1, ISLA_Z)` = `(0, 232, 690)`. Radio `RADIO_ARENA` = 22. Usa las constantes de `LimboAtalayaGenerator`, nunca números sueltos.
- **Vida:** cuerpo 500, cada cabeza 60. Cada cabeza viva quita un 10 % del daño al cuerpo. Con 0 cabezas vivas, el cuerpo recibe el 100 %.
- **Muñón:** 200 ticks (10 s) para quemarlo, o 120 ticks (6 s) en fase 3. Si nadie lo quema, la cabeza renace con 60 de vida y el cuerpo se cura 40.
- **Daño de ataques:**

  | Ataque | Daño | Detalle |
  |---|---|---|
  | Garras | 27 | |
  | Mordida | 15 | |
  | Cono | 6 cada 10 ticks | Lentitud II durante 60 ticks |
  | Bola | 4,5 cada 20 ticks | Nube de radio 3 durante 100 ticks |
  | Picado | 24 | |
  | Coletazo | 20 | Radio 6, cada 160 ticks |

- **Fases** (vida del cuerpo / 500):
  - Fase 1: más de 0,60.
  - Fase 2: de 0,25 a 0,60.
  - Fase 3: menos de 0,25.
- **Botín:** 3000 de XP, 6–10 escamas + 1 por cabeza quemada y 1 Cabeza de Hidra. Todo cae en el centro de la arena.
- **Arena:**
  - Enfriamiento de 12000 ticks (10 min) tras matarla.
  - Retirada tras 600 ticks (30 s) seguidos sin jugadores vivos en la arena.
- **Renderizado:** modelo a 1/3 de escala, dibujado ×3. Textura de 256×256.
- **Fuera de alcance:** música, equipo hecho con escamas y logros.

## Puntos de revisión

1. **Reinicio del servidor a mitad de pelea:** la hidra persiste y sus cabezas se recrean con el mismo estado (no se duplican ni desaparecen). La arena sigue cerrada. → Prueba en la Tarea 5, paso 6.
2. **La hidra sale de la arena** (la empujan, cae o vuela lejos): vuelve dentro del radio 20 en menos de 10 s. → Tarea 4, paso 5.
3. **Iniciar dos veces** (el centro se pisa de nuevo o el comando se repite): nunca hay dos hidras de la arena. → Tarea 5, paso 5.
4. **Muerte por `/kill`:** cuenta como muerte, así que hay botín, enfriamiento y los barrotes se retiran. Si la hidra desaparece de otra forma (`discard`), la arena se reinicia sin botín. → Tarea 5, paso 5.
5. **Una cabeza que se queda sin cuerpo** (el cuerpo se descarga o muere): la cabeza se elimina en el mismo tick. No queda un muñón suelto que se pueda golpear. → Tarea 3, paso 6.

---

### Tarea 1: Lógica de cabezas y fases (Java puro, con JUnit)

**Archivos:**
- Modificar: `build.gradle` (añadir `testImplementation 'org.junit.jupiter:junit-jupiter:5.11.4'`, `testRuntimeOnly 'org.junit.platform:junit-platform-launcher'` y `test { useJUnitPlatform() }`).
- Crear: `src/main/java/com/ancestralcraft/entity/hidra/EstadoCabezas.java`
- Crear: `src/main/java/com/ancestralcraft/entity/hidra/FaseHidra.java`
- Prueba: `src/test/java/com/ancestralcraft/entity/hidra/EstadoCabezasTest.java`

**Interfaces producidas** (sin ninguna clase de Minecraft):
```java
public final class EstadoCabezas {
    public static final int CABEZAS = 8;
    public static final float VIDA_CABEZA = 60f;
    public static final float CURACION_RENACER = 40f;
    public enum Estado { VIVA, MUNON, QUEMADA }
    public Estado estado(int i);
    public float vida(int i);
    public int vivas();
    public int quemadas();
    /** Devuelve true si la cabeza pasó de VIVA a MUNON. */
    public boolean danar(int i, float cantidad, int ticksMunon);
    /** Solo funciona si la cabeza es MUNON. Devuelve true si la quemó. */
    public boolean quemar(int i);
    /** Avanza un tick. Devuelve la curación total del cuerpo por cabezas que renacen (40 por cada una). */
    public float tick();
    /** 1 - 0,1 × vivas. */
    public float factorDanoCuerpo();
    /** Bits 0-7: muñón. Bits 8-15: quemada. */
    public int aBits();
    public static EstadoCabezas deBits(int bits);
    /** Para guardar: vidas, temporizadores y estados. */
    public int[] guardar();
    public static EstadoCabezas cargar(int[] datos);
}
public final class FaseHidra { public static int de(float vida, float vidaMax); }  // 1, 2 o 3
```

- [ ] **Paso 1: escribir las pruebas que fallan.**
  Cada prueba en un método:
  - `nuevaTieneOchoVivas`: `vivas()==8` y `factorDanoCuerpo()==0.2f`, con tolerancia 1e-6.
  - `danoLetalDejaMunon`: `danar(0, 60, 200)` devuelve true y `estado(0)==MUNON`. Además `factorDanoCuerpo()==0.3f` (7 vivas).
  - `munonSinQuemarRenace`: tras 200 llamadas a `tick()`, la suma de lo que devuelven es 40, `estado(0)==VIVA` y `vida(0)==60`.
  - `munonQuemadoNoRenace`: `quemar(0)` devuelve true y 300 ticks después sigue en `QUEMADA`, con `quemadas()==1`.
  - `quemarCabezaVivaNoHaceNada`: `quemar(1)` devuelve false.
  - `sinCabezasFactorUno`: tras quemar las 8, `factorDanoCuerpo()==1.0f`.
  - `bitsIdaYVuelta`: `deBits(e.aBits()).estado(i) == e.estado(i)` para un estado mixto.
  - `guardarCargar`: conserva la vida de una cabeza herida (35) y el temporizador de un muñón.
  - `fases`:
    - 500/500 → 1, 301 → 1, 300 → 2, 126 → 2, 125 → 3, 1 → 3.
    - El umbral 0,60 cae en la fase 2 y el 0,25 en la fase 3.

- [ ] **Paso 2: comprobar que fallan.**
  Ejecuta `./gradlew test --tests "*EstadoCabezasTest"`. Resultado esperado: falla la compilación porque `EstadoCabezas` no existe.

- [ ] **Paso 3: implementar `EstadoCabezas` y `FaseHidra`.**
  Usa arreglos de tamaño 8 (`float[] vida`, `int[] temporizador` y `Estado[]`). El daño sobrante de una cabeza no pasa al cuerpo.

- [ ] **Paso 4: comprobar que pasan.**
  Ejecuta `./gradlew test`. Resultado esperado: `BUILD SUCCESSFUL` con 9 pruebas.

---

### Tarea 2: Escama de Hidra y cambio de receta

**Archivos:**
- Modificar: `item/ModItems.java`, añadiendo `ESCAMA_HIDRA` junto a `CENIZA_ALMA` con el mismo patrón y `.component(DataComponents.LORE, Descripciones.ESCAMA_HIDRA)`.
- Modificar: `item/Descripciones.java`.
  - Nueva constante `ESCAMA_HIDRA`. Explica que la suelta la Hidra del Limbo y que sirve para mejorar armadura Ancestral a armadura del Limbo con la plantilla.
  - En `armaduraLimbo(...)`, `PLANTILLA_LIMBO` y `CENIZA_ALMA`, cambia "Ceniza de Alma" por "Escama de Hidra" donde se hable de la mejora. Quita de la Ceniza de Alma la frase de la mejora; sigue sirviendo para los sellos.
- Modificar: `datagen/ModRecipeProvider.java:388`, en `smithingLimbo`, cambiando `ModItems.CENIZA_ALMA` por `ModItems.ESCAMA_HIDRA`.
- Modificar: `datagen/ModModelProvider.java`, con `generateFlatItem(ModItems.ESCAMA_HIDRA, ModelTemplates.FLAT_ITEM)`.
- Modificar: `creativemodetab/ModCreativeModeTabs.java`, con `output.accept(ModItems.ESCAMA_HIDRA)` después de `CENIZA_ALMA`.
- Modificar: los 3 archivos de `lang`, con `item.ancestralcraft.escama_hidra` = "Hydra Scale" / "Escama de Hidra".
- Crear: `textures/item/escama_hidra.png` (16×16). Es una escama azul oscuro con borde negro y un brillo cian, sombreada con el mismo `mejorar()` de `scratchpad/tex/mejorar.py` (`tono="limbo"`).

- [ ] **Paso 1:** añadir el objeto, la textura, los idiomas y las descripciones.
- [ ] **Paso 2:** cambiar la receta y ejecutar `./gradlew runDatagen`.
- [ ] **Paso 3: verificar.**
  - En los 4 JSON `src/main/generated/data/ancestralcraft/recipe/*limbo*.json` de herrería, `addition` debe ser `ancestralcraft:escama_hidra`. Compruébalo con `grep -l escama_hidra src/main/generated/data/ancestralcraft/recipe/` (4 archivos) y `grep -l ceniza_alma` sobre esos mismos 4 (ninguno).
  - `./gradlew build` debe terminar con `BUILD SUCCESSFUL`.

---

### Tarea 3: Cuerpo y cabezas golpeables (sin ataques)

**Archivos:**
- Crear: `entity/hidra/HidraEntity.java`
- Crear: `entity/hidra/HidraCabezaEntity.java`
- Crear: `entity/hidra/GeometriaHidra.java` (posición de cada cabeza respecto al cuerpo)
- Modificar: `entity/ModEntityTypes.java`, `limbo/LimboEvents.java` (`esFantasmaPermitido`) y los 3 archivos de `lang` (`entity.ancestralcraft.hidra` = "Limbo Hydra" / "Hidra del Limbo").
- Modificar: `AncestralCraftClient.java`, registrando provisionalmente las dos entidades con `NoopRenderer::new`. La Tarea 6 cambia el de la hidra.

**Interfaces:**
- Consume: `EstadoCabezas` y `FaseHidra` (Tarea 1).
- Produce:
  ```java
  // ModEntityTypes
  EntityType<HidraEntity> HIDRA          // sized(5.0F, 6.0F), clientTrackingRange(16), updateInterval(1), fireImmune()
  EntityType<HidraCabezaEntity> HIDRA_CABEZA  // sized(1.6F, 1.6F), noSave(), noSummon(), fireImmune()
  // HidraEntity
  static AttributeSupplier.Builder createAttributes(); // MAX_HEALTH 500, ARMOR 10, KNOCKBACK_RESISTANCE 1.0,
                                                      // MOVEMENT_SPEED 0.25, FLYING_SPEED 0.6, FOLLOW_RANGE 48, ATTACK_DAMAGE 27
  EstadoCabezas cabezas();      // servidor
  int bitsCabezas();            // sincronizado (EntityDataAccessor<Integer>)
  int fase();                   // FaseHidra.de(getHealth(), getMaxHealth())
  Vec3 posCabeza(int i);        // GeometriaHidra.posicion(this, i, cabezas().estado(i))
  void danarCabeza(int i, DamageSource f, float cantidad);
  void quemarMunon(int i);
  ServerBossEvent barra();      // BossBarColor.BLUE, PROGRESS; setDarkenScreen(true), setCreateWorldFog(true)
  // HidraCabezaEntity
  HidraCabezaEntity(EntityType<?>, Level); void vincular(HidraEntity cuerpo, int indice);
  ```
- `GeometriaHidra.posicion(HidraEntity, int, Estado)`:
  - Toma 8 desplazamientos fijos (en bloques, con el cuerpo mirando a −Z) y los gira por `yBodyRot`.
  - Los desplazamientos se calculan una vez con `blockbench/hidra_boceto.py`: es el punto medio del cubo `craneo_n` en reposo, ×3/16. Para un muñón se usa el extremo del segmento `cuello_n_d`.
  - Copia en el código, como constantes, la tabla que imprima el script, con un comentario que diga de dónde sale.

Comportamiento:
- El cuerpo crea sus 8 cabezas en el primer tick del servidor si no existen y las coloca en `posCabeza(i)` cada tick. Las cabezas no se guardan. Las `QUEMADA` se quedan como entidad, pero `isPickable()` devuelve false.
- `HidraEntity.hurtServer`:
  - Si la fuente es fuego, lava o caída, ignora el daño.
  - Si no, multiplica el daño por `cabezas().factorDanoCuerpo()`.
- `HidraCabezaEntity.hurtServer`:
  - Delega en `cuerpo.danarCabeza(indice, …)`.
  - Si la cabeza está en `MUNON` y el golpe es de fuego, quema el muñón. Cuenta como fuego:
    - Un atacante cuya arma principal tiene Aspecto Ígneo (`EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FIRE_ASPECT …) > 0`).
    - Un proyectil con `isOnFire()`.
    - Una fuente con la etiqueta `DamageTypeTags.IS_FIRE`.
- `HidraCabezaEntity.interact(Player, InteractionHand)`: con mechero o carga de fuego, sobre un `MUNON`, quema el muñón. El mechero gasta 1 de durabilidad y la carga se consume.
- Al quemar un muñón suena `SoundEvents.FIRECHARGE_USE` y aparecen partículas `SOUL_FIRE_FLAME`. Mientras la cabeza es `MUNON`, el servidor emite `SOUL_FIRE_FLAME` en `posCabeza(i)` cada 5 ticks.
- `aiStep`:
  - Llama a `cabezas().tick()` y se cura lo que devuelva.
  - Actualiza `bitsCabezas` y la barra de jefe (`barra().setProgress(getHealth()/getMaxHealth())`).
  - Añade a la barra los jugadores a menos de 48 bloques y quita a los que se alejan (`startSeenByPlayer` y `stopSeenByPlayer`).
- Se guardan `EstadoCabezas.guardar()` en `addAdditionalSaveData` y `"Escamas"`. `removeWhenFarAway` devuelve false.
- Al morir, la hidra suelta 3000 de XP con `ExperienceOrb.award` y 6–10 escamas más `quemadas()`, en `(ISLA_X+0.5, CIMA_Y, ISLA_Z+0.5)` si está a menos de 40 bloques del centro, o en su posición si no. El trofeo se añade en la Tarea 7.
- `esFantasmaPermitido` incluye `HidraEntity` y `HidraCabezaEntity`.

- [ ] **Paso 1:** calcular los desplazamientos con un script de Python que lea `blockbench/hidra_boceto.bbmodel` (cubos `craneo_n` y `cuello_n_d` y la rotación de su cadena de grupos) e imprima la tabla. Revisa a ojo que las 8 cabezas queden en abanico delante del cuerpo, con z < −4 bloques.
- [ ] **Paso 2:** implementar las tres clases y el registro. `./gradlew build` debe terminar con `BUILD SUCCESSFUL`.
- [ ] **Paso 3: arrancar el servidor de prueba y comprobar por RCON.**
  - Arranca `./gradlew runServer` en segundo plano.
  - Ejecuta `python scratchpad/rcon.py "execute in ancestralcraft:limbo run summon ancestralcraft:hidra 0 233 690" "execute in ancestralcraft:limbo run data get entity @e[type=ancestralcraft:hidra,limit=1] Health"`.
  - Resultado esperado: `500.0f`. Además, `execute in ancestralcraft:limbo if entity @e[type=ancestralcraft:hidra_cabeza]` debe dar 8 entidades.
- [ ] **Paso 4: probar la caída de una cabeza.**
  - Ejecuta `damage @e[type=ancestralcraft:hidra_cabeza,limit=1,sort=nearest] 60 minecraft:player_attack` y lee los datos guardados de las cabezas.
  - Resultado esperado: 1 muñón. Al esperar 11 s, la cabeza vuelve a estar viva y la vida del cuerpo sube 40, hasta un máximo de 500. Para verlo, daña antes el cuerpo 100 y comprueba que acaba en 420.
- [ ] **Paso 5: probar la quema.**
  - Corta otra cabeza y aplica `damage … 1 minecraft:on_fire` sobre su entidad.
  - Resultado esperado: el muñón pasa a quemado y no renace a los 15 s.
- [ ] **Paso 6 (punto de revisión 5): probar que no quedan cabezas huérfanas.**
  - Ejecuta `kill @e[type=ancestralcraft:hidra]`.
  - En el siguiente segundo, `@e[type=ancestralcraft:hidra_cabeza]` debe dar 0. Las cabezas comprueban cada tick que su cuerpo sigue vivo y, si no, llaman a `discard()`.

---

### Tarea 4: Ataques y fases

**Archivos:**
- Modificar: `entity/hidra/HidraEntity.java` (la IA en `aiStep`). Si el archivo supera unas 400 líneas, saca los ataques a `entity/hidra/AtaquesHidra.java`.
- Crear: `entity/hidra/BolaAlientoHidra.java`, que extiende `AbstractHurtingProjectile`.
- Modificar: `ModEntityTypes` (`BOLA_ALIENTO_HIDRA`, `sized(1.0F, 1.0F)`, `noSave()`) y `AncestralCraftClient` (con `NoopRenderer`; las partículas las emite el servidor).

**Interfaces producidas:**
- `HidraEntity`:
  - `static final byte EV_GARRA = 70, EV_MORDIDA = 71, EV_ALIENTO = 72, EV_COLETAZO = 73, EV_RUGIDO = 74`. Los envía `level.broadcastEntityEvent` y los usa la Tarea 6.
  - `boolean volando()` (sincronizado).
- `BolaAlientoHidra(Level, LivingEntity dueno, Vec3 direccion)`:
  - Al impactar se detiene y se vuelve nube: no se mueve, ignora la gravedad y deja de ser proyectil.
  - Dura 100 ticks. Cada 20 ticks daña con 4,5 a los jugadores en radio 3 (`damageSources().indirectMagic(this, dueno)`).
  - Cada tick emite partículas `SOUL_FIRE_FLAME` y `DRAGON_BREATH`.

Comportamiento (constantes `private static final` con nombre):
- **Objetivo:** el jugador vivo más cercano dentro de la arena, sin contar espectadores ni creativos. Sin objetivo, la hidra se queda en el centro y ruge cada 200 ticks.
- **Fase 1, en el suelo:** camina hacia el objetivo.
  - **Garras:** a menos de 5 bloques del borde del cuerpo, cada 40 ticks: 27 de daño y empuje de 2,0 en horizontal.
  - **Mordida:** cada 30 ticks, cada cabeza viva a menos de 3 bloques del objetivo muerde, una por golpe, con 15 de daño.
  - **Cono:** a entre 5 y 16 bloques, cada 120 ticks, durante 60 ticks.
    - Usa de 1 a 3 cabezas vivas, las más cercanas al objetivo.
    - Cada 10 ticks daña con 6 y aplica `SLOWNESS` (amplificador 1, 60 ticks) a cada jugador a menos de 8 bloques de esa cabeza y a menos de 30° de la dirección cabeza→objetivo.
- **Fase 2:** ciclo de 200 ticks de vuelo y 160 en el suelo.
  - En vuelo: `setNoGravity(true)` y gira en un círculo de radio 14 a `CIMA_Y + 12`.
  - Lanza una `BolaAlientoHidra` al objetivo cada 30 ticks desde una cabeza viva. Sin cabezas vivas, no lanza.
  - Al acabar el vuelo baja en picado hacia el objetivo. Al tocar el suelo hace 24 de daño en radio 4 y vuelve a tener gravedad.
  - En el suelo actúa como en la fase 1.
- **Fase 3:**
  - Al entrar: evento `EV_RUGIDO`, sonido `ENDER_DRAGON_GROWL` y aterrizaje. Recibe un modificador de atributo `MOVEMENT_SPEED` de ×1,3 (`ADD_MULTIPLIED_BASE`, 0,3, id `ancestralcraft:furia_hidra`).
  - Ya no vuela.
  - El cono usa todas las cabezas vivas.
  - **Coletazo:** cada 160 ticks, 20 de daño en radio 6 y velocidad hacia arriba de 1,2 a cada jugador alcanzado.
  - Los muñones duran 120 ticks.
  - El servidor emite partículas `SOUL_FIRE_FLAME` alrededor del cuerpo cada 4 ticks.
- **Límite de la arena:** si el cuerpo queda a más de 20 bloques en horizontal del centro, o por debajo de `CIMA_Y - 3`, vuela de vuelta al centro aunque sea fase 3. Al llegar recupera la gravedad.

- [ ] **Paso 1:** implementar la bola, la IA y los ataques. `./gradlew build` debe terminar con `BUILD SUCCESSFUL`.
- [ ] **Paso 2: probar las fases por RCON.**
  - Ejecuta `damage <hidra> …` sin cabezas vivas, o `data merge entity <hidra> {Health:290f}`.
  - El registro debe mostrar `Hidra: fase 2` y `volando` debe ser true en menos de 10 s. Añade `AncestralCraft.LOGGER.info("Hidra: fase {}", f)` en cada cambio de fase.
- [ ] **Paso 3:** con `Health:120f`, el registro debe mostrar `Hidra: fase 3`, y el atributo `movement_speed` debe tener el modificador `ancestralcraft:furia_hidra`.
- [ ] **Paso 4: probar el daño de los ataques.**
  - Invoca un zombi con `NoAI`, 200 de vida y la etiqueta `objetivo_prueba` a 4 bloques del frente.
  - Para la prueba, la IA acepta como objetivo un `Mob` con la etiqueta `objetivo_prueba` cuando no hay jugadores. Ese código solo funciona si el mob tiene la etiqueta.
  - Comprueba que la vida del zombi baja en saltos de 27 (garras) y 15 (mordida) dentro de los primeros 10 s.
- [ ] **Paso 5 (punto de revisión 2): probar el regreso a la arena.**
  - Ejecuta `tp <hidra> 0 233 730`, a 40 bloques del centro.
  - En menos de 10 s, la distancia horizontal al centro debe ser menor de 20.

---

### Tarea 5: Arena, barrotes, enfriamiento y comando

**Archivos:**
- Crear: `limbo/LimboArenaJefe.java`
- Modificar:
  - `limbo/LimboEvents.java`: llamar a `LimboArenaJefe.tick(world)` cada tick cuando la atalaya está `terminada`. Además, `intentarAparicionNatural` y `guardiasAtalaya` no generan nada dentro de la arena mientras `LimboArenaJefe.peleaActiva(world)`.
  - `AncestralCraft.java`: llamar a `LimboArenaJefe.register()`.

**Interfaces producidas:**
```java
public final class LimboArenaJefe {
    record Estado(boolean activa, long finEnfriamiento, Optional<UUID> hidra) { static final Codec<Estado> CODEC; }
    static final AttachmentType<Estado> ESTADO;  // AttachmentRegistry.create(id("arena_jefe"), b -> b.initializer(...).persistent(CODEC)), sobre el ServerLevel del Limbo
    public static void register();               // CommandRegistrationCallback: /ancestralcraft hidra iniciar|reiniciar, nivel de permiso 2
    public static void tick(ServerLevel limbo);
    public static boolean peleaActiva(ServerLevel limbo);
    public static boolean enArena(Vec3 p);       // radio horizontal ≤ RADIO_ARENA + 1, y entre CIMA_Y - 2 y CIMA_Y + 40
    public static void iniciar(ServerLevel limbo);       // no hace nada si activa o en enfriamiento
    public static void alMorirHidra(ServerLevel limbo);  // la llama HidraEntity.die
}
```

Comportamiento:
- **Inicio:** cada 10 ticks, si no está `activa` y `gameTime ≥ finEnfriamiento`, y un jugador vivo en supervivencia está sobre un bloque a distancia horizontal ≤ 1,5 del centro y en `y == CIMA_Y`, se llama a `iniciar`.
- **`iniciar`:**
  - Crea la hidra en `(centro, CIMA_Y + 30)`, que baja volando, y guarda su UUID en el estado.
  - Coloca barrotes de hierro sobre la llegada de la escalera: en `y = CIMA_Y - 1`, cada bloque de aire con `RADIO_NUCLEO < d ≤ RADIO_ESCALERA` y un ángulo dentro de `VENTANA_LLEGADA`. Usa el mismo cálculo que `construirArena`; convierte `anguloNorte` y `VENTANA_LLEGADA` en `static` de paquete.
  - Hace sonar `ENDER_DRAGON_GROWL` para todos los jugadores de la arena.
- **Retirada:** si está `activa` y no hay jugadores vivos en la arena durante 600 ticks seguidos, la hidra hace `discard()` y emite partículas. Después el estado pasa a `activa=false` sin enfriamiento y se retiran los barrotes. El contador es estático y no se guarda; tras un reinicio empieza de 0.
- **Desaparición sin muerte:** si está `activa` y la entidad con ese UUID no existe y el chunk del centro está cargado durante 100 ticks, se trata como una retirada.
- **`alMorirHidra`:** `activa=false`, `finEnfriamiento = gameTime + 12000` y retirada de barrotes.
- **Comando:**
  - `/ancestralcraft hidra iniciar` ignora el enfriamiento, pero no inicia si ya hay una pelea activa.
  - `/ancestralcraft hidra reiniciar` elimina la hidra de la arena, retira los barrotes y deja el estado en `(false, 0, empty)`.

- [ ] **Paso 1:** implementar `LimboArenaJefe` y conectarla. `./gradlew build` debe terminar con `BUILD SUCCESSFUL`.
- [ ] **Paso 2: probar el inicio por comando.**
  - Ejecuta `rcon "ancestralcraft hidra iniciar"`.
  - Debe haber 1 hidra con Y > 250 que baja hasta `CIMA_Y` en menos de 20 s.
  - En `0 232 668`, sobre la llegada, ejecuta `execute in ancestralcraft:limbo if block … minecraft:iron_bars`. Antes, busca una coordenada de la llegada con el mismo cálculo y apúntala en la prueba.
- [ ] **Paso 3: probar la retirada.** Sin jugadores en el servidor, a los 30 s no queda ninguna hidra y no hay barrotes.
- [ ] **Paso 4: probar el enfriamiento.**
  - Ejecuta `iniciar` y después `kill @e[type=ancestralcraft:hidra]`.
  - Las escamas y la XP caen en el centro y no hay barrotes.
  - Si llamas a `LimboArenaJefe.iniciar` desde el código, no hace nada mientras dure el enfriamiento. Para probarlo, el comando `iniciar` acepta el argumento opcional `respetar_enfriamiento`, que debe responder "En enfriamiento".
- [ ] **Paso 5 (puntos de revisión 3 y 4): probar dos inicios seguidos y la desaparición.**
  - Ejecuta `iniciar` dos veces seguidas: debe haber exactamente 1 hidra.
  - Ejecuta `reiniciar` y luego `iniciar`. Para comprobar la desaparición sin muerte, saca la hidra del Limbo con `execute as @e[type=ancestralcraft:hidra] in minecraft:overworld run tp @s 0 200 0`.
  - A los 5 s debe estar `activa=false`, sin barrotes y sin escamas en el centro. Después, ejecuta `reiniciar` para limpiar.
- [ ] **Paso 6 (punto de revisión 1): probar un reinicio a mitad de pelea.**
  - Ejecuta `iniciar`, espera 25 s y corta 1 cabeza.
  - Detén el servidor, que guarda el mundo, y vuelve a arrancarlo.
  - Debe haber 1 hidra con 8 cabezas, 1 de ellas muñón o renacida según el tiempo pasado, y los barrotes deben seguir puestos.

---

### Tarea 6: Modelo, textura, animaciones y renderer

**Archivos:**
- Crear: `blockbench/hidra.bbmodel`. Es una copia de `hidra_boceto.bbmodel` sin el grupo `referencia_jugador`, con UVs, textura y animaciones.
- Crear: `textures/entity/hidra.png` (256×256).
- Crear: `entity/client/model/HidraModel.java`, `entity/client/animation/HidraAnimations.java`, `entity/client/state/HidraRenderState.java` y `entity/client/HidraRenderer.java`.
- Modificar: `ModEntityModelLayers` (`HIDRA` y su registro), y en `AncestralCraftClient`, cambiar `NoopRenderer` por `HidraRenderer` para `HIDRA`.

**Interfaces:**
- Consume: `HidraEntity.bitsCabezas()`, `volando()`, `fase()` y los eventos `EV_*` de la Tarea 4.
- Produce:
  - `HidraRenderState` con `int bitsCabezas`, `boolean volando`, `int fase`, más un `AnimationState` por animación: `reposo`, `caminar`, `volar`, `garra`, `mordida`, `aliento`, `coletazo`, `rugido` y `muerte`.
  - La entidad tiene esos mismos `AnimationState` y los activa en `handleEntityEvent`, como `GargolaEntity`.

Pasos:
- [ ] **Paso 1: preparar el modelo y la textura.**
  - Con Blockbench MCP (`scratchpad/bb/bb.py`), abre el boceto, borra `referencia_jugador` y genera las UVs automáticas por caja (`box_uv`, 256×256).
  - Pinta la textura con un script de Pillow, en la línea de `scratchpad/bb/guardias_pintar.py`:
    - Escamas azul oscuro (#1b2a4a–#2c4a7a) con vetas negras (#0a0d16).
    - Vientre y membranas de las alas en un azul más claro y desaturado (#4a6a8a).
    - Ojos cian brillantes (#5ff0ff) en `craneo_n`.
    - Cuernos, púas y dientes en hueso (#cfc4a8).
  - Envía al usuario las capturas de frente, de lado y desde arriba, y espera su aprobación antes de seguir.
- [ ] **Paso 2: crear las 9 animaciones en Blockbench.**
  - Animaciones: `reposo` (cuellos ondulando, en bucle), `caminar` (en bucle), `volar` (en bucle), `garra`, `mordida`, `aliento`, `coletazo`, `rugido` y `muerte`.
  - Envía al usuario capturas de fotogramas clave de `garra`, `aliento` y `volar`.
- [ ] **Paso 3: exportar el modelo y las animaciones.**
  - Exporta en formato `modded_entity` y como animaciones Java, siguiendo `scratchpad/bb/integrar_guardias.py` (`capa()` y `animaciones()`).
  - `HidraModel.setupAnim`:
    - Aplica las animaciones según el estado.
    - En cada cabeza `i`, oculta `cabeza_i` (`visible=false`) si está en `MUNON` o `QUEMADA`.
- [ ] **Paso 4: escribir `HidraRenderer`.**
  - Extiende `MobRenderer`, con sombra de 3,0.
  - En `scale(...)` (o el equivalente de 26.3 para `poseStack.scale`), escala ×3.
  - Usa la textura `textures/entity/hidra.png`.
  - `HidraCabezaEntity` sigue con `NoopRenderer`. Las llamas de los muñones salen del servidor (Tarea 3).
- [ ] **Paso 5: comprobar en el cliente.**
  - Ejecuta `./gradlew runClient` y entra al mundo de prueba.
  - Invoca la hidra y haz una captura con `scratchpad/captura.ps1`.
  - El registro `client.log` no debe tener `Missing`, `Exception` ni `Unknown part`.
  - Envía la captura al usuario.

---

### Tarea 7: Cabeza de Hidra (trofeo) y botín final

**Archivos:**
- Crear: `item/custom/CabezaHidraBlock.java`, que extiende `HorizontalDirectionalBlock`.
  - Usa `FACING` y `getStateForPlacement` mirando al jugador.
  - Forma `Block.box(2, 0, 2, 14, 12, 14)`, `noOcclusion()`, `strength(1.0F)` y `SoundType.BONE_BLOCK`.
- Modificar: `item/ModBlocks.java`.
  - Añade `CABEZA_HIDRA`. Hace falta un `registerBlock` con su propia descripción: añade un parámetro `ItemLore` a `registerBlockItem` y conserva el uso actual con `Descripciones.BLOQUE_ANCESTRAL`.
  - Añade `Descripciones.CABEZA_HIDRA`.
- Crear: `assets/ancestralcraft/models/block/cabeza_hidra.json`, un modelo Java de bloque exportado de Blockbench.
  - Es una sola cabeza del modelo (`cabeza_1` sin el cuello) reducida para caber en 16×16×16.
  - Usa la textura `textures/block/cabeza_hidra.png`, un recorte de la textura de la hidra.
- Modificar: `datagen/ModModelProvider.java`. Genera el `blockstate` con rotación horizontal por `FACING` sobre el modelo de arriba, y el objeto con ese mismo modelo.
- Modificar: `datagen/ModBlockLootTableProvider.java` (`dropSelf`), los 3 archivos de `lang` (`block.ancestralcraft.cabeza_hidra` = "Hydra Head" / "Cabeza de Hidra") y la pestaña creativa.
- Modificar: `HidraEntity.die`, para que suelte también 1 `CABEZA_HIDRA`.

- [ ] **Paso 1:** exportar el modelo de bloque y la textura. Envía al usuario una vista del bloque.
- [ ] **Paso 2:** registrar el bloque, generar los datos y soltarlo como botín. `./gradlew runDatagen build` debe terminar con `BUILD SUCCESSFUL`.
- [ ] **Paso 3: comprobar en el servidor.**
  - Ejecuta `iniciar` y después `kill`.
  - Con `execute in ancestralcraft:limbo if entity @e[type=item,nbt={Item:{id:"ancestralcraft:cabeza_hidra"}}]`, debe haber 1 objeto.
- [ ] **Paso 4: comprobar en el cliente.**
  - En el Overworld, coloca la cabeza mirando a las 4 direcciones (en el Limbo no se pueden colocar bloques).
  - Haz una captura y envíasela al usuario.

---

### Tarea 8: Comprobación final

- [ ] **Paso 1:** ejecutar `./gradlew test build` y comprobar que termina en `BUILD SUCCESSFUL`.
- [ ] **Paso 2:** repetir en el servidor la batería de las Tareas 3, 5 y 7 de una vez, en un script `scratchpad/prueba_hidra.py`. Todas las líneas deben dar `OK`.
- [ ] **Paso 3:** contar al usuario qué se verificó y qué no. Sin un jugador real queda sin verificar:
  - La sensación del combate y la dificultad.
  - Que las cabezas se lean bien en movimiento.
  - Que las zonas de golpe coincidan con el modelo animado. Las zonas siguen la pose de reposo, no la animación.
