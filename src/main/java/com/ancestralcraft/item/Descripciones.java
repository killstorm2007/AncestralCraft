package com.ancestralcraft.item;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/** Textos de descripción (lore) de todos los objetos del mod, con un formato común. */
public final class Descripciones {

    private static final int GRIS = 0xAAAAAA;
    private static final int BLANCO = 0xF0F0F0;
    private static final int ORO = 0xFFAA00;
    private static final int AQUA = 0x55FFFF;
    private static final int MORADO = 0xC77DFF;
    private static final int VERDE = 0x7CFC7C;
    private static final int ROJO = 0xFF5555;
    private static final int AMARILLO = 0xFFFF55;

    private Descripciones() {
    }

    private static MutableComponent texto(String s, int color) {
        return Component.literal(s).withStyle(st -> st.withColor(color).withItalic(false));
    }

    /** Frase de ambientación, en cursiva gris. */
    private static MutableComponent ambiente(String s) {
        return Component.literal(s).withStyle(st -> st.withColor(0x8C8C9C).withItalic(true));
    }

    private static MutableComponent titulo(String s, int color) {
        return Component.literal(s).withStyle(st -> st.withColor(color).withItalic(false).withBold(true));
    }

    private static MutableComponent stat(String nombre, String valor, int color) {
        return texto(" • " + nombre + ": ", GRIS).append(texto(valor, color));
    }

    private static MutableComponent punto(String s, int color) {
        return texto(" • " + s, color);
    }

    private static MutableComponent vacio() {
        return Component.empty();
    }

    private static ItemLore lore(Component... lineas) {
        return new ItemLore(List.of(lineas));
    }

    // =========================================================
    // ARMADURAS
    // =========================================================

    public static ItemLore armaduraAncestral(int durabilidad) {
        return lore(
                ambiente("Forjada con Lingotes Ancestrales sobre netherita."),
                vacio(),
                titulo("Armadura Ancestral completa (4 piezas):", ORO),
                stat("Armadura", "26", BLANCO),
                stat("Dureza", "16", BLANCO),
                stat("Resistencia al empuje", "100%", BLANCO),
                stat("Salud máxima", "+4 (+2 ❤)", ROJO),
                stat("Encantabilidad", "20", BLANCO),
                vacio(),
                stat("Durabilidad de esta pieza", String.valueOf(durabilidad), BLANCO),
                punto("No se quema en fuego ni lava", GRIS),
                punto("Se repara con Lingote Ancestral", GRIS),
                vacio(),
                texto("Mejórala a Armadura del Limbo con la", MORADO),
                texto("Plantilla del Limbo y Escama de Hidra.", MORADO)
        );
    }

    public static ItemLore armaduraLimbo(int durabilidad) {
        return lore(
                ambiente("Templada con escamas de la Hidra del Limbo."),
                vacio(),
                titulo("Armadura del Limbo completa (4 piezas):", AQUA),
                stat("Armadura", "34 (máximo efectivo: 30)", BLANCO),
                stat("Dureza", "20", BLANCO),
                stat("Resistencia al empuje", "100%", BLANCO),
                stat("Salud máxima", "+8 (+4 ❤)", ROJO),
                stat("Encantabilidad", "25", BLANCO),
                stat("Bono de set", "-30% de daño de criaturas del Limbo", MORADO),
                vacio(),
                stat("Durabilidad de esta pieza", String.valueOf(durabilidad), BLANCO),
                punto("No se quema en fuego ni lava", GRIS),
                punto("Se repara con Lingote Ancestral", GRIS)
        );
    }

    // =========================================================
    // MATERIALES
    // =========================================================

    public static final ItemLore PIEDRA_ANCESTRAL = lore(
            ambiente("Fragmento de una civilización olvidada."),
            vacio(),
            texto("Se encuentra en cofres de:", GRIS),
            punto("Ancient City, Bastiones, End City", BLANCO),
            punto("y Trial Chambers", BLANCO),
            vacio(),
            texto("Sirve para forjar Lingotes Ancestrales.", VERDE)
    );

    public static final ItemLore LINGOTE_ANCESTRAL = lore(
            ambiente("Metal antiguo que nunca pierde su brillo."),
            vacio(),
            texto("Receta: 4 Piedras Ancestrales, 4 diamantes", GRIS),
            texto("y 1 lingote de netherita.", GRIS),
            vacio(),
            texto("Sirve para:", VERDE),
            punto("Mejorar equipo de netherita a Ancestral", BLANCO),
            punto("  (mesa de herrería + plantilla de netherita)", GRIS),
            punto("Reparar el equipo Ancestral y del Limbo", BLANCO),
            punto("Crear el Bloque Ancestral (9 lingotes)", BLANCO)
    );

