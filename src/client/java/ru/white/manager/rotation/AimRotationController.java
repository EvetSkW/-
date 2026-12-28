package ru.white.manager.rotation;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.utils.FreeLookController;
import ru.white.utils.HudScreenAccessor;
import ru.white.utils.aura.GcdHelper;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
public class AimRotationController extends HudScreenAccessor {
   public static AimRotationController.iiliilliliilliliilliliillilliililliililiililli currentTask = AimRotationController.iiliilliliilliliilliliillilliililliililiililli.IDLE;
   public static int currentPriority;
   public static int currentTimeout;
   public static int idleTicks;
   public static RotationState targetRotation;
   public static float currentYawSpeed;
   public static float currentPitchSpeed;
   public static float currentYawReturnSpeed;
   public static float currentPitchReturnSpeed;
   public static float shakeYaw;
   public static float shakePitch;
   public static float resetShakeAmplitudeYaw;
   public static float resetShakeAmplitudePitch;
   public static int shakeDuration;
   private static int resetShakeTicks;
   private static final Random RNG = new Random();

   public static boolean isRotating() {
      return !currentTask.equals(AimRotationController.iiliilliliilliliilliliillilliililliililiililli.IDLE);
   }

   @PriorityAnnotation
   public void onEvent(CooldownTickEvent var1) {
      if (currentTask.equals(AimRotationController.iiliilliliilliliilliliillilliililliililiililli.AIM) && idleTicks > currentTimeout) {
         currentTask = AimRotationController.iiliilliliilliliilliliillilliililliililiililli.RESET;
         resetShakeTicks = 0;
      }

      if (currentTask.equals(AimRotationController.iiliilliliilliliilliliillilliililliililiililli.RESET)) {
         resetShakeTicks++;
         this.doResetRotation();
      }

      idleTicks++;
   }

   private void doResetRotation() {
      RotationState var1 = new RotationState(FreeLookController.freeYaw, FreeLookController.freePitch);
      float var2 = 0.0F;
      float var3 = 0.0F;
      if (shakeDuration > 0 && resetShakeTicks <= shakeDuration) {
         float var4 = 1.0F - (float)resetShakeTicks / (float)shakeDuration;
         var2 = (RNG.nextFloat() * 2.0F - 1.0F) * resetShakeAmplitudeYaw * var4;
         var3 = (RNG.nextFloat() * 2.0F - 1.0F) * resetShakeAmplitudePitch * var4;
      }

      boolean var5 = updateRotation(var1, currentYawReturnSpeed, currentPitchReturnSpeed, var2, var3);
      if (var5 && (shakeDuration <= 0 || resetShakeTicks > shakeDuration)) {
         this.stopRotation();
      }
   }

   public static void update(AimRotationController.MoluchClient var0) {
      if (currentPriority <= var0.priority) {
         if (currentTask.equals(AimRotationController.iiliilliliilliliilliliillilliililliililiililli.IDLE) && !var0.clientRotation) {
            FreeLookController.active = true;
         }

         currentYawSpeed = var0.yawSpeed;
         currentPitchSpeed = var0.pitchSpeed;
         currentYawReturnSpeed = var0.yawReturnSpeed;
         currentPitchReturnSpeed = var0.pitchReturnSpeed;
         currentTimeout = var0.timeout;
         currentPriority = var0.priority;
         shakeYaw = var0.shakeYaw;
         shakePitch = var0.shakePitch;
         resetShakeAmplitudeYaw = var0.resetShakeAmplitudeYaw;
         resetShakeAmplitudePitch = var0.resetShakeAmplitudePitch;
         shakeDuration = var0.shakeDuration;
         currentTask = AimRotationController.iiliilliliilliliilliliillilliililliililiililli.AIM;
         targetRotation = var0.target;
         updateRotation(var0.target, var0.yawSpeed, var0.pitchSpeed, var0.shakeYaw, var0.shakePitch);
      }
   }

