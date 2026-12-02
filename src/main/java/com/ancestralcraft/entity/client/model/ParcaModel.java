package com.ancestralcraft.entity.client.model;

import com.ancestralcraft.entity.client.animation.ParcaAnimations;
import com.ancestralcraft.entity.client.state.ParcaRenderState;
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
 * Modelo de la Parca, generado desde blockbench/parca.bbmodel.
 * Huesos: cuerpo > (falda, cabeza > capucha, brazo_der > antebrazo_der,
 * brazo_izq > antebrazo_izq, guadana > hoja).
 */
public class ParcaModel extends EntityModel<ParcaRenderState> {

    private final ModelPart cabeza;
    private final ModelPart cuerpo;
    private final ModelPart falda;
    private final ModelPart guadana;
    private final ModelPart brazoIzq;
    private final KeyframeAnimation idle;
    private final KeyframeAnimation caminar;
    private final KeyframeAnimation ataque;

    public ParcaModel(ModelPart root) {
        super(root);
        this.cabeza = root.getChild("cuerpo").getChild("cabeza");
        this.cuerpo = root.getChild("cuerpo");
        this.falda = cuerpo.getChild("falda");
        this.guadana = cuerpo.getChild("guadana");
        this.brazoIzq = cuerpo.getChild("brazo_izq");
        this.idle = ParcaAnimations.IDLE.bake(root);
        this.caminar = ParcaAnimations.CAMINAR.bake(root);
        this.ataque = ParcaAnimations.ATAQUE.bake(root);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition cuerpo = partdefinition.addOrReplaceChild("cuerpo", CubeListBuilder.create().texOffs(32, 10).addBox(-3.0F, -1.0F, -2.0F, 6.0F, 12.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(36, 0).addBox(-4.0F, -2.0F, -2.5F, 8.0F, 4.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition falda = cuerpo.addOrReplaceChild("falda", CubeListBuilder.create().texOffs(32, 26).addBox(-3.5F, 0.0F, -2.5F, 7.0F, 7.0F, 5.0F, new CubeDeformation(0.0F))
        .texOffs(0, 10).addBox(-4.5F, 7.0F, -3.5F, 9.0F, 6.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(20, 64).addBox(4.5F, 10.0F, -2.0F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(62, 0).addBox(-5.5F, 9.0F, -1.0F, 1.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(56, 31).addBox(-3.0F, 11.0F, 3.5F, 6.0F, 2.0F, 1.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 11.0F, 0.0F));

        PartDefinition brazo_der = cuerpo.addOrReplaceChild("brazo_der", CubeListBuilder.create().texOffs(4, 56).addBox(-1.75F, -0.5F, -1.75F, 3.5F, 6.5F, 3.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, -0.5F, 0.0F, -0.2997F, 0.0F, -0.5821F));

        PartDefinition antebrazo_der = brazo_der.addOrReplaceChild("antebrazo_der", CubeListBuilder.create().texOffs(52, 9).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 4.5F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(56, 62).addBox(-1.0F, 4.5F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, -0.7597F, 0.0F, 2.3754F));

        PartDefinition brazo_izq = cuerpo.addOrReplaceChild("brazo_izq", CubeListBuilder.create().texOffs(56, 18).addBox(-1.75F, -0.5F, -1.75F, 3.5F, 6.5F, 3.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -0.5F, 0.0F, -0.4807F, 0.0F, 0.2187F));

        PartDefinition antebrazo_izq = brazo_izq.addOrReplaceChild("antebrazo_izq", CubeListBuilder.create().texOffs(22, 55).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 4.5F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(44, 63).addBox(-1.0F, 4.5F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, -0.5072F, 0.0F, -0.7046F));

        PartDefinition guadana = cuerpo.addOrReplaceChild("guadana", CubeListBuilder.create().texOffs(0, 23).addBox(-0.5F, -14.0F, -0.5F, 1.0F, 40.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(64, 57).addBox(-0.75F, 25.0F, -0.75F, 1.5F, 2.0F, 1.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, -6.0F, -0.3063F, 0.0F, 0.8301F));

        PartDefinition hoja = guadana.addOrReplaceChild("hoja", CubeListBuilder.create().texOffs(56, 57).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(56, 29).addBox(1.0F, -1.0F, -0.5F, 10.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(44, 60).addBox(1.0F, 0.0F, -0.25F, 5.0F, 1.5F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(44, 57).addBox(6.0F, 0.0F, -0.25F, 5.0F, 2.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(26, 64).addBox(11.0F, 1.0F, -0.25F, 3.0F, 3.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(64, 61).addBox(13.5F, 3.5F, -0.25F, 2.0F, 3.5F, 0.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -14.0F, 0.0F));

        PartDefinition cabeza = cuerpo.addOrReplaceChild("cabeza", CubeListBuilder.create().texOffs(4, 23).addBox(-3.5F, -9.0F, -3.5F, 7.0F, 9.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(22, 49).addBox(-1.5F, -0.5F, -4.0F, 3.0F, 1.5F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -2.0F, 0.0F));

        PartDefinition capucha = cabeza.addOrReplaceChild("capucha", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -10.0F, -4.5F, 9.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
        .texOffs(32, 38).addBox(3.5F, -9.0F, -3.5F, 1.0F, 9.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(4, 39).addBox(-4.5F, -9.0F, -3.5F, 1.0F, 9.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(50, 47).addBox(-3.5F, -9.0F, 3.5F, 7.0F, 9.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(50, 38).addBox(-4.0F, 0.0F, 3.5F, 8.0F, 8.0F, 1.25F, new CubeDeformation(0.0F))
        .texOffs(22, 39).addBox(3.0F, -9.0F, -4.5F, 1.5F, 9.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(38, 55).addBox(-4.5F, -9.0F, -4.5F, 1.5F, 9.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(56, 35).addBox(-3.0F, -9.0F, -4.5F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(52, 18).addBox(2.0F, -8.0F, -4.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(52, 20).addBox(-3.0F, -8.0F, -4.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(28, 39).addBox(2.0F, -4.0F, -4.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(28, 44).addBox(-3.0F, -4.0F, -4.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 128, 128);
    }

    @Override
    public void setupAnim(ParcaRenderState state) {
        super.setupAnim(state);

        // La cabeza sigue la mirada antes de sumar las animaciones.
        this.cabeza.yRot = state.yRot * Mth.DEG_TO_RAD;
        this.cabeza.xRot = state.xRot * Mth.DEG_TO_RAD;

        this.caminar.applyWalk(state.walkAnimationPos, state.walkAnimationSpeed, 2.0F, 2.5F);
        this.idle.apply(state.idle, state.ageInTicks);
        this.ataque.apply(state.ataque, state.ageInTicks);
        // Se desliza: la túnica ondea y arrastra al avanzar, la guadaña pesa y el cuerpo se inclina.
        float t = state.ageInTicks;
        float paso = Math.min(1F, state.walkAnimationSpeed);
        cuerpo.xRot += paso * 0.15F + Mth.sin(t * 0.05F) * 0.03F;
        cuerpo.y += Mth.sin(t * 0.07F) * 0.4F;
        falda.xRot += paso * 0.4F + Mth.sin(t * 0.11F) * 0.07F;
        falda.zRot += Mth.sin(t * 0.08F) * 0.05F;
        guadana.zRot += Mth.sin(t * 0.045F) * 0.05F;
        guadana.xRot += Mth.sin(t * 0.06F + 1F) * 0.04F;
        brazoIzq.zRot += -0.04F + Mth.sin(t * 0.06F) * 0.05F;
    }
}