    public static final ItemLore BLOQUE_ANCESTRAL = lore(
            ambiente("Nueve Lingotes Ancestrales fundidos en uno."),
            vacio(),
            punto("Resistencia a explosiones: 1200", BLANCO),
            punto("Los pistones no pueden moverlo", BLANCO),
            punto("Requiere pico de diamante o superior", GRIS)
    );

    public static ItemLore esencia(String color, String fantasma) {
        return lore(
                ambiente("Lo que queda de un " + fantasma + "."),
                vacio(),
                texto("Se obtiene al derrotar a un " + fantasma, GRIS),
                texto("en la dimensión del Limbo.", GRIS),
                vacio(),
                texto("Sirve para crear:", VERDE),
                punto("Sello " + color, BLANCO),
                punto("Ceniza de Alma y Tótem de Alma", BLANCO),
                punto("Plantilla del Limbo", BLANCO)
        );
    }

    public static final ItemLore CENIZA_LIMBO = lore(
            ambiente("Polvo de las almas que nunca salieron del Limbo."),
            vacio(),
            texto("Se encuentra en cofres de:", GRIS),
            punto("Ancient City y Bastiones", BLANCO),
            punto("Torres de la Fortaleza del Limbo", BLANCO),
            vacio(),
            texto("Sirve para crear:", VERDE),
            punto("Ceniza de Alma, Tótem de Alma", BLANCO),
            punto("los 4 Sellos y la Plantilla del Limbo", BLANCO)
    );

    public static final ItemLore ESENCIA_ALMA = lore(
            ambiente("Un pedazo de tu propia alma."),
            vacio(),
            texto("Se obtiene al activarse un Tótem de Alma", GRIS),
            texto("(2 por cada uso).", GRIS),
            vacio(),
            texto("Sirve para crear Ceniza de Alma.", VERDE)
    );

    public static final ItemLore CENIZA_ALMA = lore(
            ambiente("Las cuatro esencias fundidas con tu alma."),
            vacio(),
            texto("Receta: 1 esencia de cada color, 4 Cenizas", GRIS),
            texto("del Limbo y 1 Esencia del Alma.", GRIS),
            vacio(),
            texto("Sirve para:", VERDE),
            punto("Crear los 4 Sellos de los altares", BLANCO)
    );

    public static final ItemLore CABEZA_HIDRA = lore(
            ambiente("Sus ojos todavía brillan con fuego del alma."),
            vacio(),
            texto("Trofeo: la suelta la Hidra del Limbo al morir.", GRIS),
            texto("Se coloca mirando hacia quien la pone.", GRIS)
    );

    public static final ItemLore ESCAMA_HIDRA = lore(
            ambiente("Fría como el abismo y dura como la obsidiana."),
            vacio(),
            texto("La suelta la Hidra del Limbo, jefa de la", GRIS),
            texto("cima de la atalaya (más si quemas sus muñones).", GRIS),
            vacio(),
            texto("Sirve para:", VERDE),
            punto("Mejorar la armadura Ancestral a la del Limbo", BLANCO),
            punto("(con la Plantilla del Limbo, en la herrería)", GRIS)
    );

    public static final ItemLore PLANTILLA_LIMBO = lore(
            ambiente("Plantilla de herrería grabada con runas del Limbo."),
            vacio(),
            stat("Se aplica a", "Armadura Ancestral", BLANCO),
            stat("Material", "Escama de Hidra", BLANCO),
            stat("Resultado", "Armadura del Limbo", AQUA),
            vacio(),
            texto("Receta: plantilla de netherita, 4 Cenizas", GRIS),
            texto("del Limbo y 1 esencia de cada color.", GRIS)
    );

    // =========================================================
    // CONSUMIBLES
    // =========================================================

    public static final ItemLore CORAZON_ROJO = lore(
            ambiente("Late con una fuerza que no es tuya."),
            vacio(),
            texto("Al usarlo:", VERDE),
            punto("+1 ❤ de salud máxima permanente", ROJO),
            stat("Límite", "50 ❤ (100 de salud)", BLANCO),
            vacio(),
            texto("Se encuentra en cofres de estructuras raras", GRIS),
            texto("y de la Fortaleza del Limbo.", GRIS)
    );

    public static final ItemLore CORAZON_DEL_LIMBO = lore(
            ambiente("El Limbo devuelve lo que te quitó... y lo que te dio."),
            vacio(),
            texto("Al comerlo:", VERDE),
            punto("Tu salud máxima vuelve a 10 ❤", BLANCO),
            punto("Recuperas los corazones perdidos en el agua", BLANCO),
            punto("  del Limbo y con los Tótems de Alma", BLANCO),
            punto("Te cura por completo", BLANCO),
            vacio(),
            texto("⚠ También elimina los corazones ganados", ROJO),
            texto("   con Corazones Rojos.", ROJO)
    );

