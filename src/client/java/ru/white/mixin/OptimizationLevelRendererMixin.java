package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.utils.EntityVisibilityCache;
import ru.white.module.impl.render.OptimizationModule;

@Environment(EnvType.CLIENT)
@Mixin({LevelExtractor.class})
public abstract class OptimizationLevelRendererMixin {
   @Inject(
      method = {"extractVisibleEntities"},
      at = {@At("HEAD")},
      require = 0
   )
   private void white$beginCullFrame(CallbackInfo var1) {
      EntityVisibilityCache.beginFrame();
   }

   @ModifyArg(
      method = {"extractVisibleEntities"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/Entity;setViewScale(D)V"
      ),
      index = 0,
      require = 0
   )
   private double white$scaleEntityDistance(double var1) {
      return OptimizationModule.scaleEntityViewScale(var1);
   }


}
