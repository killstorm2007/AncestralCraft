package com.ancestralcraft.entity.client.model;

import com.ancestralcraft.entity.client.animation.FantasmaRojoAnimations;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Fantasma rojo: geometría generada desde blockbench/fantasma_rojo.bbmodel. */
public class FantasmaRojoModel extends FantasmaModelo {

    public FantasmaRojoModel(ModelPart root) {
        super(root, FantasmaRojoAnimations.IDLE, FantasmaRojoAnimations.MOVER, FantasmaRojoAnimations.ATAQUE);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition cuerpo = partdefinition.addOrReplaceChild("cuerpo", CubeListBuilder.create().texOffs(0, 16).addBox(-4.0F, -6.0F, -2.5F, 8.0F, 9.0F, 5.0F, new CubeDeformation(0.0F))
        .texOffs(26, 16).addBox(-4.5F, -6.5F, -3.0F, 9.0F, 3.5F, 6.0F, new CubeDeformation(0.0F))
        .texOffs(10, 37).addBox(-0.5F, 0.5F, 2.5F, 1.0F, 1.5F, 1.5F, new CubeDeformation(0.0F))
        .texOffs(10, 41).addBox(-0.5F, -2.0F, 2.5F, 1.0F, 1.5F, 1.5F, new CubeDeformation(0.0F))
        .texOffs(44, 0).addBox(-0.5F, -4.5F, 2.5F, 1.0F, 1.5F, 1.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 8.0F, 0.0F));

        PartDefinition cabeza = cuerpo.addOrReplaceChild("cabeza", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.5F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -6.5F, 0.0F));

        PartDefinition mandibula = cabeza.addOrReplaceChild("mandibula", CubeListBuilder.create().texOffs(32, 10).addBox(-3.0F, 0.0F, -1.5F, 6.0F, 2.5F, 1.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -1.5F, -3.0F));

        PartDefinition cuerno_der = cabeza.addOrReplaceChild("cuerno_der", CubeListBuilder.create().texOffs(16, 30).addBox(-0.5F, -2.0F, -1.0F, 1.5F, 2.0F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(28, 43).addBox(0.0F, -4.0F, -0.75F, 1.5F, 2.0F, 1.5F, new CubeDeformation(0.0F))
        .texOffs(16, 44).addBox(1.0F, -6.5F, -0.5F, 1.0F, 2.5F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, -8.5F, 0.0F, 0.0F, 0.0F, 0.2618F));

        PartDefinition cuerno_izq = cabeza.addOrReplaceChild("cuerno_izq", CubeListBuilder.create().texOffs(38, 39).addBox(-1.0F, -2.0F, -1.0F, 1.5F, 2.0F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(36, 43).addBox(-1.5F, -4.0F, -0.75F, 1.5F, 2.0F, 1.5F, new CubeDeformation(0.0F))
        .texOffs(20, 44).addBox(-2.0F, -6.5F, -0.5F, 1.0F, 2.5F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, -8.5F, 0.0F, 0.0F, 0.0F, -0.2618F));

        PartDefinition cola1 = cuerpo.addOrReplaceChild("cola1", CubeListBuilder.create().texOffs(26, 26).addBox(-3.5F, 0.0F, -2.0F, 7.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
        .texOffs(44, 4).addBox(-0.5F, 1.5F, 2.0F, 1.0F, 1.5F, 1.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.1745F, 0.0F, 0.0F));

        PartDefinition cola2 = cola1.addOrReplaceChild("cola2", CubeListBuilder.create().texOffs(0, 30).addBox(-2.5F, 0.0F, -1.5F, 5.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.1745F, 0.0F, 0.0F));

        PartDefinition cola3 = cola2.addOrReplaceChild("cola3", CubeListBuilder.create().texOffs(38, 34).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(24, 44).addBox(-0.5F, 3.0F, -0.5F, 1.0F, 1.5F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.2094F, 0.0F, 0.0F));

        PartDefinition brazo_der = cuerpo.addOrReplaceChild("brazo_der", CubeListBuilder.create().texOffs(32, 0).addBox(-0.5F, -0.5F, -1.5F, 2.5F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, -5.5F, 0.0F, -1.0472F, 0.0F, 0.1396F));

        PartDefinition antebrazo_der = brazo_der.addOrReplaceChild("antebrazo_der", CubeListBuilder.create().texOffs(28, 34).addBox(-1.0F, 0.0F, -1.25F, 2.0F, 6.0F, 2.5F, new CubeDeformation(0.0F))
        .texOffs(0, 46).addBox(0.5F, 6.0F, -1.25F, 0.5F, 2.5F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(44, 43).addBox(-0.25F, 6.0F, -1.25F, 0.5F, 3.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(4, 46).addBox(-1.0F, 6.0F, -1.25F, 0.5F, 2.5F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(36, 47).addBox(-0.25F, 6.0F, 0.5F, 0.5F, 2.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(44, 47).addBox(0.5F, 8.5F, -1.25F, 0.5F, 2.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(28, 47).addBox(-0.25F, 9.0F, -1.25F, 0.5F, 2.5F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(48, 8).addBox(-1.0F, 8.5F, -1.25F, 0.5F, 2.0F, 0.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.75F, 6.5F, 0.0F, -0.3491F, 0.0F, 0.0F));

        PartDefinition brazo_izq = cuerpo.addOrReplaceChild("brazo_izq", CubeListBuilder.create().texOffs(16, 34).addBox(-2.0F, -0.5F, -1.5F, 2.5F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -5.5F, 0.0F, -1.0472F, 0.0F, -0.1396F));

        PartDefinition antebrazo_izq = brazo_izq.addOrReplaceChild("antebrazo_izq", CubeListBuilder.create().texOffs(0, 37).addBox(-1.0F, 0.0F, -1.25F, 2.0F, 6.0F, 2.5F, new CubeDeformation(0.0F))
        .texOffs(46, 39).addBox(-1.0F, 6.0F, -1.25F, 0.5F, 2.5F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(10, 45).addBox(-0.25F, 6.0F, -1.25F, 0.5F, 3.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(24, 47).addBox(0.5F, 6.0F, -1.25F, 0.5F, 2.5F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(40, 47).addBox(-0.25F, 6.0F, 0.5F, 0.5F, 2.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(48, 11).addBox(-1.0F, 8.5F, -1.25F, 0.5F, 2.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(32, 47).addBox(-0.25F, 9.0F, -1.25F, 0.5F, 2.5F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(14, 48).addBox(0.5F, 8.5F, -1.25F, 0.5F, 2.0F, 0.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.75F, 6.5F, 0.0F, -0.3491F, 0.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 64, 64);
    }
}
