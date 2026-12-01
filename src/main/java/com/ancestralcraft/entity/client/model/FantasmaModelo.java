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

    private final ModelPart cabeza;
    private final KeyframeAnimation idle;
    private final KeyframeAnimation mover;
    private final KeyframeAnimation ataque;

    protected FantasmaModelo(ModelPart root, AnimationDefinition idle, AnimationDefinition mover, AnimationDefinition ataque) {
        super(root, RenderTypes::entityTranslucent);
        this.cabeza = root.getChild("cuerpo").getChild("cabeza");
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
    }
}
