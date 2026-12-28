package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.manager.rotation.CameraRotation;
import ru.white.module.impl.render.NoRenderModule;
import ru.white.manager.event_impl.CameraPositionEvent;

@Environment(EnvType.CLIENT)
@Mixin({Camera.class})
public abstract class CameraMixin {
   @Unique
   private CameraRotation night$rotationEvent;
   @Unique
   private float night$originalYaw;
   @Unique
   private float night$originalPitch;
   @Unique
   private boolean night$inverseView;
   @Shadow
   private Vec3d pos;
   @Shadow
   @Final
   private Mutable blockPos;

   @Inject(
      method = {"update"},
      at = {@At("HEAD")}
   )
   private void onUpdateHead(World var1, Entity var2, boolean var3, boolean var4, float var5, CallbackInfo var6) {
      this.night$inverseView = var3 && var4;
      if (var2 != null) {
         this.night$originalYaw = var2.getYaw(var5);
         this.night$originalPitch = var2.getPitch(var5);
         this.night$rotationEvent = new CameraRotation(this.night$originalYaw, this.night$originalPitch, var5);
         this.night$rotationEvent.hook();
      } else {
         this.night$rotationEvent = null;
      }
   }

   @Inject(
      method = {"clipToSpace"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onClipToSpace(float var1, CallbackInfoReturnable<Float> var2) {
      NoRenderModule var3 = NoRenderModule.getInstance();
      if (var3 != null && var3.isEnabled() && var3.noCameraClip.getValue()) {
         var2.setReturnValue(var1);
      }
   }

   @Shadow
   public abstract void setRotation(float var1, float var2);

   @Redirect(
      method = {"update"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/render/Camera;setRotation(FF)V"
      )
   )
   private void redirectSetRotation(Camera var1, float var2, float var3) {
      if (this.night$rotationEvent != null
         && (this.night$rotationEvent.getYaw() != this.night$originalYaw || this.night$rotationEvent.getPitch() != this.night$originalPitch)) {
         if (this.night$inverseView) {
            this.setRotation(this.night$rotationEvent.getYaw() + 180.0F, -this.night$rotationEvent.getPitch());
         } else {
            this.setRotation(this.night$rotationEvent.getYaw(), this.night$rotationEvent.getPitch());
         }
      } else {
         this.setRotation(var2, var3);
      }
   }

   @Inject(
      method = {"setPos(Lnet/minecraft/util/math/Vec3d;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void posHook(Vec3d var1, CallbackInfo var2) {
      CameraPositionEvent var3 = new CameraPositionEvent(var1);
      var3.hook();
      this.pos = var1 = var3.getPos();
      this.blockPos.set(var1.x, var1.y, var1.z);
      var2.cancel();
   }
}
