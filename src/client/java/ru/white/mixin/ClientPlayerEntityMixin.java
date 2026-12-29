package ru.white.mixin;

import ru.white.MoluchClient;

import com.mojang.authlib.GameProfile;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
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
@Mixin({LocalPlayer.class})
public abstract class ClientPlayerEntityMixin extends AbstractClientPlayer {
   @Shadow
   public float xBob;
   @Shadow
   public float yBob;
   @Shadow
   public float xBobO;
   @Shadow
   public float yBobO;

   @Inject(
      method = {"tick"},
      at = {@At("HEAD")}
   )
   private void onTickHead(CallbackInfo var1) {
      new TickEvent().hook();
   }

   @Shadow
   public abstract boolean isUsingItem();

   public ClientPlayerEntityMixin(ClientLevel var1, GameProfile var2) {
      super(var1, var2);
   }

   @Redirect(
      method = {"modifyInput"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/phys/Vec2;scale(F)Lnet/minecraft/world/phys/Vec2;",
         ordinal = 1
      )
   )
   private Vec2 cancelItemSlowdown(Vec2 var1, float var2) {
      SlowEvent var3 = new SlowEvent((byte)1);
      var3.hook();
      return var3.isCancelled() && this.isUsingItem() && !this.isPassenger() ? var1.scale(1.0F) : var1.scale(var2);
   }

   @ModifyVariable(
      method = {"sendIsSprintingIfNeeded"},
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
      method = {"applyInput"},
      at = {@At("TAIL")}
   )
   private void fixCameraRenderAngles(CallbackInfo var1) {
      Minecraft var2 = Minecraft.getInstance();
       if (var2.player != null && var2.player == (LocalPlayer)(Object)this) {
         Camera var3 = var2.gameRenderer.mainCamera();
         this.xBob = this.xBobO + (var3.xRot() - this.xBobO) * 0.5F;
         this.yBob = this.yBobO + (var3.yRot() - this.yBobO) * 0.5F;
      }
   }

   @Inject(
      method = {"sendPosition"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void preMotion(CallbackInfo var1) {
      PositionRotation var2 = new PositionRotation(
         this.getX(), this.getY(), this.getZ(), (double)this.getViewYRot(1.0F), (double)this.getViewXRot(1.0F), this.onGround()
      );
      var2.hook();
      if (var2.isCancelled()) {
         var1.cancel();
      }
   }

   @Inject(
      method = {"moveTowardsClosestSpace"},
      at = {@At("HEAD")},
      cancellable = true
   )
   public void pushOutOfBlocks(double var1, double var3, CallbackInfo var5) {
      NoPushModule var6 = MoluchClient.get().moduleManager().get(NoPushModule.class);
      if (var6.block.getValue() && var6.isEnabled()) {
         var5.cancel();
      }
   }

   @Shadow
   protected abstract void updateAutoJump(float var1, float var2);

   @Inject(
      method = {"move"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/player/AbstractClientPlayer;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"
      )},
      cancellable = true
   )
   public void onMoveHook(MoverType var1, Vec3 var2, CallbackInfo var3) {
      MoveEvent var4 = new MoveEvent(var2);
      var4.hook();
      double var5 = this.getX();
      double var7 = this.getZ();
      super.move(var1, var4.getMovement());
      this.updateAutoJump((float)(this.getX() - var5), (float)(this.getZ() - var7));
      var3.cancel();
   }
}

