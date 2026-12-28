package ru.white.mixin;

import ru.white.module.impl.render.SeeInvisibles;

import net.minecraft.client.render.entity.LivingEntityRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {

    @ModifyConstant(
            method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
            constant = @Constant(intValue = 654311423)
    )
    private int modifyTranslucentColor(int constant) {
        SeeInvisibles module = SeeInvisibles.get();
        if (module != null && module.isEnabled()) {
            return module.modifyColorAlpha(constant);
        }

        return constant;
    }
}