package com.ancestralcraft.entity.client.model;

import com.ancestralcraft.entity.client.animation.FantasmaBlancoAnimations;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Fantasma blanco: geometría generada desde blockbench/fantasma_blanco.bbmodel. */
public class FantasmaBlancoModel extends FantasmaModelo {

    public FantasmaBlancoModel(ModelPart root) {
        super(root, FantasmaBlancoAnimations.IDLE, FantasmaBlancoAnimations.MOVER, FantasmaBlancoAnimations.ATAQUE);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition cuerpo = partdefinition.addOrReplaceChild("cuerpo", CubeListBuilder.create().texOffs(0, 16).addBox(-4.0F, -6.0F, -2.5F, 8.0F, 9.0F, 5.0F, new CubeDeformation(0.0F))
        .texOffs(26, 16).addBox(-4.5F, -6.5F, -3.0F, 9.0F, 3.5F, 6.0F, new CubeDeformation(0.0F))
        .texOffs(4, 43).addBox(3.5F, -8.5F, -1.0F, 1.5F, 2.5F, 1.5F, new CubeDeformation(0.0F))
        .texOffs(16, 44).addBox(4.5F, -7.5F, 0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(44, 0).addBox(-5.0F, -8.5F, -1.0F, 1.5F, 2.5F, 1.5F, new CubeDeformation(0.0F))
        .texOffs(24, 44).addBox(-5.5F, -7.5F, 0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 8.0F, 0.0F));

        PartDefinition cabeza = cuerpo.addOrReplaceChild("cabeza", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.5F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -6.5F, 0.0F));

        PartDefinition mandibula = cabeza.addOrReplaceChild("mandibula", CubeListBuilder.create().texOffs(32, 10).addBox(-3.0F, 0.0F, -1.5F, 6.0F, 2.5F, 1.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -1.5F, -3.0F));

        PartDefinition corona_hielo = cabeza.addOrReplaceChild("corona_hielo", CubeListBuilder.create().texOffs(16, 30).addBox(2.5F, -3.0F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(12, 43).addBox(0.5F, -4.5F, -2.0F, 1.0F, 4.5F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(0, 43).addBox(-1.5F, -5.0F, -1.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(44, 5).addBox(-3.5F, -2.5F, -1.0F, 1.0F, 2.5F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(20, 30).addBox(-0.5F, -3.0F, 1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -8.5F, 0.0F));

        PartDefinition cola1 = cuerpo.addOrReplaceChild("cola1", CubeListBuilder.create().texOffs(26, 26).addBox(-3.5F, 0.0F, -2.0F, 7.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.1745F, 0.0F, 0.0F));

        PartDefinition cola2 = cola1.addOrReplaceChild("cola2", CubeListBuilder.create().texOffs(0, 30).addBox(-2.5F, 0.0F, -1.5F, 5.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.1745F, 0.0F, 0.0F));

        PartDefinition cola3 = cola2.addOrReplaceChild("cola3", CubeListBuilder.create().texOffs(42, 34).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(20, 47).addBox(-0.5F, 3.0F, -0.5F, 1.0F, 1.5F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.2094F, 0.0F, 0.0F));

        PartDefinition brazo_der = cuerpo.addOrReplaceChild("brazo_der", CubeListBuilder.create().texOffs(32, 0).addBox(-0.5F, -0.5F, -1.5F, 2.5F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, -5.5F, 0.0F, -1.0472F, 0.0F, 0.1396F));

        PartDefinition antebrazo_der = brazo_der.addOrReplaceChild("antebrazo_der", CubeListBuilder.create().texOffs(28, 40).addBox(-1.0F, 0.0F, -1.25F, 2.0F, 6.0F, 2.5F, new CubeDeformation(0.0F))
        .texOffs(48, 9).addBox(0.5F, 6.0F, -1.25F, 0.5F, 2.5F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(48, 5).addBox(-0.25F, 6.0F, -1.25F, 0.5F, 3.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(48, 26).addBox(-1.0F, 6.0F, -1.25F, 0.5F, 2.5F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(48, 13).addBox(-0.25F, 6.0F, 0.5F, 0.5F, 2.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(28, 34).addBox(-1.5F, 3.5F, -1.75F, 3.0F, 1.5F, 3.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.75F, 6.5F, 0.0F, -0.3491F, 0.0F, 0.0F));

        PartDefinition cadena_der = antebrazo_der.addOrReplaceChild("cadena_der", CubeListBuilder.create().texOffs(48, 46).addBox(-0.25F, 0.0F, -0.25F, 0.5F, 2.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(20, 44).addBox(-0.5F, 2.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(0, 49).addBox(-0.25F, 4.0F, -0.25F, 0.5F, 2.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(24, 47).addBox(-0.5F, 6.0F, -0.5F, 1.0F, 1.5F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 1.3963F, 0.0F, 0.0F));

        PartDefinition brazo_izq = cuerpo.addOrReplaceChild("brazo_izq", CubeListBuilder.create().texOffs(16, 34).addBox(-2.0F, -0.5F, -1.5F, 2.5F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -5.5F, 0.0F, -1.0472F, 0.0F, -0.1396F));

        PartDefinition antebrazo_izq = brazo_izq.addOrReplaceChild("antebrazo_izq", CubeListBuilder.create().texOffs(38, 40).addBox(-1.0F, 0.0F, -1.25F, 2.0F, 6.0F, 2.5F, new CubeDeformation(0.0F))
        .texOffs(48, 30).addBox(-1.0F, 6.0F, -1.25F, 0.5F, 2.5F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(8, 48).addBox(-0.25F, 6.0F, -1.25F, 0.5F, 3.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(48, 39).addBox(0.5F, 6.0F, -1.25F, 0.5F, 2.5F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(48, 43).addBox(-0.25F, 6.0F, 0.5F, 0.5F, 2.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(0, 37).addBox(-1.5F, 3.5F, -1.75F, 3.0F, 1.5F, 3.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.75F, 6.5F, 0.0F, -0.3491F, 0.0F, 0.0F));

        PartDefinition cadena_izq = antebrazo_izq.addOrReplaceChild("cadena_izq", CubeListBuilder.create().texOffs(12, 49).addBox(-0.25F, 0.0F, -0.25F, 0.5F, 2.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(16, 47).addBox(-0.5F, 2.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(28, 49).addBox(-0.25F, 4.0F, -0.25F, 0.5F, 2.0F, 0.5F, new CubeDeformation(0.0F))
        .texOffs(4, 48).addBox(-0.5F, 6.0F, -0.5F, 1.0F, 1.5F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 1.3963F, 0.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 64, 64);
    }
}
