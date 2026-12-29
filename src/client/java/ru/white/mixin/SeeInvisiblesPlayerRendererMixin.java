package ru.white.mixin;

import ru.white.module.impl.render.SeeInvisibles;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public class SeeInvisiblesPlayerRendererMixin {

    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL")
    )
    private void seeInvisibles$updateRenderState(Avatar player, AvatarRenderState state, float tickDelta, CallbackInfo ci) {
        SeeInvisibles module = SeeInvisibles.get();
        if (module != null && module.isEnabled() && state.isInvisible) {
            state.isInvisibleToPlayer = false;
        }
    }
}