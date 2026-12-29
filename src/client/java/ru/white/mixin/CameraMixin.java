package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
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
   private Entity entity;
   @Shadow
   private boolean detached;
   @Shadow
   private Vec3 position;
   @Shadow
   @Final
   private MutableBlockPos blockPosition;

   @Inject(
      method = {"alignWithEntity"},
      at = {@At("HEAD")}
   )
   private void onUpdateHead(float partialTick, CallbackInfo ci) {
      this.night$inverseView = !Minecraft.getInstance().options.getCameraType().isFirstPerson()
         && Minecraft.getInstance().options.getCameraType().isMirrored();
      if (this.entity != null) {
         this.night$originalYaw = this.entity.getViewYRot(partialTick);
         this.night$originalPitch = this.entity.getViewXRot(partialTick);
         this.night$rotationEvent = new CameraRotation(this.night$originalYaw, this.night$originalPitch, partialTick);
         this.night$rotationEvent.hook();
      } else {
         this.night$rotationEvent = null;
      }
   }

   @Inject(
      method = {"getMaxZoom"},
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
      method = {"alignWithEntity"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/Camera;setRotation(FF)V"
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
      method = {"setPosition(Lnet/minecraft/world/phys/Vec3;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void posHook(Vec3 var1, CallbackInfo var2) {
      CameraPositionEvent var3 = new CameraPositionEvent(var1);
      var3.hook();
      this.position = var1 = var3.getPos();
      this.blockPosition.set(var1.x, var1.y, var1.z);
      var2.cancel();
   }
}
