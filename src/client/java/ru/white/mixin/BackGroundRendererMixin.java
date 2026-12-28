package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import ru.white.manager.event_impl.FogColorEvent;
import ru.white.utils.math.ColorUtils;

@Environment(EnvType.CLIENT)
@Mixin({FogRenderer.class})
public class BackGroundRendererMixin {
   @Unique
   private static final ThreadLocal<FogColorEvent> FOG_EVENT = new ThreadLocal<>();

   @Inject(
      method = {"applyFog"},
      at = {@At("HEAD")}
   )
   private void onApplyFogHead(Camera var1, int var2, RenderTickCounter var3, float var4, ClientWorld var5, CallbackInfoReturnable<Vector4f> var6) {
      FogColorEvent var7 = new FogColorEvent();
      var7.hook();
      if (var7.isCancelled()) {
         FOG_EVENT.set(var7);
      } else {
         FOG_EVENT.remove();
      }
   }

   @ModifyArgs(
      method = {"applyFog"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/render/fog/FogRenderer;applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"
      )
   )
   private void modifyFogArgs(Args var1) {
      FogColorEvent var2 = FOG_EVENT.get();
      if (var2 != null && var2.isCancelled()) {
         int var3 = var2.getColor();
         Vector4f var4 = (Vector4f)var1.get(2);
         var4.set(ColorUtils.redf(var3), ColorUtils.greenf(var3), ColorUtils.bluef(var3), ColorUtils.alphaf(var3));
         float var5 = 2.0F;
         float var6 = var2.getDistance();
         var1.set(3, var5);
         var1.set(4, var6);
         var1.set(7, var6);
         var1.set(8, var6);
      }
   }

   @Inject(
      method = {"applyFog"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void onApplyFogReturn(Camera var1, int var2, RenderTickCounter var3, float var4, ClientWorld var5, CallbackInfoReturnable<Vector4f> var6) {
      FogColorEvent var7 = FOG_EVENT.get();
      if (var7 != null && var7.isCancelled()) {
         int var8 = var7.getColor();
         var6.setReturnValue(
            new Vector4f(ColorUtils.redf(var8), ColorUtils.greenf(var8), ColorUtils.bluef(var8), ColorUtils.alphaf(var8))
         );
      }

      FOG_EVENT.remove();
   }
}
