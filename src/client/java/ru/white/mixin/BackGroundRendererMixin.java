package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.manager.event_impl.FogColorEvent;
import ru.white.utils.math.ColorUtils;

@Environment(EnvType.CLIENT)
@Mixin({FogRenderer.class})
public class BackGroundRendererMixin {
   @Unique
   private static final ThreadLocal<FogColorEvent> FOG_EVENT = new ThreadLocal<>();

   @Inject(method = {"setupFog"}, at = {@At("HEAD")})
   private void onApplyFogHead(Camera camera, int distance, DeltaTracker tracker, float partialTick, ClientLevel level, CallbackInfoReturnable<FogData> cir) {
      FogColorEvent event = new FogColorEvent();
      event.hook();
      if (event.isCancelled()) {
         FOG_EVENT.set(event);
      } else {
         FOG_EVENT.remove();
      }
   }

   @Inject(method = {"setupFog"}, at = {@At("RETURN")}, cancellable = true)
   private void onApplyFogReturn(Camera camera, int distance, DeltaTracker tracker, float partialTick, ClientLevel level, CallbackInfoReturnable<FogData> cir) {
      FogColorEvent event = FOG_EVENT.get();
      if (event != null && event.isCancelled()) {
         FogData data = cir.getReturnValue();
         if (data != null) {
            int color = event.getColor();
            data.color.set(ColorUtils.redf(color), ColorUtils.greenf(color), ColorUtils.bluef(color), ColorUtils.alphaf(color));
            float fogDistance = event.getDistance();
            data.environmentalStart = 2.0F;
            data.environmentalEnd = fogDistance;
            data.renderDistanceEnd = fogDistance;
            data.skyEnd = fogDistance;
         }
      }
      FOG_EVENT.remove();
   }
}
