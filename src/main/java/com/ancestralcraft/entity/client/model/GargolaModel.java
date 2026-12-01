package com.ancestralcraft.entity.client.model;

import com.ancestralcraft.entity.client.animation.GargolaAnimations;
import com.ancestralcraft.entity.client.state.GargolaRenderState;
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

/** Gárgola, generada desde blockbench/gargola.bbmodel. Dormida se queda en su pose de estatua. */
public class GargolaModel extends EntityModel<GargolaRenderState> {

    private final ModelPart cabeza;
    private final KeyframeAnimation volar;
    private final KeyframeAnimation ataque;

    public GargolaModel(ModelPart root) {
        super(root);
        this.cabeza = root.getChild("cuerpo").getChild("cabeza");
        this.volar = GargolaAnimations.VOLAR.bake(root);
        this.ataque = GargolaAnimations.ATAQUE.bake(root);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition cuerpo = partdefinition.addOrReplaceChild("cuerpo", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -6.0F, -4.0F, 7.0F, 8.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(42, 44).addBox(-2.5F, -6.0F, 3.0F, 5.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, -0.3142F, 0.0F, 0.0F));

        PartDefinition cabeza = cuerpo.addOrReplaceChild("cabeza", CubeListBuilder.create().texOffs(28, 0).addBox(-3.0F, -5.0F, -5.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
        .texOffs(30, 44).addBox(-2.0F, -2.0F, -7.0F, 4.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(42, 31).addBox(-1.5F, 1.0F, -6.5F, 3.0F, 1.0F, 3.5F, new CubeDeformation(0.0F))
        .texOffs(8, 47).addBox(2.5F, -8.0F, -1.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(46, 48).addBox(3.0F, -10.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(42, 48).addBox(-3.5F, -8.0F, -1.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(30, 49).addBox(-4.0F, -10.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -6.0F, -2.0F));

        PartDefinition cola = cuerpo.addOrReplaceChild("cola", CubeListBuilder.create().texOffs(28, 18).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(42, 27).addBox(-2.0F, -0.5F, 7.0F, 4.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 1.0F, 3.0F, 0.3491F, 0.0F, 0.0F));

        PartDefinition brazo_der = cuerpo.addOrReplaceChild("brazo_der", CubeListBuilder.create().texOffs(14, 44).addBox(0.0F, 0.0F, -1.5F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(46, 18).addBox(-0.25F, 9.0F, -2.5F, 2.5F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(3.5F, -5.0F, -2.0F));

        PartDefinition ala_der = cuerpo.addOrReplaceChild("ala_der", CubeListBuilder.create().texOffs(28, 12).addBox(0.0F, -0.5F, 0.0F, 14.0F, 1.5F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(0, 15).addBox(1.0F, 1.0F, 0.25F, 13.0F, 10.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(46, 36).addBox(13.0F, -1.0F, -0.25F, 2.0F, 3.0F, 1.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, -5.0F, 2.5F, 0.0F, -0.9599F, 0.0F));

        PartDefinition brazo_izq = cuerpo.addOrReplaceChild("brazo_izq", CubeListBuilder.create().texOffs(22, 44).addBox(-2.0F, 0.0F, -1.5F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(46, 22).addBox(-2.25F, 9.0F, -2.5F, 2.5F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(-3.5F, -5.0F, -2.0F));

        PartDefinition ala_izq = cuerpo.addOrReplaceChild("ala_izq", CubeListBuilder.create().texOffs(28, 15).addBox(-14.0F, -0.5F, 0.0F, 14.0F, 1.5F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(0, 26).addBox(-14.0F, 1.0F, 0.25F, 13.0F, 10.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(0, 47).addBox(-15.0F, -1.0F, -0.25F, 2.0F, 3.0F, 1.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, -5.0F, 2.5F, 0.0F, 0.9599F, 0.0F));

        PartDefinition pierna_der = partdefinition.addOrReplaceChild("pierna_der", CubeListBuilder.create().texOffs(28, 27).addBox(-1.0F, -1.0F, -2.0F, 3.0F, 6.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(14, 37).addBox(-1.25F, 5.0F, -4.0F, 3.5F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(2.5F, 16.0F, 1.0F));

        PartDefinition pierna_izq = partdefinition.addOrReplaceChild("pierna_izq", CubeListBuilder.create().texOffs(0, 37).addBox(-2.0F, -1.0F, -2.0F, 3.0F, 6.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(30, 37).addBox(-2.25F, 5.0F, -4.0F, 3.5F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.5F, 16.0F, 1.0F));

        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    @Override
    public void setupAnim(GargolaRenderState state) {
        super.setupAnim(state);
        if (state.dormida) {
            return;
        }
        this.cabeza.yRot = state.yRot * Mth.DEG_TO_RAD * 0.5F;
        this.volar.apply(state.volar, state.ageInTicks);
        this.ataque.apply(state.ataque, state.ageInTicks);
    }
}
