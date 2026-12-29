package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import net.minecraft.util.ARGB;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.module.impl.render.WorldTweaks;

@Environment(EnvType.CLIENT)
@Mixin({AtmosphericFogEnvironment.class})
public class AtmosphericFogModifierMixin {
   @Inject(
      method = {"getBaseColor"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void onGetFogColor(ClientLevel var1, Camera var2, int var3, float var4, CallbackInfoReturnable<Vector3fc> var5) {
      WorldTweaks var6 = WorldTweaks.get();
      if (var6 != null && var6.isEnabled() && var6.fogs.getValue()) {
         var5.setReturnValue(ARGB.vector3fFromRGB24(var6.getColor()));
      }
   }

   @Inject(
      method = {"setupFog"},
      at = {@At("RETURN")}
   )
   private void onApplyStartEnd(FogData var1, Camera var2, ClientLevel var3, float var4, DeltaTracker var5, CallbackInfo var6) {
      WorldTweaks var7 = WorldTweaks.get();
      if (var7 != null && var7.isEnabled() && var7.fogs.getValue()) {
         float var8 = var7.fog.getValue();
         var1.environmentalStart = Math.min(2.0F, var8 * 0.25F);
         var1.environmentalEnd = var8;
         var1.skyEnd = var8;
         var1.cloudEnd = var8;
      }
   }
}
