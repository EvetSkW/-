package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.MoluchClient;
import ru.white.module.impl.render.AspectRatioModule;

@Environment(EnvType.CLIENT)
@Mixin({Camera.class})
public class AspectRatioMixin {
   @Inject(
      method = {"getViewRotationProjectionMatrix"},
      at = {@At("RETURN")},
      require = 0
   )
   private void applyAspectRatio(Matrix4f matrix, CallbackInfoReturnable<Matrix4f> var2) {
      AspectRatioModule var3 = MoluchClient.get().moduleManager().get(AspectRatioModule.class);
      if (var3 != null && var3.isEnabled()) {
         Minecraft var4 = Minecraft.getInstance();
         int var5 = var4.getWindow().getWidth();
         int var6 = var4.getWindow().getHeight();
         if (var5 > 0 && var6 > 0) {
            float var7 = (float)var5 / (float)var6;
            Camera camera = (Camera)(Object)this;
            Matrix4f viewRotation = camera.getViewRotationMatrix(new Matrix4f());
            Matrix4f projection = new Matrix4f(var2.getReturnValue()).mul(new Matrix4f(viewRotation).invert());
            projection.scale(var7 / var3.ratio.getValue(), 1.0F, 1.0F);
            var2.getReturnValue().set(projection.mul(viewRotation));
         }
      }
   }
}

