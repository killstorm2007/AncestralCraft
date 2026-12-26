package com.ancestralcraft.entity.client.model;

import com.ancestralcraft.entity.client.animation.Empunadura;
import com.ancestralcraft.entity.client.animation.Empunadura.Postura;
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
import org.joml.Matrix3f;
import org.joml.Vector3f;

import static com.ancestralcraft.entity.client.animation.Empunadura.postura;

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
    private final ModelPart brazoDer;
    private final ModelPart antebrazoDer;
    private final ModelPart brazoIzq;
    private final ModelPart antebrazoIzq;
    private final KeyframeAnimation idle;
    private final KeyframeAnimation caminar;
    private final KeyframeAnimation ataque;

    /** Siega: alza la guadaña junto al hombro, la descarga al frente y la recoge. Nunca cruza el cuerpo. */
    private static final Postura[] SIEGA = {
            postura(0.00, 0, 4.5, -7.5, 0.70, -0.70, -0.05, 0.67, 0.74, 0, 4, 3),
            postura(0.25, 3.5, -0.5, -7.5, 0.55, -0.82, 0.10, 0.3, 0.2, -1, 23.5, 3),
            postura(0.33, 3.5, -1.0, -7.5, 0.55, -0.80, 0.14, 0.3, 0.2, -1, 23.5, 3),
            postura(0.39, 2.5, 2.0, -6.2, 0.20, -0.50, -0.84, 0, 0.7, -0.7, 25, 2.2),
            postura(0.46, 1.5, 4.3, -5.3, -0.30, -0.22, -0.93, -0.9, 0.4, 0.1, 25, 2.2),
            postura(0.57, 1.5, 4.6, -5.3, -0.45, -0.20, -0.87, -0.9, 0.4, 0.1, 25, 2.2),
            postura(0.68, 1.5, 4.4, -5.8, 0.10, -0.45, -0.88, 0.2, 0.8, -0.4, 25, 2.2),
            postura(0.77, 1.0, 3.5, -7.0, 0.45, -0.75, -0.48, 0.5, 0.8, -0.2, 24, 3),
            postura(0.85, 0.5, 4.0, -7.5, 0.65, -0.74, -0.15, 0.6, 0.8, -0.1, 10, 3),
            postura(0.95, 0, 4.5, -7.5, 0.70, -0.70, -0.05, 0.67, 0.74, 0, 4, 3)
    };

    public ParcaModel(ModelPart root) {
        super(root);
        this.cabeza = root.getChild("cuerpo").getChild("cabeza");
        this.cuerpo = root.getChild("cuerpo");
        this.falda = cuerpo.getChild("falda");
        this.guadana = cuerpo.getChild("guadana");
        this.brazoDer = cuerpo.getChild("brazo_der");
        this.antebrazoDer = brazoDer.getChild("antebrazo_der");
        this.brazoIzq = cuerpo.getChild("brazo_izq");
        this.antebrazoIzq = brazoIzq.getChild("antebrazo_izq");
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
        empunar(state);
    }

    /** Coloca la guadaña y lleva las dos manos al mango. */
    private void empunar(ParcaRenderState state) {
        float t = state.ageInTicks;
        float segundo = state.ataque.isStarted() ? state.ataque.getTimeInMillis(t) / 1000F : 0F;
        Postura p = Empunadura.en(SIEGA, segundo);
        // En reposo la guadaña pesa y se mece un poco; al andar, al compás del paso.
        float vaiven = Mth.sin(t * 0.045F) * 0.04F + Mth.sin(state.walkAnimationPos * 0.5F) * Math.min(1F, state.walkAnimationSpeed) * 0.05F;
        Vector3f punta = new Vector3f(p.punta()).rotateZ(vaiven);
        Matrix3f giro = Empunadura.orientacion(punta, new Vector3f(p.hoja()).rotateZ(vaiven));
        Vector3f centro = new Vector3f(p.centro()).add(0, Mth.sin(t * 0.06F) * 0.3F, 0);
        Vector3f origen = new Vector3f(punta).mul(p.agarre()).add(centro);
        guadana.setPos(origen.x, origen.y, origen.z);
        Empunadura.girar(guadana, giro);
        Vector3f alta = new Vector3f(punta).mul(p.apoyo()).add(centro);
        Vector3f baja = new Vector3f(punta).mul(-p.apoyo()).add(centro);
        // El codo izquierdo sube al alzar la guadaña y el derecho al descargarla: así no se alinean con el mango.
        float siega = Math.clamp((-punta.z - 0.2F) * 2F, 0F, 1F);
        Empunadura.brazo(brazoDer, antebrazoDer, 6F, 5.5F, alta,
                new Vector3f(1F, 0.6F, 0.5F).lerp(new Vector3f(0.6F, -1F, 0.2F), siega));
        Empunadura.brazo(brazoIzq, antebrazoIzq, 6F, 5.5F, baja,
                new Vector3f(-1F, 0.6F, 0.5F).lerp(new Vector3f(-1F, -0.7F, 0.3F), Math.clamp((p.agarre() - 5F) / 8F, 0F, 1F) * (1F - siega)));
    }
}
