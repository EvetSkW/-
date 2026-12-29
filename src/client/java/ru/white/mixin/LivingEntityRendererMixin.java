package ru.white.mixin;

import ru.white.module.impl.render.SeeInvisibles;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {

    @ModifyConstant(
            method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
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