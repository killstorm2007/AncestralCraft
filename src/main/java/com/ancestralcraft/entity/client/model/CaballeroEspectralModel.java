package com.ancestralcraft.entity.client.model;

import com.ancestralcraft.entity.client.animation.CaballeroEspectralAnimations;
import com.ancestralcraft.entity.client.state.CaballeroEspectralRenderState;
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

/** Caballero espectral, generado desde blockbench/caballero_espectral.bbmodel. */
public class CaballeroEspectralModel extends EntityModel<CaballeroEspectralRenderState> {

    private final ModelPart cabeza;
    private final ModelPart cuerpo;
    private final ModelPart capa;
    private final ModelPart brazoDer;
    private final ModelPart brazoIzq;
    private final ModelPart alabarda;
    private final KeyframeAnimation idle;
    private final KeyframeAnimation caminar;
    private final KeyframeAnimation ataque;

    public CaballeroEspectralModel(ModelPart root) {
        super(root);
        this.cuerpo = root.getChild("cuerpo");
        this.cabeza = cuerpo.getChild("cabeza");
        this.capa = cuerpo.getChild("capa");
        this.brazoDer = cuerpo.getChild("brazo_der");
        this.brazoIzq = cuerpo.getChild("brazo_izq");
        this.alabarda = brazoDer.getChild("alabarda");
        this.idle = CaballeroEspectralAnimations.IDLE.bake(root);
        this.caminar = CaballeroEspectralAnimations.CAMINAR.bake(root);
        this.ataque = CaballeroEspectralAnimations.ATAQUE.bake(root);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition cuerpo = partdefinition.addOrReplaceChild("cuerpo", CubeListBuilder.create().texOffs(36, 13).addBox(-5.0F, -1.0F, -3.0F, 10.0F, 5.0F, 6.0F, new CubeDeformation(0.0F))
        .texOffs(4, 51).addBox(-5.25F, -1.5F, -3.25F, 10.5F, 1.5F, 6.5F, new CubeDeformation(0.0F))
        .texOffs(4, 27).addBox(-4.5F, -13.0F, -2.75F, 9.0F, 12.0F, 5.5F, new CubeDeformation(0.0F))
        .texOffs(32, 0).addBox(-5.0F, -12.0F, -3.25F, 10.0F, 7.0F, 6.25F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 10.0F, 0.0F));

        PartDefinition cabeza = cuerpo.addOrReplaceChild("cabeza", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.5F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(4, 45).addBox(-4.25F, -6.0F, -4.5F, 8.5F, 4.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(54, 36).addBox(-0.5F, -11.5F, -4.0F, 1.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(0, 16).addBox(-4.5F, -1.0F, -4.5F, 9.0F, 2.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -13.0F, 0.0F));

        PartDefinition capa = cuerpo.addOrReplaceChild("capa", CubeListBuilder.create().texOffs(34, 27).addBox(-4.5F, 0.0F, -0.25F, 9.0F, 23.0F, 0.75F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -13.0F, 3.25F));

        PartDefinition brazo_der = cuerpo.addOrReplaceChild("brazo_der", CubeListBuilder.create().texOffs(40, 51).addBox(-1.0F, -2.5F, -3.5F, 5.0F, 4.5F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(4, 60).addBox(-1.0F, 0.5F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(64, 0).addBox(-1.25F, 9.5F, -2.25F, 4.5F, 4.0F, 4.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.5F, -11.5F, 0.0F, 0.0F, 0.0F, 0.0698F));

        PartDefinition alabarda = brazo_der.addOrReplaceChild("alabarda", CubeListBuilder.create().texOffs(0, 27).addBox(-0.5F, -26.0F, -0.5F, 1.0F, 42.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(68, 64).addBox(-0.75F, -25.0F, -4.5F, 1.5F, 6.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(30, 45).addBox(-0.5F, -30.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(24, 45).addBox(-0.5F, -23.0F, 0.5F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(1.0F, 11.5F, 0.0F));

        PartDefinition brazo_izq = cuerpo.addOrReplaceChild("brazo_izq", CubeListBuilder.create().texOffs(54, 24).addBox(-4.0F, -2.5F, -3.5F, 5.0F, 4.5F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(36, 63).addBox(-3.0F, 0.5F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(64, 47).addBox(-3.25F, 9.5F, -2.25F, 4.5F, 4.0F, 4.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.5F, -11.5F, 0.0F, 0.0F, 0.0F, -0.0698F));

        PartDefinition pierna_der = partdefinition.addOrReplaceChild("pierna_der", CubeListBuilder.create().texOffs(20, 60).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(68, 9).addBox(-2.25F, 11.0F, -2.75F, 4.5F, 3.0F, 4.75F, new CubeDeformation(0.0F)), PartPose.offset(2.5F, 10.0F, 0.0F));

        PartDefinition pierna_izq = partdefinition.addOrReplaceChild("pierna_izq", CubeListBuilder.create().texOffs(52, 63).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(68, 56).addBox(-2.25F, 11.0F, -2.75F, 4.5F, 3.0F, 4.75F, new CubeDeformation(0.0F)), PartPose.offset(-2.5F, 10.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 128, 128);
    }

    @Override
    public void setupAnim(CaballeroEspectralRenderState state) {
        super.setupAnim(state);
        this.cabeza.yRot = state.yRot * Mth.DEG_TO_RAD;
        this.cabeza.xRot = state.xRot * Mth.DEG_TO_RAD;
        this.caminar.applyWalk(state.walkAnimationPos, state.walkAnimationSpeed, 2.0F, 2.5F);
        this.idle.apply(state.idle, state.ageInTicks);
        this.ataque.apply(state.ataque, state.ageInTicks);
        vida(state);
    }

    /**
     * Encima de las animaciones: respira bajo la armadura, la capa ondea (más al andar), los brazos
     * acompañan el paso con peso, la alabarda se balancea y la cabeza vigila a los lados.
     */
    private void vida(CaballeroEspectralRenderState state) {
        float t = state.ageInTicks;
        float paso = Math.min(1F, state.walkAnimationSpeed);
        float respiro = Mth.sin(t * 0.06F);
        cuerpo.xRot += respiro * 0.025F + paso * 0.08F;
        cuerpo.y += respiro * 0.35F;
        cuerpo.zRot += Mth.cos(state.walkAnimationPos * 0.6F) * paso * 0.05F;
        capa.xRot += 0.08F + Mth.sin(t * 0.09F) * 0.06F + paso * 0.35F + Mth.sin(t * 0.4F) * paso * 0.08F;
        capa.zRot += Mth.sin(t * 0.07F) * 0.04F;
        brazoIzq.xRot += Mth.sin(t * 0.06F + 1F) * 0.05F;
        brazoIzq.zRot += -0.05F - respiro * 0.03F;
        brazoDer.zRot += 0.04F + respiro * 0.03F;
        alabarda.xRot += Mth.sin(t * 0.05F) * 0.04F;
        alabarda.zRot += Mth.sin(t * 0.07F + 2F) * 0.03F;
        // Sin nadie a quien mirar, la cabeza escudriña despacio a izquierda y derecha.
        if (Math.abs(state.yRot) < 2F) {
            cabeza.yRot += Mth.sin(t * 0.025F) * 0.35F;
        }
    }
}