   public static void update(RotationState var0, float var1, float var2, int var3, int var4) {
      update(new AimRotationController.MoluchClient(var0).speed(var1, var2).timeout(var3).priority(var4));
   }

   public static void update(RotationState var0, float var1, float var2, float var3, float var4, int var5, int var6, boolean var7) {
      update(
         new AimRotationController.MoluchClient(var0)
            .speed(var1, var2, var3, var4)
            .timeout(var5)
            .priority(var6)
            .clientRotation(var7)
      );
   }

   public static void resetParentTimeout() {
      currentTimeout = 0;
      currentTask = AimRotationController.iiliilliliilliliilliliillilliililliililiililli.IDLE;
      currentPriority = 0;
      FreeLookController.setActive(false);
   }

   static boolean updateRotation(RotationState var0, float var1, float var2, float var3, float var4) {
      if (mc.player == null) {
         return false;
      } else {
         RotationState var5 = new RotationState(mc.player);
         float var6 = MathHelper.wrapDegrees(var0.yaw - var5.yaw);
         float var7 = var0.pitch - var5.pitch;
         float var8 = Math.min(Math.abs(var6), var1);
         float var9 = Math.min(Math.abs(var7), var2);
         float var10 = GcdHelper.getSensitivity(MathHelper.clamp(var6, -var8, var8)) + var3;
         float var11 = GcdHelper.getSensitivity(MathHelper.clamp(var7, -var9, var9)) + var4;
         mc.player.setYaw(mc.player.headYaw += var10);
         mc.player.setPitch(MathHelper.clamp(mc.player.getPitch() + var11, -90.0F, 90.0F));
         idleTicks = 0;
         return new RotationState(mc.player).getDelta(var0) < 1.0F;
      }
   }

   public void stopRotation() {
      currentTask = AimRotationController.iiliilliliilliliilliliillilliililliililiililli.IDLE;
      currentPriority = 0;
      FreeLookController.setActive(false);
   }

   @Environment(EnvType.CLIENT)
   public static enum iiliilliliilliliilliliillilliililliililiililli {
      AIM,
      RESET,
      IDLE;
   }

   @Environment(EnvType.CLIENT)
   public static class MoluchClient {
      public RotationState target;
      public float yawSpeed = 180.0F;
      public float pitchSpeed = 180.0F;
      public float yawReturnSpeed = 180.0F;
      public float pitchReturnSpeed = 180.0F;
      public float shakeYaw = 0.0F;
      public float shakePitch = 0.0F;
      public float resetShakeAmplitudeYaw = 0.0F;
      public float resetShakeAmplitudePitch = 0.0F;
      public int shakeDuration = 0;
      public int timeout = 1;
      public int priority = 0;
      public boolean clientRotation = false;

      public MoluchClient(RotationState var1) {
         this.target = var1;
      }

      public AimRotationController.MoluchClient speed(float var1, float var2) {
         this.yawSpeed = var1;
         this.pitchSpeed = var1;
         this.yawReturnSpeed = var2;
         this.pitchReturnSpeed = var2;
         return this;
      }

      public AimRotationController.MoluchClient speed(float var1, float var2, float var3, float var4) {
         this.yawSpeed = var1;
         this.pitchSpeed = var2;
         this.yawReturnSpeed = var3;
         this.pitchReturnSpeed = var4;
         return this;
      }

      public AimRotationController.MoluchClient shake(float var1, float var2) {
         this.shakeYaw = var1;
         this.shakePitch = var2;
         return this;
      }

      public AimRotationController.MoluchClient resetShake(float var1, float var2, int var3) {
         this.resetShakeAmplitudeYaw = var1;
         this.resetShakeAmplitudePitch = var2;
         this.shakeDuration = var3;
         return this;
      }

      public AimRotationController.MoluchClient timeout(int var1) {
         this.timeout = var1;
         return this;
      }

      public AimRotationController.MoluchClient priority(int var1) {
         this.priority = var1;
         return this;
      }

      public AimRotationController.MoluchClient clientRotation(boolean var1) {
         this.clientRotation = var1;
         return this;
      }
   }
}

