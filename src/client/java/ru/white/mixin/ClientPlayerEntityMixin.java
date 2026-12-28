package ru.white.mixin;

import ru.white.MoluchClient;

import com.mojang.authlib.GameProfile;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.MovementType;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.manager.event_impl.MoveEvent;
import ru.white.manager.event_impl.SlowEvent;
import ru.white.module.impl.player.LockSlotModule;
import ru.white.manager.rotation.PositionRotation;
import ru.white.utils.SprintToggle;
import ru.white.module.impl.player.NoPushModule;
import ru.white.MoluchClient;
import ru.white.utils.MinecraftAccessor;
import ru.white.manager.event_impl.TickEvent;

@Environment(EnvType.CLIENT)
@Mixin({ClientPlayerEntity.class})
public abstract class ClientPlayerEntityMixin extends AbstractClientPlayerEntity {
   @Shadow
   public float renderPitch;
   @Shadow
   public float renderYaw;
   @Shadow
   public float lastRenderPitch;
   @Shadow
   public float lastRenderYaw;

   @Inject(
      method = {"tick"},
      at = {@At("HEAD")}
   )
   private void onTickHead(CallbackInfo var1) {
      new TickEvent().hook();
   }

   @Shadow
   public abstract boolean isUsingItem();

   public ClientPlayerEntityMixin(ClientWorld var1, GameProfile var2) {
      super(var1, var2);
   }

   @Redirect(
      method = {"applyMovementSpeedFactors"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/util/math/Vec2f;multiply(F)Lnet/minecraft/util/math/Vec2f;",
         ordinal = 1
      )
   )
   private Vec2f cancelItemSlowdown(Vec2f var1, float var2) {
      SlowEvent var3 = new SlowEvent((byte)1);
      var3.hook();
      return var3.isCancelled() && this.isUsingItem() && !this.hasVehicle() ? var1.multiply(1.0F) : var1.multiply(var2);
   }

   @ModifyVariable(
      method = {"sendSprintingPacket"},
      at = @At(
         value = "STORE",
         ordinal = 0
      ),
      ordinal = 0
   )
   private boolean modifySprintingFlag(boolean var1) {
      SprintToggle var2 = new SprintToggle(var1);
      var2.hook();
      return var2.isSprintState();
   }

   @Inject(
      method = {"tickMovementInput"},
      at = {@At("TAIL")}
   )
   private void fixCameraRenderAngles(CallbackInfo var1) {
      MinecraftClient var2 = MinecraftClient.getInstance();
       if (var2.player != null && var2.player == (ClientPlayerEntity)(Object)this) {
         Camera var3 = var2.gameRenderer.getCamera();
         this.renderPitch = this.lastRenderPitch + (var3.getPitch() - this.lastRenderPitch) * 0.5F;
         this.renderYaw = this.lastRenderYaw + (var3.getYaw() - this.lastRenderYaw) * 0.5F;
      }
   }

   @Inject(
      method = {"sendMovementPackets"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void preMotion(CallbackInfo var1) {
      PositionRotation var2 = new PositionRotation(
         this.getX(), this.getY(), this.getZ(), (double)this.getYaw(1.0F), (double)this.getPitch(1.0F), this.isOnGround()
      );
      var2.hook();
      if (var2.isCancelled()) {
         var1.cancel();
      }
   }

   @Inject(
      method = {"pushOutOfBlocks"},
      at = {@At("HEAD")},
      cancellable = true
   )
   public void pushOutOfBlocks(double var1, double var3, CallbackInfo var5) {
      NoPushModule var6 = MoluchClient.get().moduleManager().get(NoPushModule.class);
      if (var6.block.getValue() && var6.isEnabled()) {
         var5.cancel();
      }
   }

   @Inject(
      method = {"dropSelectedItem"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onDropSelectedItem(boolean var1, CallbackInfoReturnable<Boolean> var2) {
      LockSlotModule var3 = MoluchClient.get().moduleManager().get(LockSlotModule.class);
      if (var3 != null && var3.isEnabled()) {
         int var4 = MinecraftAccessor.mc.player.getInventory().getSelectedSlot();
         if (var3.isSlotLocked(var4) || var3.isDropProtected(MinecraftAccessor.mc.player.getMainHandStack(), var4)) {
            var2.setReturnValue(false);
         }
      }
   }

   @Shadow
   protected abstract void autoJump(float var1, float var2);

   @Inject(
      method = {"move"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;move(Lnet/minecraft/entity/MovementType;Lnet/minecraft/util/math/Vec3d;)V"
      )},
      cancellable = true
   )
   public void onMoveHook(MovementType var1, Vec3d var2, CallbackInfo var3) {
      MoveEvent var4 = new MoveEvent(var2);
      var4.hook();
      double var5 = this.getX();
      double var7 = this.getZ();
      super.move(var1, var4.getMovement());
      this.autoJump((float)(this.getX() - var5), (float)(this.getZ() - var7));
      var3.cancel();
   }
}

