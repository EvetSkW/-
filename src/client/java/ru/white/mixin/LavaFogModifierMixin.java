package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.LavaFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.module.impl.render.NoRenderModule;

@Environment(EnvType.CLIENT)
@Mixin({LavaFogEnvironment.class})
public class LavaFogModifierMixin {
   @Inject(
      method = {"setupFog"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onApplyStartEnd(FogData var1, Camera var2, ClientLevel var3, float var4, DeltaTracker var5, CallbackInfo var6) {
      NoRenderModule var7 = NoRenderModule.getInstance();
      if (var7 != null && var7.isEnabled() && var7.ignoreLava.getValue()) {
         var1.environmentalStart = Float.MAX_VALUE;
         var1.environmentalEnd = Float.MAX_VALUE;
         var6.cancel();
      }
   }
}
