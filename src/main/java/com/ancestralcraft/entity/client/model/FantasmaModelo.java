package com.ancestralcraft.entity.client.model;

import com.ancestralcraft.entity.client.state.FantasmaNegroRenderState;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;

/**
 * Esqueleto común de los 4 fantasmas: cuerpo > (cabeza > mandibula, cola1 > cola2 > cola3,
 * brazo_der > antebrazo_der, brazo_izq > antebrazo_izq), más las piezas propias de cada uno.
 * Se dibuja translúcido para que la cola se desvanezca.
 */
public abstract class FantasmaModelo extends EntityModel<FantasmaNegroRenderState> {

    private final ModelPart cuerpo;
    private final ModelPart cabeza;
    private final ModelPart mandibula;
    private final ModelPart[] cola = new ModelPart[3];
    private final ModelPart[] brazos = new ModelPart[2];
    private final ModelPart[] antebrazos = new ModelPart[2];
    /** Piezas propias de cada fantasma (pueden faltar): jirones, cadenas, halo. */
    private final java.util.List<ModelPart> jirones = new java.util.ArrayList<>();
    private final java.util.List<ModelPart> cadenas = new java.util.ArrayList<>();
    private final ModelPart halo;
    private final KeyframeAnimation idle;
    private final KeyframeAnimation mover;
    private final KeyframeAnimation ataque;

    protected FantasmaModelo(ModelPart root, AnimationDefinition idle, AnimationDefinition mover, AnimationDefinition ataque) {
        super(root, RenderTypes::entityTranslucent);
        this.cuerpo = root.getChild("cuerpo");
        this.cabeza = cuerpo.getChild("cabeza");
        this.mandibula = cabeza.getChild("mandibula");
        this.cola[0] = cuerpo.getChild("cola1");
        this.cola[1] = cola[0].getChild("cola2");
        this.cola[2] = cola[1].getChild("cola3");
        this.brazos[0] = cuerpo.getChild("brazo_der");
        this.brazos[1] = cuerpo.getChild("brazo_izq");
        this.antebrazos[0] = brazos[0].getChild("antebrazo_der");
        this.antebrazos[1] = brazos[1].getChild("antebrazo_izq");
        for (int i = 1; i <= 4; i++) {
            if (cuerpo.hasChild("jiron_" + i)) jirones.add(cuerpo.getChild("jiron_" + i));
        }
        if (antebrazos[0].hasChild("cadena_der")) cadenas.add(antebrazos[0].getChild("cadena_der"));
        if (antebrazos[1].hasChild("cadena_izq")) cadenas.add(antebrazos[1].getChild("cadena_izq"));
        this.halo = cabeza.hasChild("halo") ? cabeza.getChild("halo") : null;
        this.idle = idle.bake(root);
        this.mover = mover.bake(root);
        this.ataque = ataque.bake(root);
    }

    @Override
    public void setupAnim(FantasmaNegroRenderState state) {
        super.setupAnim(state);

        // La cabeza sigue la mirada antes de sumar las animaciones.
        this.cabeza.yRot = state.yRot * Mth.DEG_TO_RAD;
        this.cabeza.xRot = state.xRot * Mth.DEG_TO_RAD;

        this.mover.applyWalk(state.walkAnimationPos, state.walkAnimationSpeed, 2.0F, 2.5F);
        this.idle.apply(state.idle, state.ageInTicks);
        this.ataque.apply(state.ataque, state.ageInTicks);
        flotar(state);
    }

    /**
     * Movimiento de espectro encima de las animaciones: la cola ondula como humo y se estira hacia
     * atrás al avanzar, los brazos flotan, la boca gime y los jirones o cadenas se mecen.
     */
    private void flotar(FantasmaNegroRenderState state) {
        float t = state.ageInTicks;
        float avance = Math.min(1F, state.walkAnimationSpeed);
        cuerpo.xRot += avance * 0.3F + Mth.sin(t * 0.07F) * 0.04F;
        cuerpo.zRot += Mth.sin(t * 0.055F) * 0.06F;
        for (int i = 0; i < 3; i++) {
            cola[i].xRot += Mth.sin(t * 0.13F - i * 0.9F) * (0.1F + i * 0.07F) + avance * 0.1F;
            cola[i].yRot += Mth.sin(t * 0.08F - i * 0.7F) * (0.08F + i * 0.05F);
        }
        for (int i = 0; i < 2; i++) {
            float lado = i == 0 ? 1F : -1F;
            brazos[i].xRot += Mth.sin(t * 0.09F + i * 1.4F) * 0.12F - avance * 0.2F;
            brazos[i].zRot += (Mth.sin(t * 0.06F + i) * 0.08F + 0.05F) * lado;
            antebrazos[i].xRot += -0.12F + Mth.sin(t * 0.11F + i * 2.0F) * 0.1F;
        }
        // Gemido: la boca se abre y cierra despacio, a veces más.
        // La mandíbula baja en vez de girar hacia fuera, para que no se despegue de la cara.
        float boca = Math.max(0F, -mandibula.xRot) + Math.max(0F, Mth.sin(t * 0.045F)) * 0.22F;
        mandibula.xRot = -boca * 0.2F;
        mandibula.y += boca * 2.6F;
        cabeza.zRot += Mth.sin(t * 0.05F + 1F) * 0.07F;
        for (int i = 0; i < jirones.size(); i++) {
            jirones.get(i).zRot += Mth.sin(t * 0.15F + i * 1.3F) * 0.2F;
            jirones.get(i).xRot += Mth.sin(t * 0.11F + i) * 0.15F + avance * 0.3F;
        }
        for (int i = 0; i < cadenas.size(); i++) {
            cadenas.get(i).xRot += Mth.sin(t * 0.1F + i * 2F) * 0.25F;
            cadenas.get(i).zRot += Mth.sin(t * 0.07F + i) * 0.12F;
        }
        if (halo != null) {
            halo.yRot += t * 0.04F;
            halo.y += Mth.sin(t * 0.1F) * 0.4F;
        }
    }
}
