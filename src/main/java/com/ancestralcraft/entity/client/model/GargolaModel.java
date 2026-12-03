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

    /** Inclinación del cuerpo en la postura base (posada). */
    private static final float CUERPO_REPOSO = -0.3142F;

    private final ModelPart cabeza;
    private final ModelPart cuerpo;
    private final ModelPart cola;
    private final ModelPart alaDer;
    private final ModelPart alaIzq;
    private final ModelPart brazoDer;
    private final ModelPart brazoIzq;
    private final ModelPart piernaDer;
    private final ModelPart piernaIzq;
    private final KeyframeAnimation volar;
    private final KeyframeAnimation ataque;

    public GargolaModel(ModelPart root) {
        super(root);
        this.cuerpo = root.getChild("cuerpo");
        this.cabeza = cuerpo.getChild("cabeza");
        this.cola = cuerpo.getChild("cola");
        this.alaDer = cuerpo.getChild("ala_der");
        this.alaIzq = cuerpo.getChild("ala_izq");
        this.brazoDer = cuerpo.getChild("brazo_der");
        this.brazoIzq = cuerpo.getChild("brazo_izq");
        this.piernaDer = root.getChild("pierna_der");
        this.piernaIzq = root.getChild("pierna_izq");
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
        vuelo(state);
    }

    /**
     * Encima de la animación de vuelo: aleteo más ancho con recogida, la cola hace de timón, las
     * garras y las patas cuelgan bajo el cuerpo y la cabeza se ladea buscando presa.
     */
    private void vuelo(GargolaRenderState state) {
        float t = state.ageInTicks;
        float aleteo = Mth.sin(t * 0.45F);
        alaDer.zRot += aleteo * 0.35F;
        alaIzq.zRot -= aleteo * 0.35F;
        alaDer.yRot += Mth.cos(t * 0.45F) * 0.12F;
        alaIzq.yRot -= Mth.cos(t * 0.45F) * 0.12F;
        cuerpo.y += -aleteo * 0.6F;
        cuerpo.xRot += 0.15F + Mth.sin(t * 0.07F) * 0.05F;
        cola.yRot += Mth.sin(t * 0.12F) * 0.3F;
        cola.xRot += Mth.sin(t * 0.09F + 1F) * 0.15F;
        brazoDer.xRot += -0.3F + Mth.sin(t * 0.2F) * 0.1F;
        brazoIzq.xRot += -0.3F + Mth.sin(t * 0.2F + 1F) * 0.1F;
        piernaDer.xRot += 0.4F + Mth.sin(t * 0.15F) * 0.1F;
        piernaIzq.xRot += 0.4F + Mth.sin(t * 0.15F + 1.5F) * 0.1F;
        cabeza.zRot += Mth.sin(t * 0.05F) * 0.15F;
        seguirCadera(piernaDer, 2.5F);
        seguirCadera(piernaIzq, -2.5F);
    }

    /** Las patas cuelgan de la raíz: aquí se enganchan a la cadera para que no se separen al inclinarse el cuerpo. */
    private void seguirCadera(ModelPart pierna, float lado) {
        float giro = cuerpo.xRot - CUERPO_REPOSO;
        float c = Mth.cos(giro);
        float s = Mth.sin(giro);
        pierna.setPos(cuerpo.x + lado, cuerpo.y + 2F * c - s, cuerpo.z + 2F * s + c);
    }
}
