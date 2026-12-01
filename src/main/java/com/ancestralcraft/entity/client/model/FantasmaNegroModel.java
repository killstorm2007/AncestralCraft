package com.ancestralcraft.entity.client.model;

import com.ancestralcraft.entity.client.animation.FantasmaNegroAnimations;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Fantasma negro: geometría generada desde blockbench/fantasma_negro.bbmodel. */
public class FantasmaNegroModel extends FantasmaModelo {

    public FantasmaNegroModel(ModelPart root) {
        super(root, FantasmaNegroAnimations.IDLE, FantasmaNegroAnimations.MOVER, FantasmaNegroAnimations.ATAQUE);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition cuerpo = partdefinition.addOrReplaceChild("cuerpo", CubeListBuilder.create().texOffs(0, 25).addBox(-4.0F, -6.0F, -2.5F, 8.0F, 9.0F, 5.0F, new CubeDeformation(0.0F))
        .texOffs(26, 25).addBox(-4.5F, -6.5F, -3.0F, 9.0F, 3.5F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 8.0F, 0.0F));

        PartDefinition cabeza = cuerpo.addOrReplaceChild("cabeza", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.5F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(0, 39).addBox(-4.5F, -9.0F, 4.0F, 9.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(0, 16).addBox(-4.5F, -9.5F, -3.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(32, 0).addBox(4.0F, -9.0F, -2.0F, 1.0F, 7.5F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(26, 35).addBox(-5.0F, -9.0F, -2.0F, 1.0F, 7.5F, 7.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -6.5F, 0.0F));

        PartDefinition mandibula = cabeza.addOrReplaceChild("mandibula", CubeListBuilder.create().texOffs(48, 0).addBox(-3.0F, 0.0F, -1.5F, 6.0F, 2.5F, 1.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -1.5F, -3.0F));

        PartDefinition cola1 = cuerpo.addOrReplaceChild("cola1", CubeListBuilder.create().texOffs(34, 15).addBox(-3.5F, 0.0F, -2.0F, 7.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.1745F, 0.0F, 0.0F));

        PartDefinition cola2 = cola1.addOrReplaceChild("cola2", CubeListBuilder.create().texOffs(42, 35).addBox(-2.5F, 0.0F, -1.5F, 5.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.1745F, 0.0F, 0.0F));

        PartDefinition cola3 = cola2.addOrReplaceChild("cola3", CubeListBuilder.create().texOffs(30, 50).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(44, 52).addBox(-0.5F, 3.0F, -0.5F, 1.0F, 1.5F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.2094F, 0.0F, 0.0F));

        PartDefinition brazo_der = cuerpo.addOrReplaceChild("brazo_der", CubeListBuilder.create().texOffs(42, 42).addBox(-0.5F, -0.5F, -1.5F, 2.5F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, -5.5F, 0.0F, -1.0472F, 0.0F, 0.1396F));

        PartDefinition antebrazo_der = brazo_der.addOrReplaceChild("antebrazo_der", CubeListBuilder.create().texOffs(48, 5).addBox(-1.0F, 0.0F, -1.25F, 2.0F, 6.0F, 2.5F, new CubeDeformation(0.0F))
        .texOffs(54, 42).addBox(0.5F, 6.0F, -1.25F, 0.5F, 2.5F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(48, 52).addBox(-0.25F, 6.0F, -1.25F, 0.5F, 3.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(54, 46).addBox(-1.0F, 6.0F, -1.25F, 0.5F, 2.5F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(56, 26).addBox(-0.25F, 6.0F, 0.5F, 0.5F, 2.0F, 0.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.75F, 6.5F, 0.0F, -0.3491F, 0.0F, 0.0F));

        PartDefinition brazo_izq = cuerpo.addOrReplaceChild("brazo_izq", CubeListBuilder.create().texOffs(0, 48).addBox(-2.0F, -0.5F, -1.5F, 2.5F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -5.5F, 0.0F, -1.0472F, 0.0F, -0.1396F));

        PartDefinition antebrazo_izq = brazo_izq.addOrReplaceChild("antebrazo_izq", CubeListBuilder.create().texOffs(12, 48).addBox(-1.0F, 0.0F, -1.25F, 2.0F, 6.0F, 2.5F, new CubeDeformation(0.0F))
        .texOffs(30, 55).addBox(-1.0F, 6.0F, -1.25F, 0.5F, 2.5F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(52, 52).addBox(-0.25F, 6.0F, -1.25F, 0.5F, 3.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(34, 55).addBox(0.5F, 6.0F, -1.25F, 0.5F, 2.5F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(56, 29).addBox(-0.25F, 6.0F, 0.5F, 0.5F, 2.0F, 0.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.75F, 6.5F, 0.0F, -0.3491F, 0.0F, 0.0F));

        PartDefinition jiron_1 = cuerpo.addOrReplaceChild("jiron_1", CubeListBuilder.create().texOffs(22, 52).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 9.5F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(44, 55).addBox(-0.25F, 9.5F, -0.25F, 0.5F, 2.5F, 0.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, -5.5F, 2.75F, 0.5934F, 0.0F, 0.1745F));

        PartDefinition jiron_2 = cuerpo.addOrReplaceChild("jiron_2", CubeListBuilder.create().texOffs(22, 39).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.5F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(56, 14).addBox(-0.25F, 11.5F, -0.25F, 0.5F, 2.5F, 0.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.0F, -5.5F, 2.75F, 0.6283F, 0.0F, 0.0698F));

        PartDefinition jiron_3 = cuerpo.addOrReplaceChild("jiron_3", CubeListBuilder.create().texOffs(26, 50).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.5F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(56, 18).addBox(-0.25F, 10.5F, -0.25F, 0.5F, 2.5F, 0.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.0F, -5.5F, 2.75F, 0.6632F, 0.0F, -0.0698F));

        PartDefinition jiron_4 = cuerpo.addOrReplaceChild("jiron_4", CubeListBuilder.create().texOffs(40, 52).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 8.5F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(56, 22).addBox(-0.25F, 8.5F, -0.25F, 0.5F, 2.5F, 0.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, -5.5F, 2.75F, 0.6981F, 0.0F, -0.1745F));

        return LayerDefinition.create(meshdefinition, 64, 64);
    }
}