    public static final ItemLore CORAZON_AMARILLO = lore(
            ambiente("Un corazón lleno de energía dorada."),
            vacio(),
            texto("Al comerlo:", VERDE),
            stat("Absorción V", "+10 ❤ dorados durante 2:00", AMARILLO),
            vacio(),
            texto("Receta: Corazón del Limbo rodeado", GRIS),
            texto("de 8 bloques de oro.", GRIS)
    );

    public static final ItemLore TOTEM_ALMA = lore(
            ambiente("Tu alma paga el precio de seguir vivo."),
            vacio(),
            texto("Al morir con él en la mano:", VERDE),
            punto("Te salva como un Tótem de la Inmortalidad", BLANCO),
            punto("Pierdes 1 ❤ de salud máxima permanente", ROJO),
            punto("Recibes 2 Esencias del Alma", ORO)
    );

    // =========================================================
    // HERRAMIENTAS Y UTILIDADES
    // =========================================================

    public static final ItemLore PICO_ANCESTRAL = lore(
            ambiente("Parte la roca como si fuera arena."),
            vacio(),
            texto("Habilidad:", VERDE),
            punto("Mina un área de 3×3 en cada golpe", BLANCO),
            punto("Agáchate para minar un solo bloque", GRIS),
            vacio(),
            stat("Velocidad de minado", "11 (netherita: 9)", BLANCO),
            stat("Durabilidad", "3000", BLANCO),
            stat("Encantabilidad", "20", BLANCO),
            punto("No se quema en fuego ni lava", GRIS),
            punto("Se repara con Lingote Ancestral", GRIS)
    );

    public static final ItemLore ESPADA_ANCESTRAL = lore(
            ambiente("Su filo corta incluso lo que no toca."),
            vacio(),
            texto("Clic derecho: Tajo ancestral", VERDE),
            punto("Media luna que atraviesa enemigos", BLANCO),
            stat("Daño", "10", BLANCO),
            stat("Alcance", "12 bloques", BLANCO),
            stat("Espera", "6 s", BLANCO),
            vacio(),
            punto("Doble daño a las cabezas de la Hidra", ORO),
            stat("Durabilidad", "3000", BLANCO),
            punto("No se quema en fuego ni lava", GRIS),
            punto("Se repara con Lingote Ancestral", GRIS),
            vacio(),
            texto("Mejórala a Espada del Limbo con la", MORADO),
            texto("Plantilla del Limbo y Escama de Hidra.", MORADO)
    );

    public static final ItemLore ESPADA_LIMBO = lore(
            ambiente("La Hidra aún muerde desde dentro del acero."),
            vacio(),
            texto("Clic derecho: Tajo del Limbo", VERDE),
            stat("Daño", "14", BLANCO),
            stat("Alcance", "16 bloques", BLANCO),
            stat("Espera", "6 s", BLANCO),
            vacio(),
            texto("Agachado + clic derecho: Cabezas de la Hidra", AQUA),
            punto("3 cabezas muerden a los monstruos cercanos", BLANCO),
            stat("Duración", "10 s", BLANCO),
            stat("Espera", "30 s", BLANCO),
            vacio(),
            punto("Doble daño a las cabezas de la Hidra", ORO),
            punto("y quema sus muñones al cortarlas", ORO),
            stat("Durabilidad", "5000", BLANCO),
            punto("No se quema en fuego ni lava", GRIS),
            punto("Se repara con Ceniza del Limbo", GRIS)
    );

    public static final ItemLore BOLSA = lore(
            ambiente("Cabe más dentro que fuera."),
            vacio(),
            texto("Clic derecho para abrirla.", VERDE),
            stat("Capacidad", "27 espacios", ORO),
            punto("Guarda objetos sin ocupar tu inventario", BLANCO),
            punto("No se quema en fuego ni lava", GRIS)
    );

    public static ItemLore sello(String color, int colorTexto) {
        List<Component> lineas = new ArrayList<>(List.of(
                ambiente("Un sello que vibra cerca de su altar."),
                vacio(),
                texto("Colócalo con clic derecho en el altar " + color.toLowerCase(), colorTexto),
                texto("del palacio de la Fortaleza del Limbo.", GRIS),
                vacio(),
                texto("Con los 4 sellos colocados se abre", MORADO),
                texto("el pasadizo secreto tras el trono.", MORADO),
                vacio(),
                texto("Receta: 4 Esencias " + plural(color) + ", 4 Cenizas", GRIS),
                texto("del Limbo y 1 Ceniza de Alma.", GRIS)
        ));
        return new ItemLore(lineas);
    }

    private static String plural(String color) {
        return switch (color) {
            case "Negro" -> "Negras";
            case "Blanco" -> "Blancas";
            case "Rojo" -> "Rojas";
            default -> "Amarillas";
        };
    }
}
