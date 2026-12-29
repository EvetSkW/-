package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.MoluchClient;
import ru.white.module.impl.render.AspectRatioModule;

@Environment(EnvType.CLIENT)
@Mixin({Camera.class})
public class AspectRatioMixin {
   @Inject(
      method = {"extractRenderState"},
      at = {@At("RETURN")}
   )
   private void applyAspectRatioToRenderState(CameraRenderState state, DeltaTracker tracker, CallbackInfo ci) {
      if (MoluchClient.get() != null && MoluchClient.get().moduleManager() != null) {
         AspectRatioModule module = MoluchClient.get().moduleManager().get(AspectRatioModule.class);
         if (module != null) {
            module.apply(state.projectionMatrix);
         }
      }
   }

   @Inject(
      method = {"getViewRotationProjectionMatrix"},
      at = {@At("RETURN")},
      require = 0
   )
   private void applyAspectRatio(Matrix4f matrix, CallbackInfoReturnable<Matrix4f> var2) {
      AspectRatioModule var3 = MoluchClient.get() == null || MoluchClient.get().moduleManager() == null
         ? null
         : MoluchClient.get().moduleManager().get(AspectRatioModule.class);
      if (var3 != null && var3.isEnabled()) {
         Camera camera = (Camera)(Object)this;
         Matrix4f viewRotation = camera.getViewRotationMatrix(new Matrix4f());
         Matrix4f projection = new Matrix4f(var2.getReturnValue()).mul(new Matrix4f(viewRotation).invert());
         var3.apply(projection);
         var2.getReturnValue().set(projection.mul(viewRotation));
      }
   }
}

