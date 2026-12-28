package ru.white.manager.rotation;

import ru.white.manager.event_impl.AttackAuraListener;
import ru.white.module.impl.combat.AttackAura;
import ru.white.utils.TargetESP;
import ru.white.utils.aura.RaycastUtils;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleUnaryOperator;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class FunTimeRotation implements AttackAuraListener {

   private static final JitterPreset[] JITTER_PRESETS = new JitterPreset[]{
           new JitterPreset(t -> Math.cos(t / 90.0) * 12.0, t -> Math.sin(t / 90.0) * 16.0),
           new JitterPreset(t -> Math.sin(t / 70.0) * 12.0, t -> Math.cos(t / 80.0) * 11.0),
           new JitterPreset(t -> Math.sin(t / 65.0) * 14.0, t -> Math.sin(t / 90.0) * 10.0),
           new JitterPreset(t -> Math.cos(t / 70.0) * 12.0, t -> Math.sin(t / 111.0) * 13.0),
           new JitterPreset(t -> Math.sin(t / 66.0) * 12.0, t -> Math.cos(t / 66.0) * 12.0),
           new JitterPreset(t -> Math.sin(t / 125.0) * 13.5, t -> Math.cos(t / 135.0) * 13.5),
           new JitterPreset(t -> Math.sin(t / 90.0) * 12.0, t -> Math.cos(t / 70.0) * 7.0),
           new JitterPreset(t -> Math.sin(t / 240.0) * 14.0, t -> Math.cos(t / 240.0) * 14.0),
           new JitterPreset(t -> Math.cos(t / 133.0) * 11.0, t -> Math.sin(t / 142.0) * 11.0),
           new JitterPreset(t -> Math.sin(t / 35.0) * 8.0, t -> Math.cos(t / 110.0) * 18.0),
           new JitterPreset(t -> Math.cos(t / 130.0 + 0.8) * 20.0, t -> Math.sin(t / 95.0) * 8.0),
           new JitterPreset(t -> Math.sin(t / 65.0 + 2.1) * 16.0, t -> Math.cos(t / 45.0) * 14.0),
           new JitterPreset(t -> Math.cos(t / 42.0) * 9.0, t -> Math.sin(t / 38.0) * 17.0),
           new JitterPreset(t -> Math.sin(t / 160.0) * 22.0, t -> Math.cos(t / 140.0) * 5.0),
           new JitterPreset(t -> Math.cos(t / 48.0 + 1.2) * 13.0, t -> Math.sin(t / 68.0 + 0.4) * 15.0),
           new JitterPreset(t -> Math.sin(t / 28.0) * 10.0, t -> Math.cos(t / 85.0) * 20.0),
           new JitterPreset(t -> Math.cos(t / 100.0) * 7.0, t -> Math.sin(t / 55.0) * 22.0),
           new JitterPreset(t -> Math.sin(t / 52.0 + 2.7) * 17.0, t -> Math.cos(t / 92.0 + 1.3) * 11.0),
           new JitterPreset(t -> Math.cos(t / 74.0) * 14.0, t -> Math.sin(t / 33.0) * 13.0),
           new JitterPreset(t -> Math.sin(t / 115.0 + 0.5) * 19.0, t -> Math.cos(t / 58.0 + 2.4) * 16.0)
   };

   private static final SpeedPreset[] SPEED_PRESETS = new SpeedPreset[]{
           new SpeedPreset(40.0F, 12.0F),
           new SpeedPreset(55.0F, 15.0F),
           new SpeedPreset(30.0F, 10.0F),
           new SpeedPreset(48.0F, 18.0F),
           new SpeedPreset(60.0F, 14.0F),
           new SpeedPreset(35.0F, 16.0F),
           new SpeedPreset(50.0F, 13.0F),
           new SpeedPreset(44.0F, 17.0F),
           new SpeedPreset(58.0F, 11.0F),
           new SpeedPreset(32.0F, 19.0F),
           new SpeedPreset(46.0F, 12.0F),
           new SpeedPreset(53.0F, 15.0F),
           new SpeedPreset(37.0F, 18.0F),
           new SpeedPreset(42.0F, 13.0F),
           new SpeedPreset(57.0F, 16.0F),
           new SpeedPreset(34.0F, 11.0F),
           new SpeedPreset(49.0F, 20.0F),
           new SpeedPreset(62.0F, 14.0F),
           new SpeedPreset(39.0F, 17.0F),
           new SpeedPreset(52.0F, 12.0F)
   };

   private long jitterSwitchTime;
   private long nextJitterSwitch;
   private int currentJitterPreset;
   private int nextJitterPreset;
   private long speedSwitchTime;
   private long nextSpeedSwitch;
   private int currentSpeedPreset;
   private int nextSpeedPreset;
   private float lastYawJitter;
   private float lastPitchJitter;
   private float lastYawSpeed;
   private float lastPitchSpeed;
   private float lastYaw;
   private float lastPitch;
   private boolean hasBase;
   private LivingEntity trackedTarget;

   public FunTimeRotation() {
      this.reseedJitterSwitch();
      this.reseedSpeedSwitch();
   }

   @Override
   public void onRotation(AttackAura aura, LivingEntity target, float[] ranges, boolean shouldAttack) {
      if (mc.player == null) {
         return;
      }

      if (target == null) {
         this.trackedTarget = null;
         this.hasBase = false;
         return;
      }

      if (target != this.trackedTarget) {
         this.trackedTarget = target;
         this.hasBase = false;
         this.lastYawSpeed = SPEED_PRESETS[this.currentSpeedPreset].yawSpeed();
         this.lastPitchSpeed = SPEED_PRESETS[this.currentSpeedPreset].pitchSpeed();
      }

      Vec3d targetPoint = this.resolveTargetPoint(target);
      Vec3d eyePos = mc.player.getEyePos();
      Vec3d diff = targetPoint.subtract(eyePos);
      double distance = diff.length();

      if (distance < 1.0E-6) {
         return;
      }

      diff = diff.multiply(1.0 / distance);

      float targetYaw = (float)Math.toDegrees(Math.atan2(-diff.x, diff.z));
      float targetPitch = MathHelper.clamp(
              (float)(-Math.toDegrees(Math.atan2(diff.y, Math.hypot(diff.x, diff.z)))), -90.0F, 90.0F
      );

      if (!this.hasBase) {
         this.lastYaw = targetYaw;
         this.lastPitch = targetPitch;
         this.hasBase = true;
      }

      this.lastYaw = targetYaw;
      this.lastPitch = targetPitch;

      long now = System.currentTimeMillis();

      if (now >= this.nextJitterSwitch) {
         this.currentJitterPreset = this.nextJitterPreset;
         this.nextJitterPreset = randomPreset(JITTER_PRESETS.length, this.currentJitterPreset);
         this.jitterSwitchTime = ThreadLocalRandom.current().nextLong(1000L, 2001L);
         this.nextJitterSwitch = now + this.jitterSwitchTime;
      }

      JitterPreset currentJitter = JITTER_PRESETS[this.currentJitterPreset];
      JitterPreset nextJitter = JITTER_PRESETS[this.nextJitterPreset];

      float jitterProgress = 1.0F - (float)(this.nextJitterSwitch - now) / (float)this.jitterSwitchTime;
      jitterProgress = MathHelper.clamp(jitterProgress, 0.0F, 1.0F);
      jitterProgress = smoothStep(jitterProgress);
      jitterProgress = smoothStep(jitterProgress);

      float yawJitter = lerp(jitterProgress, currentJitter.yaw(now), nextJitter.yaw(now));
      float pitchJitter = lerp(jitterProgress, currentJitter.pitch(now), nextJitter.pitch(now));

      this.lastYawJitter = this.lastYawJitter + (yawJitter - this.lastYawJitter) * 0.6F;
      this.lastPitchJitter = this.lastPitchJitter + (pitchJitter - this.lastPitchJitter) * 0.6F;

      yawJitter = this.lastYawJitter;
      pitchJitter = this.lastPitchJitter;

      if (now >= this.nextSpeedSwitch) {
         this.currentSpeedPreset = this.nextSpeedPreset;
         this.nextSpeedPreset = randomPreset(SPEED_PRESETS.length, this.currentSpeedPreset);
         this.speedSwitchTime = ThreadLocalRandom.current().nextLong(2000L, 4001L);
         this.nextSpeedSwitch = now + this.speedSwitchTime;
      }

      SpeedPreset currentSpeed = SPEED_PRESETS[this.currentSpeedPreset];
      SpeedPreset nextSpeed = SPEED_PRESETS[this.nextSpeedPreset];

      float speedProgress = 1.0F - (float)(this.nextSpeedSwitch - now) / (float)this.speedSwitchTime;
      speedProgress = MathHelper.clamp(speedProgress, 0.0F, 1.0F);
      speedProgress = smoothStep(speedProgress);
      speedProgress = smoothStep(speedProgress);

      float yawSpeedTarget = lerp(speedProgress, currentSpeed.yawSpeed(), nextSpeed.yawSpeed());
      float pitchSpeedTarget = lerp(speedProgress, currentSpeed.pitchSpeed(), nextSpeed.pitchSpeed());

      this.lastYawSpeed = this.lastYawSpeed + (yawSpeedTarget - this.lastYawSpeed) * 0.5F;
      this.lastPitchSpeed = this.lastPitchSpeed + (pitchSpeedTarget - this.lastPitchSpeed) * 0.5F;

      float yawSpeed = Math.max(0.1F, this.lastYawSpeed + randomLerp(-2.5F, 2.5F));
      float pitchSpeed = Math.max(0.1F, this.lastPitchSpeed + randomLerp(-1.0F, 1.0F));

      float finalYaw = MathHelper.wrapDegrees(this.lastYaw + yawJitter);
      float finalPitch = MathHelper.clamp(this.lastPitch + pitchJitter, -90.0F, 90.0F);

      float yawSpeedLimit = randomLerp(10.124812F, 20.412842F);
      float pitchSpeedLimit = randomLerp(10.124812F, 20.412842F);

      TargetESP.update(
              new RotationState(finalYaw, finalPitch),
              yawSpeed,
              pitchSpeed,
              yawSpeedLimit,
              pitchSpeedLimit,
              2,
              2,
              false
      );
   }

   // MultipointUtils.getClosestPoint(var1) + фоллбэк на getBoundingBox().getCenter()
   private Vec3d resolveTargetPoint(LivingEntity entity) {
      Vec3d point = RaycastUtils.getBestVector3dOnEntityBox(entity.getBoundingBox(), false);
      return point != null ? point : entity.getBoundingBox().getCenter();
   }

   private void reseedJitterSwitch() {
      this.currentJitterPreset = 0;
      this.nextJitterPreset = 1;
      this.jitterSwitchTime = ThreadLocalRandom.current().nextLong(1000L, 2001L);
      this.nextJitterSwitch = System.currentTimeMillis() + this.jitterSwitchTime;
   }

   private void reseedSpeedSwitch() {
      this.currentSpeedPreset = 0;
      this.nextSpeedPreset = 1;
      this.speedSwitchTime = ThreadLocalRandom.current().nextLong(2000L, 4001L);
      this.nextSpeedSwitch = System.currentTimeMillis() + this.speedSwitchTime;
   }

   private static int randomPreset(int max, int exclude) {
      int result = ThreadLocalRandom.current().nextInt(max);
      while (result == exclude) {
         result = ThreadLocalRandom.current().nextInt(max);
      }
      return result;
   }

   private static float lerp(float progress, float start, float end) {
      return start + (end - start) * MathHelper.clamp(progress, 0.0F, 1.0F);
   }

   private static float smoothStep(float value) {
      float clamped = MathHelper.clamp(value, 0.0F, 1.0F);
      return clamped * clamped * (3.0F - 2.0F * clamped);
   }

   private static float randomLerp(float min, float max) {
      return min + (max - min) * ThreadLocalRandom.current().nextFloat();
   }

   private record JitterPreset(DoubleUnaryOperator yawFn, DoubleUnaryOperator pitchFn) {
      float yaw(long time) {
         return (float)this.yawFn.applyAsDouble(time);
      }

      float pitch(long time) {
         return (float)this.pitchFn.applyAsDouble(time);
      }
   }

   private record SpeedPreset(float yawSpeed, float pitchSpeed) {
   }
}