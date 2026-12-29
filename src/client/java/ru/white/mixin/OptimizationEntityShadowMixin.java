package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.module.impl.render.OptimizationModule;

@Environment(EnvType.CLIENT)
@Mixin({EntityRenderer.class})
public abstract class OptimizationEntityShadowMixin {
   @Inject(
      method = {"extractShadow"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void white$skipShadow(CallbackInfo var1) {
      if (OptimizationModule.hideEntityShadows()) {
         var1.cancel();
      }
   }
}
