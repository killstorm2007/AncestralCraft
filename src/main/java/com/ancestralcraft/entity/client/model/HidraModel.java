package com.ancestralcraft.entity.client.model;

import com.ancestralcraft.entity.client.animation.HidraAnimations;
import com.ancestralcraft.entity.client.state.HidraRenderState;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Hidra del Limbo, generada desde blockbench/hidra.bbmodel (a 1/3 de escala; el renderer la dibuja x3).
 * Las cabezas cortadas (muñón) o quemadas se ocultan: queda el cuello hasta el segmento d.
 */
public class HidraModel extends EntityModel<HidraRenderState> {

    private final ModelPart[] cabezas = new ModelPart[8];
    private final ModelPart[] mandibulas = new ModelPart[8];
    private final ModelPart[][] cuellos = new ModelPart[8][4];
    private final KeyframeAnimation reposo;
    private final KeyframeAnimation caminar;
    private final KeyframeAnimation volar;
    private final KeyframeAnimation garra;
    private final KeyframeAnimation mordida;
    private final KeyframeAnimation aliento;
    private final KeyframeAnimation coletazo;
    private final KeyframeAnimation rugido;
    private final KeyframeAnimation muerte;

    public HidraModel(ModelPart root) {
        super(root);
        ModelPart cuerpo = root.getChild("cuerpo");
        for (int i = 0; i < 8; i++) {
            int n = i + 1;
            cuellos[i][0] = cuerpo.getChild("cuello_" + n + "_a");
            cuellos[i][1] = cuellos[i][0].getChild("cuello_" + n + "_b");
            cuellos[i][2] = cuellos[i][1].getChild("cuello_" + n + "_c");
            cuellos[i][3] = cuellos[i][2].getChild("cuello_" + n + "_d");
            cabezas[i] = cuellos[i][3].getChild("cabeza_" + n);
            mandibulas[i] = cabezas[i].getChild("mandibula_" + n);
        }
        this.reposo = HidraAnimations.REPOSO.bake(root);
        this.caminar = HidraAnimations.CAMINAR.bake(root);
        this.volar = HidraAnimations.VOLAR.bake(root);
        this.garra = HidraAnimations.GARRA.bake(root);
        this.mordida = HidraAnimations.MORDIDA.bake(root);
        this.aliento = HidraAnimations.ALIENTO.bake(root);
        this.coletazo = HidraAnimations.COLETAZO.bake(root);
        this.rugido = HidraAnimations.RUGIDO.bake(root);
        this.muerte = HidraAnimations.MUERTE.bake(root);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition cuerpo = partdefinition.addOrReplaceChild("cuerpo", CubeListBuilder.create().texOffs(0, 0).addBox(-12.0F, -10.0F, -14.0F, 24.0F, 18.0F, 42.0F, new CubeDeformation(0.0F))
        .texOffs(236, 229).addBox(-10.0F, -7.0F, -17.0F, 20.0F, 17.0F, 9.0F, new CubeDeformation(0.0F))
        .texOffs(200, 162).addBox(-9.0F, 8.0F, -8.0F, 18.0F, 2.0F, 34.0F, new CubeDeformation(0.0F))
        .texOffs(94, 202).addBox(-1.0F, -14.0F, -10.0F, 2.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(360, 242).addBox(-1.0F, -13.0F, -5.0F, 2.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(280, 305).addBox(-1.0F, -14.0F, 0.0F, 2.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(80, 361).addBox(-1.0F, -13.0F, 5.0F, 2.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(270, 324).addBox(-1.0F, -14.0F, 10.0F, 2.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(362, 36).addBox(-1.0F, -13.0F, 15.0F, 2.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(360, 9).addBox(-1.0F, -14.0F, 20.0F, 2.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(362, 42).addBox(-1.0F, -13.0F, 25.0F, 2.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 2.0F, 0.0F));

        PartDefinition cola = cuerpo.addOrReplaceChild("cola", CubeListBuilder.create().texOffs(238, 0).addBox(-5.0F, -4.0F, 0.0F, 10.0F, 9.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 28.0F, 0.1396F, 0.0F, 0.0F));

        PartDefinition cola_b = cola.addOrReplaceChild("cola_b", CubeListBuilder.create().texOffs(38, 301).addBox(-3.5F, -3.0F, 0.0F, 7.0F, 6.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 1.0F, 12.0F, -0.1047F, 0.0F, 0.0F));

        PartDefinition cola_c = cola_b.addOrReplaceChild("cola_c", CubeListBuilder.create().texOffs(76, 329).addBox(-2.0F, -2.5F, 0.0F, 4.0F, 4.0F, 11.0F, new CubeDeformation(0.0F))
        .texOffs(328, 302).addBox(-4.0F, -1.5F, 9.0F, 8.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.5F, 12.0F, -0.1396F, 0.0F, 0.0F));

        PartDefinition pata_del_der = cuerpo.addOrReplaceChild("pata_del_der", CubeListBuilder.create().texOffs(160, 301).addBox(-4.0F, -2.0F, -4.0F, 9.0F, 14.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(174, 209).addBox(-3.0F, 11.0F, -3.0F, 7.0F, 8.0F, 6.0F, new CubeDeformation(0.0F))
        .texOffs(308, 216).addBox(-4.0F, 18.0F, -7.0F, 9.0F, 2.0F, 10.0F, new CubeDeformation(0.0F))
        .texOffs(278, 158).addBox(3.0F, 18.5F, -9.0F, 2.0F, 1.5F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(286, 158).addBox(0.0F, 18.5F, -9.0F, 2.0F, 1.5F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(294, 158).addBox(-3.0F, 18.5F, -9.0F, 2.0F, 1.5F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(13.0F, 2.0F, -9.0F));

        PartDefinition pata_tra_der = cuerpo.addOrReplaceChild("pata_tra_der", CubeListBuilder.create().texOffs(304, 150).addBox(-4.0F, -2.0F, -4.0F, 9.0F, 14.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(210, 260).addBox(-3.0F, 11.0F, -3.0F, 7.0F, 8.0F, 6.0F, new CubeDeformation(0.0F))
        .texOffs(328, 278).addBox(-4.0F, 18.0F, -7.0F, 9.0F, 2.0F, 10.0F, new CubeDeformation(0.0F))
        .texOffs(194, 310).addBox(3.0F, 18.5F, -9.0F, 2.0F, 1.5F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(322, 16).addBox(0.0F, 18.5F, -9.0F, 2.0F, 1.5F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(330, 16).addBox(-3.0F, 18.5F, -9.0F, 2.0F, 1.5F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(13.0F, 2.0F, 23.0F));

        PartDefinition pata_del_izq = cuerpo.addOrReplaceChild("pata_del_izq", CubeListBuilder.create().texOffs(304, 172).addBox(-5.0F, -2.0F, -4.0F, 9.0F, 14.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(338, 148).addBox(-4.0F, 11.0F, -3.0F, 7.0F, 8.0F, 6.0F, new CubeDeformation(0.0F))
        .texOffs(328, 290).addBox(-5.0F, 18.0F, -7.0F, 9.0F, 2.0F, 10.0F, new CubeDeformation(0.0F))
        .texOffs(334, 105).addBox(-5.0F, 18.5F, -9.0F, 2.0F, 1.5F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(338, 16).addBox(-2.0F, 18.5F, -9.0F, 2.0F, 1.5F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(342, 105).addBox(1.0F, 18.5F, -9.0F, 2.0F, 1.5F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(-13.0F, 2.0F, -9.0F));

        PartDefinition pata_tra_izq = cuerpo.addOrReplaceChild("pata_tra_izq", CubeListBuilder.create().texOffs(308, 194).addBox(-5.0F, -2.0F, -4.0F, 9.0F, 14.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(338, 162).addBox(-4.0F, 11.0F, -3.0F, 7.0F, 8.0F, 6.0F, new CubeDeformation(0.0F))
        .texOffs(318, 328).addBox(-5.0F, 18.0F, -7.0F, 9.0F, 2.0F, 10.0F, new CubeDeformation(0.0F))
        .texOffs(180, 342).addBox(-5.0F, 18.5F, -9.0F, 2.0F, 1.5F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(346, 16).addBox(-2.0F, 18.5F, -9.0F, 2.0F, 1.5F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(240, 348).addBox(1.0F, 18.5F, -9.0F, 2.0F, 1.5F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(-13.0F, 2.0F, 23.0F));

        PartDefinition ala_der = cuerpo.addOrReplaceChild("ala_der", CubeListBuilder.create().texOffs(152, 328).addBox(-1.0F, -4.0F, -4.0F, 11.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(216, 112).addBox(10.0F, -3.0F, -3.0F, 44.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
        .texOffs(250, 334).addBox(26.0F, -8.0F, -4.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(338, 176).addBox(53.0F, -4.0F, -7.0F, 6.0F, 7.0F, 6.0F, new CubeDeformation(0.0F))
        .texOffs(114, 60).addBox(51.0F, -2.0F, 2.0F, 3.0F, 2.5F, 48.0F, new CubeDeformation(0.0F))
        .texOffs(106, 162).addBox(38.0F, -2.0F, 2.0F, 3.0F, 2.5F, 44.0F, new CubeDeformation(0.0F))
        .texOffs(94, 209).addBox(24.0F, -2.0F, 2.0F, 3.0F, 2.5F, 37.0F, new CubeDeformation(0.0F))
        .texOffs(216, 130).addBox(11.0F, -2.0F, 2.0F, 3.0F, 2.5F, 28.0F, new CubeDeformation(0.0F))
        .texOffs(0, 60).addBox(40.0F, -1.0F, 2.0F, 12.0F, 0.5F, 45.0F, new CubeDeformation(0.0F))
        .texOffs(132, 0).addBox(26.0F, -1.0F, 2.0F, 13.0F, 0.5F, 40.0F, new CubeDeformation(0.0F))
        .texOffs(200, 198).addBox(1.0F, -1.0F, 2.0F, 24.0F, 0.5F, 30.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(10.0F, -8.0F, 8.0F, 0.0F, 0.1745F, -0.5585F));

        PartDefinition ala_izq = cuerpo.addOrReplaceChild("ala_izq", CubeListBuilder.create().texOffs(328, 264).addBox(-10.0F, -4.0F, -4.0F, 11.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(216, 121).addBox(-54.0F, -3.0F, -3.0F, 44.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
        .texOffs(276, 345).addBox(-30.0F, -8.0F, -4.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(300, 340).addBox(-59.0F, -4.0F, -7.0F, 6.0F, 7.0F, 6.0F, new CubeDeformation(0.0F))
        .texOffs(114, 111).addBox(-54.0F, -2.0F, 2.0F, 3.0F, 2.5F, 48.0F, new CubeDeformation(0.0F))
        .texOffs(0, 193).addBox(-41.0F, -2.0F, 2.0F, 3.0F, 2.5F, 44.0F, new CubeDeformation(0.0F))
        .texOffs(216, 72).addBox(-27.0F, -2.0F, 2.0F, 3.0F, 2.5F, 37.0F, new CubeDeformation(0.0F))
        .texOffs(174, 229).addBox(-14.0F, -2.0F, 2.0F, 3.0F, 2.5F, 28.0F, new CubeDeformation(0.0F))
        .texOffs(0, 106).addBox(-52.0F, -1.0F, 2.0F, 12.0F, 0.5F, 45.0F, new CubeDeformation(0.0F))
        .texOffs(0, 152).addBox(-39.0F, -1.0F, 2.0F, 13.0F, 0.5F, 40.0F, new CubeDeformation(0.0F))
        .texOffs(216, 41).addBox(-25.0F, -1.0F, 2.0F, 24.0F, 0.5F, 30.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-10.0F, -8.0F, 8.0F, 0.0F, -0.1745F, 0.5585F));

        PartDefinition cuello_1_a = cuerpo.addOrReplaceChild("cuello_1_a", CubeListBuilder.create().texOffs(0, 240).addBox(-3.3F, -3.3F, -13.5F, 6.6F, 6.6F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(158, 323).addBox(-0.6F, -5.8F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(13.0F, -5.0F, -15.0F, -1.2217F, 1.3963F, 0.0F));

        PartDefinition cuello_1_b = cuello_1_a.addOrReplaceChild("cuello_1_b", CubeListBuilder.create().texOffs(238, 21).addBox(-3.0F, -3.0F, -13.5F, 6.0F, 6.0F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(326, 363).addBox(-0.6F, -5.5F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.7854F, 0.0F, 0.0F));

        PartDefinition cuello_1_c = cuello_1_b.addOrReplaceChild("cuello_1_c", CubeListBuilder.create().texOffs(290, 274).addBox(-2.7F, -2.7F, -13.5F, 5.4F, 5.4F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(240, 362).addBox(-0.6F, -5.2F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.7854F, 0.0F, 0.0F));

        PartDefinition cuello_1_d = cuello_1_c.addOrReplaceChild("cuello_1_d", CubeListBuilder.create().texOffs(120, 309).addBox(-2.4F, -2.4F, -13.5F, 4.8F, 4.8F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(334, 363).addBox(-0.6F, -4.9F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.7854F, 0.0F, 0.0F));

        PartDefinition cabeza_1 = cuello_1_d.addOrReplaceChild("cabeza_1", CubeListBuilder.create().texOffs(132, 41).addBox(-4.5F, -4.0F, -11.0F, 9.0F, 7.5F, 11.0F, new CubeDeformation(0.0F))
        .texOffs(332, 242).addBox(-5.0F, -4.5F, -11.0F, 10.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(332, 228).addBox(-3.2F, -1.5F, -20.0F, 6.4F, 4.5F, 9.0F, new CubeDeformation(0.0F))
        .texOffs(278, 150).addBox(-2.8F, 3.0F, -19.5F, 5.6F, 1.0F, 6.5F, new CubeDeformation(0.0F))
        .texOffs(362, 60).addBox(-0.7F, -7.0F, -8.0F, 1.4F, 3.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(106, 336).addBox(-0.7F, -8.0F, -4.0F, 1.4F, 4.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(94, 193).addBox(4.5F, -8.0F, -5.0F, 1.5F, 6.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(300, 331).addBox(4.5F, -8.5F, -2.0F, 1.5F, 2.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(146, 348).addBox(5.5F, -2.0F, -4.0F, 0.5F, 4.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(84, 240).addBox(-6.0F, -8.0F, -5.0F, 1.5F, 6.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(162, 348).addBox(-6.0F, -8.5F, -2.0F, 1.5F, 2.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(206, 348).addBox(-6.0F, -2.0F, -4.0F, 0.5F, 4.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, -0.6981F, 0.0F, 0.0F));

        PartDefinition mandibula_1 = cabeza_1.addOrReplaceChild("mandibula_1", CubeListBuilder.create().texOffs(318, 248).addBox(-3.0F, 0.0F, -13.0F, 6.0F, 3.0F, 13.0F, new CubeDeformation(0.0F))
        .texOffs(174, 223).addBox(-2.6F, -1.0F, -12.5F, 5.2F, 1.0F, 4.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 3.5F, -6.0F));

        PartDefinition cuello_2_a = cuerpo.addOrReplaceChild("cuello_2_a", CubeListBuilder.create().texOffs(42, 240).addBox(-3.3F, -3.3F, -13.5F, 6.6F, 6.6F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(166, 323).addBox(-0.6F, -5.8F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(9.2857F, -5.0F, -15.0F, -1.1519F, 1.0123F, 0.0F));

        PartDefinition cuello_2_b = cuello_2_a.addOrReplaceChild("cuello_2_b", CubeListBuilder.create().texOffs(84, 270).addBox(-3.0F, -3.0F, -13.5F, 6.0F, 6.0F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(364, 66).addBox(-0.6F, -5.5F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.733F, 0.0F, 0.0F));

        PartDefinition cuello_2_c = cuello_2_b.addOrReplaceChild("cuello_2_c", CubeListBuilder.create().texOffs(290, 293).addBox(-2.7F, -2.7F, -13.5F, 5.4F, 5.4F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(248, 362).addBox(-0.6F, -5.2F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.8029F, 0.0F, 0.0F));

        PartDefinition cuello_2_d = cuello_2_c.addOrReplaceChild("cuello_2_d", CubeListBuilder.create().texOffs(76, 310).addBox(-2.4F, -2.4F, -13.5F, 4.8F, 4.8F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(364, 72).addBox(-0.6F, -4.9F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.733F, 0.0F, 0.0F));

        PartDefinition cabeza_2 = cuello_2_d.addOrReplaceChild("cabeza_2", CubeListBuilder.create().texOffs(172, 41).addBox(-4.5F, -4.0F, -11.0F, 9.0F, 7.5F, 11.0F, new CubeDeformation(0.0F))
        .texOffs(334, 99).addBox(-5.0F, -4.5F, -11.0F, 10.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(190, 333).addBox(-3.2F, -1.5F, -20.0F, 6.4F, 4.5F, 9.0F, new CubeDeformation(0.0F))
        .texOffs(68, 344).addBox(-2.8F, 3.0F, -19.5F, 5.6F, 1.0F, 6.5F, new CubeDeformation(0.0F))
        .texOffs(362, 99).addBox(-0.7F, -7.0F, -8.0F, 1.4F, 3.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(292, 345).addBox(-0.7F, -8.0F, -4.0F, 1.4F, 4.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(280, 296).addBox(4.5F, -8.0F, -5.0F, 1.5F, 6.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(222, 348).addBox(4.5F, -8.5F, -2.0F, 1.5F, 2.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(30, 349).addBox(5.5F, -2.0F, -4.0F, 0.5F, 4.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(194, 301).addBox(-6.0F, -8.0F, -5.0F, 1.5F, 6.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(46, 349).addBox(-6.0F, -8.5F, -2.0F, 1.5F, 2.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(0, 350).addBox(-6.0F, -2.0F, -4.0F, 0.5F, 4.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, -0.6981F, 0.0F, 0.0F));

        PartDefinition mandibula_2 = cabeza_2.addOrReplaceChild("mandibula_2", CubeListBuilder.create().texOffs(318, 312).addBox(-3.0F, 0.0F, -13.0F, 6.0F, 3.0F, 13.0F, new CubeDeformation(0.0F))
        .texOffs(294, 248).addBox(-2.6F, -1.0F, -12.5F, 5.2F, 1.0F, 4.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 3.5F, -6.0F));

        PartDefinition cuello_3_a = cuerpo.addOrReplaceChild("cuello_3_a", CubeListBuilder.create().texOffs(236, 255).addBox(-3.3F, -3.3F, -13.5F, 6.6F, 6.6F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(364, 78).addBox(-0.6F, -5.8F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.5714F, -7.0F, -15.0F, -1.0821F, 0.6109F, 0.0F));

        PartDefinition cuello_3_b = cuello_3_a.addOrReplaceChild("cuello_3_b", CubeListBuilder.create().texOffs(124, 270).addBox(-3.0F, -3.0F, -13.5F, 6.0F, 6.0F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(364, 84).addBox(-0.6F, -5.5F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.6981F, 0.0F, 0.0F));

        PartDefinition cuello_3_c = cuello_3_b.addOrReplaceChild("cuello_3_c", CubeListBuilder.create().texOffs(294, 229).addBox(-2.7F, -2.7F, -13.5F, 5.4F, 5.4F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(292, 362).addBox(-0.6F, -5.2F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.7854F, 0.0F, 0.0F));

        PartDefinition cuello_3_d = cuello_3_c.addOrReplaceChild("cuello_3_d", CubeListBuilder.create().texOffs(280, 312).addBox(-2.4F, -2.4F, -13.5F, 4.8F, 4.8F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(364, 90).addBox(-0.6F, -4.9F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.7854F, 0.0F, 0.0F));

        PartDefinition cabeza_3 = cuello_3_d.addOrReplaceChild("cabeza_3", CubeListBuilder.create().texOffs(210, 276).addBox(-4.5F, -4.0F, -11.0F, 9.0F, 7.5F, 11.0F, new CubeDeformation(0.0F))
        .texOffs(324, 340).addBox(-5.0F, -4.5F, -11.0F, 10.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(270, 331).addBox(-3.2F, -1.5F, -20.0F, 6.4F, 4.5F, 9.0F, new CubeDeformation(0.0F))
        .texOffs(180, 347).addBox(-2.8F, 3.0F, -19.5F, 5.6F, 1.0F, 6.5F, new CubeDeformation(0.0F))
        .texOffs(30, 343).addBox(-0.7F, -7.0F, -8.0F, 1.4F, 3.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(106, 152).addBox(-0.7F, -8.0F, -4.0F, 1.4F, 4.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(270, 315).addBox(4.5F, -8.0F, -5.0F, 1.5F, 6.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(350, 346).addBox(4.5F, -8.5F, -2.0F, 1.5F, 2.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(64, 352).addBox(5.5F, -2.0F, -4.0F, 0.5F, 4.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(318, 264).addBox(-6.0F, -8.0F, -5.0F, 1.5F, 6.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(80, 352).addBox(-6.0F, -8.5F, -2.0F, 1.5F, 2.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(98, 352).addBox(-6.0F, -2.0F, -4.0F, 0.5F, 4.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, -0.6981F, 0.0F, 0.0F));

        PartDefinition mandibula_3 = cabeza_3.addOrReplaceChild("mandibula_3", CubeListBuilder.create().texOffs(38, 319).addBox(-3.0F, 0.0F, -13.0F, 6.0F, 3.0F, 13.0F, new CubeDeformation(0.0F))
        .texOffs(346, 221).addBox(-2.6F, -1.0F, -12.5F, 5.2F, 1.0F, 4.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 3.5F, -6.0F));

        PartDefinition cuello_4_a = cuerpo.addOrReplaceChild("cuello_4_a", CubeListBuilder.create().texOffs(168, 260).addBox(-3.3F, -3.3F, -13.5F, 6.6F, 6.6F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(98, 363).addBox(-0.6F, -5.8F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.8571F, -7.0F, -15.0F, -1.1519F, 0.2094F, 0.0F));

        PartDefinition cuello_4_b = cuello_4_a.addOrReplaceChild("cuello_4_b", CubeListBuilder.create().texOffs(250, 276).addBox(-3.0F, -3.0F, -13.5F, 6.0F, 6.0F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(106, 363).addBox(-0.6F, -5.5F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.7854F, 0.0F, 0.0F));

        PartDefinition cuello_4_c = cuello_4_b.addOrReplaceChild("cuello_4_c", CubeListBuilder.create().texOffs(204, 295).addBox(-2.7F, -2.7F, -13.5F, 5.4F, 5.4F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(362, 227).addBox(-0.6F, -5.2F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.8378F, 0.0F, 0.0F));

        PartDefinition cuello_4_d = cuello_4_c.addOrReplaceChild("cuello_4_d", CubeListBuilder.create().texOffs(314, 110).addBox(-2.4F, -2.4F, -13.5F, 4.8F, 4.8F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(114, 363).addBox(-0.6F, -4.9F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.7854F, 0.0F, 0.0F));

        PartDefinition cabeza_4 = cuello_4_d.addOrReplaceChild("cabeza_4", CubeListBuilder.create().texOffs(278, 21).addBox(-4.5F, -4.0F, -11.0F, 9.0F, 7.5F, 11.0F, new CubeDeformation(0.0F))
        .texOffs(152, 342).addBox(-5.0F, -4.5F, -11.0F, 10.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(334, 71).addBox(-3.2F, -1.5F, -20.0F, 6.4F, 4.5F, 9.0F, new CubeDeformation(0.0F))
        .texOffs(346, 213).addBox(-2.8F, 3.0F, -19.5F, 5.6F, 1.0F, 6.5F, new CubeDeformation(0.0F))
        .texOffs(90, 361).addBox(-0.7F, -7.0F, -8.0F, 1.4F, 3.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(106, 329).addBox(-0.7F, -8.0F, -4.0F, 1.4F, 4.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(16, 350).addBox(4.5F, -8.0F, -5.0F, 1.5F, 6.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(352, 105).addBox(4.5F, -8.5F, -2.0F, 1.5F, 2.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(114, 352).addBox(5.5F, -2.0F, -4.0F, 0.5F, 4.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(166, 357).addBox(-6.0F, -8.0F, -5.0F, 1.5F, 6.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(352, 114).addBox(-6.0F, -8.5F, -2.0F, 1.5F, 2.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(130, 352).addBox(-6.0F, -2.0F, -4.0F, 0.5F, 4.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, -0.6981F, 0.0F, 0.0F));

        PartDefinition mandibula_4 = cabeza_4.addOrReplaceChild("mandibula_4", CubeListBuilder.create().texOffs(0, 320).addBox(-3.0F, 0.0F, -13.0F, 6.0F, 3.0F, 13.0F, new CubeDeformation(0.0F))
        .texOffs(352, 340).addBox(-2.6F, -1.0F, -12.5F, 5.2F, 1.0F, 4.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 3.5F, -6.0F));

        PartDefinition cuello_5_a = cuerpo.addOrReplaceChild("cuello_5_a", CubeListBuilder.create().texOffs(0, 261).addBox(-3.3F, -3.3F, -13.5F, 6.6F, 6.6F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(122, 363).addBox(-0.6F, -5.8F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.8571F, -7.0F, -15.0F, -1.1519F, -0.2094F, 0.0F));

        PartDefinition cuello_5_b = cuello_5_a.addOrReplaceChild("cuello_5_b", CubeListBuilder.create().texOffs(278, 130).addBox(-3.0F, -3.0F, -13.5F, 6.0F, 6.0F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(130, 363).addBox(-0.6F, -5.5F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.7854F, 0.0F, 0.0F));

        PartDefinition cuello_5_c = cuello_5_b.addOrReplaceChild("cuello_5_c", CubeListBuilder.create().texOffs(296, 72).addBox(-2.7F, -2.7F, -13.5F, 5.4F, 5.4F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(362, 233).addBox(-0.6F, -5.2F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.8378F, 0.0F, 0.0F));

        PartDefinition cuello_5_d = cuello_5_c.addOrReplaceChild("cuello_5_d", CubeListBuilder.create().texOffs(194, 314).addBox(-2.4F, -2.4F, -13.5F, 4.8F, 4.8F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(138, 363).addBox(-0.6F, -4.9F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.7854F, 0.0F, 0.0F));

        PartDefinition cabeza_5 = cuello_5_d.addOrReplaceChild("cabeza_5", CubeListBuilder.create().texOffs(278, 255).addBox(-4.5F, -4.0F, -11.0F, 9.0F, 7.5F, 11.0F, new CubeDeformation(0.0F))
        .texOffs(342, 189).addBox(-5.0F, -4.5F, -11.0F, 10.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(334, 85).addBox(-3.2F, -1.5F, -20.0F, 6.4F, 4.5F, 9.0F, new CubeDeformation(0.0F))
        .texOffs(324, 346).addBox(-2.8F, 3.0F, -19.5F, 5.6F, 1.0F, 6.5F, new CubeDeformation(0.0F))
        .texOffs(362, 48).addBox(-0.7F, -7.0F, -8.0F, 1.4F, 3.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(68, 335).addBox(-0.7F, -8.0F, -4.0F, 1.4F, 4.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(222, 357).addBox(4.5F, -8.0F, -5.0F, 1.5F, 6.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(240, 353).addBox(4.5F, -8.5F, -2.0F, 1.5F, 2.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(258, 353).addBox(5.5F, -2.0F, -4.0F, 0.5F, 4.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(46, 358).addBox(-6.0F, -8.0F, -5.0F, 1.5F, 6.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(292, 353).addBox(-6.0F, -8.5F, -2.0F, 1.5F, 2.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(310, 354).addBox(-6.0F, -2.0F, -4.0F, 0.5F, 4.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, -0.6981F, 0.0F, 0.0F));

        PartDefinition mandibula_5 = cabeza_5.addOrReplaceChild("mandibula_5", CubeListBuilder.create().texOffs(322, 0).addBox(-3.0F, 0.0F, -13.0F, 6.0F, 3.0F, 13.0F, new CubeDeformation(0.0F))
        .texOffs(356, 257).addBox(-2.6F, -1.0F, -12.5F, 5.2F, 1.0F, 4.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 3.5F, -6.0F));

        PartDefinition cuello_6_a = cuerpo.addOrReplaceChild("cuello_6_a", CubeListBuilder.create().texOffs(42, 261).addBox(-3.3F, -3.3F, -13.5F, 6.6F, 6.6F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(364, 143).addBox(-0.6F, -5.8F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.5714F, -7.0F, -15.0F, -1.0821F, -0.6109F, 0.0F));

        PartDefinition cuello_6_b = cuello_6_a.addOrReplaceChild("cuello_6_b", CubeListBuilder.create().texOffs(164, 281).addBox(-3.0F, -3.0F, -13.5F, 6.0F, 6.0F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(364, 149).addBox(-0.6F, -5.5F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.6981F, 0.0F, 0.0F));

        PartDefinition cuello_6_c = cuello_6_b.addOrReplaceChild("cuello_6_c", CubeListBuilder.create().texOffs(296, 91).addBox(-2.7F, -2.7F, -13.5F, 5.4F, 5.4F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(300, 362).addBox(-0.6F, -5.2F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.7854F, 0.0F, 0.0F));

        PartDefinition cuello_6_d = cuello_6_c.addOrReplaceChild("cuello_6_d", CubeListBuilder.create().texOffs(232, 315).addBox(-2.4F, -2.4F, -13.5F, 4.8F, 4.8F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(364, 155).addBox(-0.6F, -4.9F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.7854F, 0.0F, 0.0F));

        PartDefinition cabeza_6 = cuello_6_d.addOrReplaceChild("cabeza_6", CubeListBuilder.create().texOffs(0, 282).addBox(-4.5F, -4.0F, -11.0F, 9.0F, 7.5F, 11.0F, new CubeDeformation(0.0F))
        .texOffs(342, 195).addBox(-5.0F, -4.5F, -11.0F, 10.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(220, 334).addBox(-3.2F, -1.5F, -20.0F, 6.4F, 4.5F, 9.0F, new CubeDeformation(0.0F))
        .texOffs(94, 344).addBox(-2.8F, 3.0F, -19.5F, 5.6F, 1.0F, 6.5F, new CubeDeformation(0.0F))
        .texOffs(362, 54).addBox(-0.7F, -7.0F, -8.0F, 1.4F, 3.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(30, 336).addBox(-0.7F, -8.0F, -4.0F, 1.4F, 4.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(16, 359).addBox(4.5F, -8.0F, -5.0F, 1.5F, 6.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(326, 354).addBox(4.5F, -8.5F, -2.0F, 1.5F, 2.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(180, 355).addBox(5.5F, -2.0F, -4.0F, 0.5F, 4.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(360, 0).addBox(-6.0F, -8.0F, -5.0F, 1.5F, 6.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(274, 355).addBox(-6.0F, -8.5F, -2.0F, 1.5F, 2.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(344, 355).addBox(-6.0F, -2.0F, -4.0F, 0.5F, 4.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, -0.6981F, 0.0F, 0.0F));

        PartDefinition mandibula_6 = cabeza_6.addOrReplaceChild("mandibula_6", CubeListBuilder.create().texOffs(324, 39).addBox(-3.0F, 0.0F, -13.0F, 6.0F, 3.0F, 13.0F, new CubeDeformation(0.0F))
        .texOffs(356, 333).addBox(-2.6F, -1.0F, -12.5F, 5.2F, 1.0F, 4.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 3.5F, -6.0F));

        PartDefinition cuello_7_a = cuerpo.addOrReplaceChild("cuello_7_a", CubeListBuilder.create().texOffs(84, 249).addBox(-3.3F, -3.3F, -13.5F, 6.6F, 6.6F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(174, 323).addBox(-0.6F, -5.8F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-9.2857F, -5.0F, -15.0F, -1.1519F, -1.0123F, 0.0F));

        PartDefinition cuello_7_b = cuello_7_a.addOrReplaceChild("cuello_7_b", CubeListBuilder.create().texOffs(282, 0).addBox(-3.0F, -3.0F, -13.5F, 6.0F, 6.0F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(364, 161).addBox(-0.6F, -5.5F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.733F, 0.0F, 0.0F));

        PartDefinition cuello_7_c = cuello_7_b.addOrReplaceChild("cuello_7_c", CubeListBuilder.create().texOffs(242, 296).addBox(-2.7F, -2.7F, -13.5F, 5.4F, 5.4F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(64, 363).addBox(-0.6F, -5.2F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.8029F, 0.0F, 0.0F));

        PartDefinition cuello_7_d = cuello_7_c.addOrReplaceChild("cuello_7_d", CubeListBuilder.create().texOffs(318, 20).addBox(-2.4F, -2.4F, -13.5F, 4.8F, 4.8F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(364, 167).addBox(-0.6F, -4.9F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.733F, 0.0F, 0.0F));

        PartDefinition cabeza_7 = cuello_7_d.addOrReplaceChild("cabeza_7", CubeListBuilder.create().texOffs(40, 282).addBox(-4.5F, -4.0F, -11.0F, 9.0F, 7.5F, 11.0F, new CubeDeformation(0.0F))
        .texOffs(342, 201).addBox(-5.0F, -4.5F, -11.0F, 10.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(38, 335).addBox(-3.2F, -1.5F, -20.0F, 6.4F, 4.5F, 9.0F, new CubeDeformation(0.0F))
        .texOffs(120, 344).addBox(-2.8F, 3.0F, -19.5F, 5.6F, 1.0F, 6.5F, new CubeDeformation(0.0F))
        .texOffs(362, 176).addBox(-0.7F, -7.0F, -8.0F, 1.4F, 3.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(232, 357).addBox(-0.7F, -8.0F, -4.0F, 1.4F, 4.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(26, 360).addBox(4.5F, -8.0F, -5.0F, 1.5F, 6.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(356, 16).addBox(4.5F, -8.5F, -2.0F, 1.5F, 2.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(356, 25).addBox(5.5F, -2.0F, -4.0F, 0.5F, 4.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(36, 360).addBox(-6.0F, -8.0F, -5.0F, 1.5F, 6.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(356, 123).addBox(-6.0F, -8.5F, -2.0F, 1.5F, 2.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(356, 132).addBox(-6.0F, -2.0F, -4.0F, 0.5F, 4.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, -0.6981F, 0.0F, 0.0F));

        PartDefinition mandibula_7 = cabeza_7.addOrReplaceChild("mandibula_7", CubeListBuilder.create().texOffs(324, 55).addBox(-3.0F, 0.0F, -13.0F, 6.0F, 3.0F, 13.0F, new CubeDeformation(0.0F))
        .texOffs(146, 359).addBox(-2.6F, -1.0F, -12.5F, 5.2F, 1.0F, 4.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 3.5F, -6.0F));

        PartDefinition cuello_8_a = cuerpo.addOrReplaceChild("cuello_8_a", CubeListBuilder.create().texOffs(126, 249).addBox(-3.3F, -3.3F, -13.5F, 6.6F, 6.6F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(182, 323).addBox(-0.6F, -5.8F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-13.0F, -5.0F, -15.0F, -1.2217F, -1.3963F, 0.0F));

        PartDefinition cuello_8_b = cuello_8_a.addOrReplaceChild("cuello_8_b", CubeListBuilder.create().texOffs(80, 290).addBox(-3.0F, -3.0F, -13.5F, 6.0F, 6.0F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(232, 364).addBox(-0.6F, -5.5F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.7854F, 0.0F, 0.0F));

        PartDefinition cuello_8_c = cuello_8_b.addOrReplaceChild("cuello_8_c", CubeListBuilder.create().texOffs(0, 301).addBox(-2.7F, -2.7F, -13.5F, 5.4F, 5.4F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(72, 363).addBox(-0.6F, -5.2F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.7854F, 0.0F, 0.0F));

        PartDefinition cuello_8_d = cuello_8_c.addOrReplaceChild("cuello_8_d", CubeListBuilder.create().texOffs(318, 129).addBox(-2.4F, -2.4F, -13.5F, 4.8F, 4.8F, 13.5F, new CubeDeformation(0.0F))
        .texOffs(256, 364).addBox(-0.6F, -4.9F, -9.5F, 1.2F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.7854F, 0.0F, 0.0F));

        PartDefinition cabeza_8 = cuello_8_d.addOrReplaceChild("cabeza_8", CubeListBuilder.create().texOffs(120, 290).addBox(-4.5F, -4.0F, -11.0F, 9.0F, 7.5F, 11.0F, new CubeDeformation(0.0F))
        .texOffs(342, 207).addBox(-5.0F, -4.5F, -11.0F, 10.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(0, 336).addBox(-3.2F, -1.5F, -20.0F, 6.4F, 4.5F, 9.0F, new CubeDeformation(0.0F))
        .texOffs(250, 345).addBox(-2.8F, 3.0F, -19.5F, 5.6F, 1.0F, 6.5F, new CubeDeformation(0.0F))
        .texOffs(362, 182).addBox(-0.7F, -7.0F, -8.0F, 1.4F, 3.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(56, 358).addBox(-0.7F, -8.0F, -4.0F, 1.4F, 4.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(360, 355).addBox(4.5F, -8.0F, -5.0F, 1.5F, 6.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(356, 248).addBox(4.5F, -8.5F, -2.0F, 1.5F, 2.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(356, 302).addBox(5.5F, -2.0F, -4.0F, 0.5F, 4.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(0, 361).addBox(-6.0F, -8.0F, -5.0F, 1.5F, 6.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(356, 313).addBox(-6.0F, -8.5F, -2.0F, 1.5F, 2.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(356, 322).addBox(-6.0F, -2.0F, -4.0F, 0.5F, 4.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, -0.6981F, 0.0F, 0.0F));

        PartDefinition mandibula_8 = cabeza_8.addOrReplaceChild("mandibula_8", CubeListBuilder.create().texOffs(114, 328).addBox(-3.0F, 0.0F, -13.0F, 6.0F, 3.0F, 13.0F, new CubeDeformation(0.0F))
        .texOffs(196, 359).addBox(-2.6F, -1.0F, -12.5F, 5.2F, 1.0F, 4.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 3.5F, -6.0F));

        return LayerDefinition.create(meshdefinition, 512, 512);
    }

    @Override
    public void setupAnim(HidraRenderState state) {
        super.setupAnim(state);
        for (int i = 0; i < 8; i++) {
            boolean cortada = (state.bitsCabezas & (1 << i)) != 0 || (state.bitsCabezas & (1 << (i + 8))) != 0;
            cabezas[i].visible = !cortada;
        }
        if (!state.volando) {
            this.caminar.applyWalk(state.walkAnimationPos, state.walkAnimationSpeed, 1.0F, 1.5F);
        }
        this.reposo.apply(state.reposo, state.ageInTicks);
        this.volar.apply(state.volar, state.ageInTicks);
        this.garra.apply(state.garra, state.ageInTicks);
        this.mordida.apply(state.mordida, state.ageInTicks);
        this.aliento.apply(state.aliento, state.ageInTicks);
        this.coletazo.apply(state.coletazo, state.ageInTicks);
        this.rugido.apply(state.rugido, state.ageInTicks);
        this.muerte.apply(state.muerte, state.ageInTicks);
        if (!state.muerta) {
            moverCuellos(state);
        }
    }

    /**
     * Movimiento propio de cada cuello (como serpientes, cada uno a su ritmo) y cabezas que se
     * levantan para mirar al frente y se giran hacia el objetivo de la hidra.
     */
    /**
     * Movimiento procedural encima de las animaciones: cada cuello se balancea a su ritmo, cada
     * cabeza mira al jugador por su cuenta y las mandíbulas se abren al respirar, sisear,
     * rugir, morder y echar el aliento.
     */
    private void moverCuellos(HidraRenderState state) {
        float t = state.ageInTicks;
        float rugido = fraccion(state.rugido, t, 1500);
        float mordida = fraccion(state.mordida, t, 600);
        float aliento = fraccion(state.aliento, t, 3000);
        for (int i = 0; i < 8; i++) {
            float f = i * 0.9F;
            float lado = i < 4 ? 1F : -1F;
            float yaw = state.miradaYaw[i] * Mth.DEG_TO_RAD;
            float pitch = state.miradaPitch[i] * Mth.DEG_TO_RAD;

            // Siseo: cada cabeza, a su ritmo, se echa atrás y abre la boca un momento.
            float fase = (t + i * 37F) % (180F + i * 11F);
            float siseo = fase < 26F ? Mth.sin(fase / 26F * Mth.PI) : 0F;

            // Balanceo de serpiente: más amplio y desfasado entre cuellos.
            cuellos[i][0].yRot += Mth.sin(t * 0.045F + f) * 0.18F + yaw * 0.10F;
            cuellos[i][0].xRot += Mth.sin(t * 0.06F + f * 1.3F) * 0.10F;
            cuellos[i][1].yRot += Mth.sin(t * 0.055F + f + 1.0F) * 0.20F * lado;
            cuellos[i][1].xRot += Mth.sin(t * 0.07F + f + 0.5F) * 0.12F;
            cuellos[i][2].xRot += Mth.sin(t * 0.08F + f + 2.0F) * 0.14F + pitch * 0.15F;
            cuellos[i][2].yRot += Mth.sin(t * 0.065F + f + 2.5F) * 0.16F + yaw * 0.25F;
            cuellos[i][3].xRot += Mth.sin(t * 0.09F + f + 3.0F) * 0.10F + pitch * 0.15F - siseo * 0.25F;

            // La cabeza se alza (unos 25°) y apunta al jugador.
            cabezas[i].xRot += -0.45F + pitch * 0.7F + Mth.sin(t * 0.1F + f) * 0.08F - siseo * 0.2F;
            cabezas[i].yRot += yaw * 0.65F + Mth.sin(t * 0.075F + f + 1.5F) * 0.12F;
            cabezas[i].zRot += Mth.sin(t * 0.05F + f) * 0.10F + siseo * 0.15F * lado;

            // Mandíbula: respiración, siseo, rugido, mordida y aliento (la mayor apertura manda).
            float boca = 0.05F + Mth.sin(t * 0.08F + f) * 0.04F;
            boca = Math.max(boca, siseo * 0.55F);
            boca = Math.max(boca, Mth.sin(rugido * Mth.PI) * 0.95F);
            boca = Math.max(boca, Mth.sin(mordida * Mth.PI) * 0.8F);
            if (aliento > 0F && aliento < 1F) {
                boca = Math.max(boca, 0.65F + Mth.sin(t * 1.3F + f) * 0.08F);
            }
            if (state.muerta) {
                boca = 0.6F;
            }
            mandibulas[i].xRot = boca;
        }
    }

    /** Progreso 0..1 de una animación de ataque que dura {@code duracionMs}, o 0 si no está en curso. */
    private static float fraccion(net.minecraft.world.entity.AnimationState anim, float ageInTicks, float duracionMs) {
        if (!anim.isStarted()) return 0F;
        float k = anim.getTimeInMillis(ageInTicks) / duracionMs;
        return k > 0F && k < 1F ? k : 0F;
    }
}
