package com.ancestralcraft.item;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.component.ItemLore;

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

    // Los textos van en los archivos de idioma: aquí solo se escriben sus claves.

    private static MutableComponent texto(String clave, int color, Object... args) {
        return Component.translatable(clave, args).withStyle(st -> st.withColor(color).withItalic(false));
    }

    /** Frase de ambientación, en cursiva gris. */
    private static MutableComponent ambiente(String clave, Object... args) {
        return Component.translatable(clave, args).withStyle(st -> st.withColor(0x8C8C9C).withItalic(true));
    }

    private static MutableComponent titulo(String clave, int color) {
        return Component.translatable(clave).withStyle(st -> st.withColor(color).withItalic(false).withBold(true));
    }

    private static MutableComponent suelto(String s, int color) {
        return Component.literal(s).withStyle(st -> st.withColor(color).withItalic(false));
    }

    /** El valor puede ser una clave de idioma o un número tal cual. */
    private static MutableComponent stat(String clave, String valor, int color) {
        return suelto(" • ", GRIS).append(texto(clave, GRIS)).append(suelto(": ", GRIS))
                .append(valor.startsWith("desc.") ? texto(valor, color) : suelto(valor, color));
    }

    private static MutableComponent punto(String clave, int color) {
        return suelto(" • ", color).append(texto(clave, color));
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
                ambiente("desc.ancestralcraft.forjada_con_lingotes_ancestrales_sobre_nethe"),
                vacio(),
                titulo("desc.ancestralcraft.armadura_ancestral_completa_4_piezas", ORO),
                stat("desc.ancestralcraft.armadura", "26", BLANCO),
                stat("desc.ancestralcraft.dureza", "16", BLANCO),
                stat("desc.ancestralcraft.resistencia_al_empuje", "100%", BLANCO),
                stat("desc.ancestralcraft.salud_maxima", "+4 (+2 ❤)", ROJO),
                stat("desc.ancestralcraft.encantabilidad", "20", BLANCO),
                vacio(),
                stat("desc.ancestralcraft.durabilidad_de_esta_pieza", String.valueOf(durabilidad), BLANCO),
                punto("desc.ancestralcraft.no_se_quema_en_fuego_ni_lava", GRIS),
                punto("desc.ancestralcraft.se_repara_con_lingote_ancestral", GRIS),
                vacio(),
                texto("desc.ancestralcraft.mejorala_a_armadura_del_limbo_con_la", MORADO),
                texto("desc.ancestralcraft.plantilla_del_limbo_y_escama_de_hidra", MORADO)
        );
    }

    public static ItemLore armaduraLimbo(int durabilidad) {
        return lore(
                ambiente("desc.ancestralcraft.templada_con_escamas_de_la_hidra_del_limbo"),
                vacio(),
                titulo("desc.ancestralcraft.armadura_del_limbo_completa_4_piezas", AQUA),
                stat("desc.ancestralcraft.armadura", "desc.ancestralcraft.34_maximo_efectivo_30", BLANCO),
                stat("desc.ancestralcraft.dureza", "20", BLANCO),
                stat("desc.ancestralcraft.resistencia_al_empuje", "100%", BLANCO),
                stat("desc.ancestralcraft.salud_maxima", "+8 (+4 ❤)", ROJO),
                stat("desc.ancestralcraft.encantabilidad", "25", BLANCO),
                stat("desc.ancestralcraft.bono_de_set", "desc.ancestralcraft.30_de_dano_de_criaturas_del_limbo", MORADO),
                vacio(),
                stat("desc.ancestralcraft.durabilidad_de_esta_pieza", String.valueOf(durabilidad), BLANCO),
                punto("desc.ancestralcraft.no_se_quema_en_fuego_ni_lava", GRIS),
                punto("desc.ancestralcraft.se_repara_con_lingote_ancestral", GRIS)
        );
    }

    // =========================================================
    // MATERIALES
    // =========================================================

    public static final ItemLore PIEDRA_ANCESTRAL = lore(
            ambiente("desc.ancestralcraft.fragmento_de_una_civilizacion_olvidada"),
            vacio(),
            texto("desc.ancestralcraft.se_encuentra_en_cofres_de", GRIS),
            punto("desc.ancestralcraft.ciudades_antiguas_bastiones_ciudades_del_end", BLANCO),
            punto("desc.ancestralcraft.y_camaras_de_prueba", BLANCO),
            vacio(),
            texto("desc.ancestralcraft.sirve_para_forjar_lingotes_ancestrales", VERDE)
    );

    public static final ItemLore LINGOTE_ANCESTRAL = lore(
            ambiente("desc.ancestralcraft.metal_antiguo_que_nunca_pierde_su_brillo"),
            vacio(),
            texto("desc.ancestralcraft.receta_4_piedras_ancestrales_4_diamantes", GRIS),
            texto("desc.ancestralcraft.y_1_lingote_de_netherita", GRIS),
            vacio(),
            texto("desc.ancestralcraft.sirve_para", VERDE),
            punto("desc.ancestralcraft.mejorar_equipo_de_netherita_a_ancestral", BLANCO),
            punto("desc.ancestralcraft.mesa_de_herreria_plantilla_de_netherita", GRIS),
            punto("desc.ancestralcraft.reparar_el_equipo_ancestral_y_la_armadura_de", BLANCO),
            punto("desc.ancestralcraft.crear_el_bloque_ancestral_9_lingotes", BLANCO)
    );

    public static final ItemLore BLOQUE_ANCESTRAL = lore(
            ambiente("desc.ancestralcraft.nueve_lingotes_ancestrales_fundidos_en_uno"),
            vacio(),
            punto("desc.ancestralcraft.resistencia_a_explosiones_1200", BLANCO),
            punto("desc.ancestralcraft.los_pistones_no_pueden_moverlo", BLANCO),
            punto("desc.ancestralcraft.requiere_pico_de_diamante_o_superior", GRIS)
    );

    /** {@code color}: negro, blanco, rojo o amarillo. */
    public static ItemLore esencia(String color) {
        Component fantasma = Component.translatable("entity.ancestralcraft.fantasma_" + color);
        return lore(
                ambiente("desc.ancestralcraft.resto_de", fantasma),
                vacio(),
                texto("desc.ancestralcraft.derrotar_a", GRIS, fantasma),
                texto("desc.ancestralcraft.en_la_dimension_del_limbo", GRIS),
                vacio(),
                texto("desc.ancestralcraft.sirve_para_crear", VERDE),
                punto("item.ancestralcraft.sello_" + color, BLANCO),
                punto("desc.ancestralcraft.ceniza_de_alma_y_totem_de_alma", BLANCO),
                punto("desc.ancestralcraft.plantilla_del_limbo", BLANCO)
        );
    }

    public static final ItemLore CENIZA_LIMBO = lore(
            ambiente("desc.ancestralcraft.polvo_de_las_almas_que_nunca_salieron_del_li"),
            vacio(),
            texto("desc.ancestralcraft.se_encuentra_en_cofres_de", GRIS),
            punto("desc.ancestralcraft.ciudades_antiguas_y_bastiones", BLANCO),
            punto("desc.ancestralcraft.torres_de_la_fortaleza_del_limbo", BLANCO),
            punto("desc.ancestralcraft.ruinas_del_limbo", BLANCO),
            vacio(),
            texto("desc.ancestralcraft.sirve_para_crear", VERDE),
            punto("desc.ancestralcraft.ceniza_de_alma_totem_de_alma", BLANCO),
            punto("desc.ancestralcraft.los_4_sellos_y_la_plantilla_del_limbo", BLANCO)
    );

    public static final ItemLore ESENCIA_ALMA = lore(
            ambiente("desc.ancestralcraft.un_pedazo_de_tu_propia_alma"),
            vacio(),
            texto("desc.ancestralcraft.se_obtiene_al_activarse_un_totem_de_alma", GRIS),
            texto("desc.ancestralcraft.2_por_cada_uso", GRIS),
            vacio(),
            texto("desc.ancestralcraft.sirve_para_crear_ceniza_de_alma", VERDE)
    );

    public static final ItemLore CENIZA_ALMA = lore(
            ambiente("desc.ancestralcraft.las_cuatro_esencias_fundidas_con_tu_alma"),
            vacio(),
            texto("desc.ancestralcraft.receta_1_esencia_de_cada_color_4_cenizas", GRIS),
            texto("desc.ancestralcraft.del_limbo_y_1_esencia_del_alma", GRIS),
            vacio(),
            texto("desc.ancestralcraft.sirve_para", VERDE),
            punto("desc.ancestralcraft.crear_los_4_sellos_de_los_altares", BLANCO)
    );

    public static final ItemLore CABEZA_HIDRA = lore(
            ambiente("desc.ancestralcraft.sus_ojos_todavia_brillan_con_fuego_del_alma"),
            vacio(),
            texto("desc.ancestralcraft.trofeo_la_suelta_la_hidra_del_limbo_al_morir", GRIS),
            texto("desc.ancestralcraft.se_coloca_mirando_hacia_quien_la_pone", GRIS)
    );

    public static final ItemLore CRISTAL_ALMA = lore(
            ambiente("desc.ancestralcraft.brilla_con_la_ultima_luz_de_un_alma"),
            vacio(),
            texto("desc.ancestralcraft.en_las_ruinas_del_limbo", GRIS),
            texto("desc.ancestralcraft.ilumina_sin_quemarse", GRIS)
    );

    public static final ItemLore ESCAMA_HIDRA = lore(
            ambiente("desc.ancestralcraft.fria_como_el_abismo_y_dura_como_la_obsidiana"),
            vacio(),
            texto("desc.ancestralcraft.la_suelta_la_hidra_del_limbo_jefa_de_la", GRIS),
            texto("desc.ancestralcraft.cima_de_la_atalaya_mas_si_quemas_sus_munones", GRIS),
            vacio(),
            texto("desc.ancestralcraft.sirve_para", VERDE),
            punto("desc.ancestralcraft.mejorar_a_nivel_del_limbo_la_armadura_ancest", BLANCO),
            punto("desc.ancestralcraft.y_la_espada_ancestral", BLANCO),
            punto("desc.ancestralcraft.con_la_plantilla_del_limbo_en_la_herreria", GRIS)
    );

    public static final ItemLore PLANTILLA_LIMBO = lore(
            ambiente("desc.ancestralcraft.plantilla_de_herreria_grabada_con_runas_del"),
            vacio(),
            stat("desc.ancestralcraft.se_aplica_a", "desc.ancestralcraft.armadura_y_espada_ancestrales", BLANCO),
            stat("desc.ancestralcraft.material", "desc.ancestralcraft.escama_de_hidra", BLANCO),
            stat("desc.ancestralcraft.resultado", "desc.ancestralcraft.equipo_del_limbo", AQUA),
            vacio(),
            texto("desc.ancestralcraft.receta_plantilla_de_netherita_4_cenizas", GRIS),
            texto("desc.ancestralcraft.del_limbo_y_1_esencia_de_cada_color", GRIS)
    );

    // =========================================================
    // CONSUMIBLES
    // =========================================================

    public static final ItemLore CORAZON_ROJO = lore(
            ambiente("desc.ancestralcraft.late_con_una_fuerza_que_no_es_tuya"),
            vacio(),
            texto("desc.ancestralcraft.al_usarlo", VERDE),
            punto("desc.ancestralcraft.1_de_salud_maxima_permanente", ROJO),
            stat("desc.ancestralcraft.limite", "desc.ancestralcraft.50_100_de_salud", BLANCO),
            vacio(),
            texto("desc.ancestralcraft.se_encuentra_en_cofres_de_estructuras_raras", GRIS),
            texto("desc.ancestralcraft.y_de_la_fortaleza_del_limbo", GRIS)
    );

    public static final ItemLore CORAZON_DEL_LIMBO = lore(
            ambiente("desc.ancestralcraft.el_limbo_devuelve_lo_que_te_quito_y_lo_que_t"),
            vacio(),
            texto("desc.ancestralcraft.al_comerlo", VERDE),
            punto("desc.ancestralcraft.tu_salud_maxima_vuelve_a_10", BLANCO),
            punto("desc.ancestralcraft.recuperas_los_corazones_perdidos_en_el_agua", BLANCO),
            punto("desc.ancestralcraft.del_limbo_y_con_los_totems_de_alma", BLANCO),
            punto("desc.ancestralcraft.te_cura_por_completo", BLANCO),
            vacio(),
            texto("desc.ancestralcraft.tambien_elimina_los_corazones_ganados", ROJO),
            texto("desc.ancestralcraft.con_corazones_rojos", ROJO)
    );

    public static final ItemLore CORAZON_AMARILLO = lore(
            ambiente("desc.ancestralcraft.un_corazon_lleno_de_energia_dorada"),
            vacio(),
            texto("desc.ancestralcraft.al_comerlo", VERDE),
            stat("desc.ancestralcraft.absorcion_v", "desc.ancestralcraft.10_dorados_durante_2_00", AMARILLO),
            vacio(),
            texto("desc.ancestralcraft.receta_corazon_del_limbo_rodeado", GRIS),
            texto("desc.ancestralcraft.de_8_bloques_de_oro", GRIS)
    );

    public static final ItemLore TOTEM_ALMA = lore(
            ambiente("desc.ancestralcraft.tu_alma_paga_el_precio_de_seguir_vivo"),
            vacio(),
            texto("desc.ancestralcraft.al_morir_con_el_en_la_mano", VERDE),
            punto("desc.ancestralcraft.te_salva_como_un_totem_de_la_inmortalidad", BLANCO),
            punto("desc.ancestralcraft.pierdes_1_de_salud_maxima_permanente", ROJO),
            punto("desc.ancestralcraft.recibes_2_esencias_del_alma", ORO)
    );

    // =========================================================
    // HERRAMIENTAS Y UTILIDADES
    // =========================================================

    public static final ItemLore PICO_ANCESTRAL = lore(
            ambiente("desc.ancestralcraft.parte_la_roca_como_si_fuera_arena"),
            vacio(),
            texto("desc.ancestralcraft.habilidad", VERDE),
            punto("desc.ancestralcraft.mina_un_area_de_33_en_cada_golpe", BLANCO),
            punto("desc.ancestralcraft.agachate_para_minar_un_solo_bloque", GRIS),
            vacio(),
            stat("desc.ancestralcraft.velocidad_de_minado", "desc.ancestralcraft.11_netherita_9", BLANCO),
            stat("desc.ancestralcraft.durabilidad", "3000", BLANCO),
            stat("desc.ancestralcraft.encantabilidad", "20", BLANCO),
            punto("desc.ancestralcraft.no_se_quema_en_fuego_ni_lava", GRIS),
            punto("desc.ancestralcraft.se_repara_con_lingote_ancestral", GRIS)
    );

    public static final ItemLore ESPADA_ANCESTRAL = lore(
            ambiente("desc.ancestralcraft.su_filo_corta_incluso_lo_que_no_toca"),
            vacio(),
            texto("desc.ancestralcraft.clic_derecho_tajo_ancestral", VERDE),
            punto("desc.ancestralcraft.media_luna_que_atraviesa_enemigos", BLANCO),
            stat("desc.ancestralcraft.dano", "10", BLANCO),
            stat("desc.ancestralcraft.alcance", "desc.ancestralcraft.12_bloques", BLANCO),
            stat("desc.ancestralcraft.espera", "6 s", BLANCO),
            vacio(),
            punto("desc.ancestralcraft.doble_dano_a_las_cabezas_de_la_hidra", ORO),
            stat("desc.ancestralcraft.durabilidad", "3000", BLANCO),
            punto("desc.ancestralcraft.no_se_quema_en_fuego_ni_lava", GRIS),
            punto("desc.ancestralcraft.se_repara_con_lingote_ancestral", GRIS),
            vacio(),
            texto("desc.ancestralcraft.mejorala_a_espada_del_limbo_con_la", MORADO),
            texto("desc.ancestralcraft.plantilla_del_limbo_y_escama_de_hidra", MORADO)
    );

    public static final ItemLore ESPADA_LIMBO = lore(
            ambiente("desc.ancestralcraft.la_hidra_aun_muerde_desde_dentro_del_acero"),
            vacio(),
            texto("desc.ancestralcraft.clic_derecho_tajo_del_limbo", VERDE),
            stat("desc.ancestralcraft.dano", "14", BLANCO),
            stat("desc.ancestralcraft.alcance", "desc.ancestralcraft.16_bloques", BLANCO),
            stat("desc.ancestralcraft.espera", "6 s", BLANCO),
            vacio(),
            texto("desc.ancestralcraft.agachado_clic_derecho_cabezas_de_la_hidra", AQUA),
            punto("desc.ancestralcraft.3_cabezas_muerden_a_los_monstruos_cercanos", BLANCO),
            stat("desc.ancestralcraft.duracion", "10 s", BLANCO),
            stat("desc.ancestralcraft.espera", "30 s", BLANCO),
            vacio(),
            punto("desc.ancestralcraft.doble_dano_a_las_cabezas_de_la_hidra", ORO),
            punto("desc.ancestralcraft.y_quema_sus_munones_al_cortarlas", ORO),
            stat("desc.ancestralcraft.durabilidad", "5000", BLANCO),
            punto("desc.ancestralcraft.no_se_quema_en_fuego_ni_lava", GRIS),
            punto("desc.ancestralcraft.se_repara_con_ceniza_del_limbo", GRIS)
    );

    public static final ItemLore BOLSA = lore(
            ambiente("desc.ancestralcraft.cabe_mas_dentro_que_fuera"),
            vacio(),
            texto("desc.ancestralcraft.clic_derecho_para_abrirla", VERDE),
            stat("desc.ancestralcraft.capacidad", "desc.ancestralcraft.27_espacios", ORO),
            punto("desc.ancestralcraft.guarda_objetos_sin_ocupar_tu_inventario", BLANCO),
            punto("desc.ancestralcraft.no_se_quema_en_fuego_ni_lava", GRIS)
    );

    /** {@code color}: negro, blanco, rojo o amarillo; {@code esencia}: nombre de la esencia de ese color. */
    public static ItemLore sello(String color, String esencia, int colorTexto) {
        return lore(
                ambiente("desc.ancestralcraft.un_sello_que_vibra_cerca_de_su_altar"),
                vacio(),
                texto("desc.ancestralcraft.colocar_en_altar", colorTexto, Component.translatable("color.ancestralcraft." + color)),
                texto("desc.ancestralcraft.del_palacio_de_la_fortaleza_del_limbo", GRIS),
                vacio(),
                texto("desc.ancestralcraft.con_los_4_sellos_colocados_se_abre", MORADO),
                texto("desc.ancestralcraft.el_pasadizo_secreto_tras_el_trono", MORADO),
                vacio(),
                texto("desc.ancestralcraft.receta_sello", GRIS, Component.translatable("item.ancestralcraft." + esencia)),
                texto("desc.ancestralcraft.receta_sello_2", GRIS)
        );
    }
}
