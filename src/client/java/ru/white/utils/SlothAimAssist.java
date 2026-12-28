package ru.white.utils;

import ru.white.manager.event_impl.AttackAuraListener;
import ru.white.manager.rotation.RotationState;
import ru.white.module.impl.combat.AttackAura;
import ru.white.utils.aura.RayTraceUtil;

import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class SlothAimAssist implements AttackAuraListener {
   private float legacyYawSpeed;
   private float legacyPitchSpeed;
   private float aimFatigue;
   private int legacyIdleTicks;
   private int reactionDelayTicks;
   private float lastYaw;
   private float lastPitch;
   private LivingEntity previousTarget;
   private long lastUpdate;
   private boolean initialized;

   @Override
   public void onRotation(AttackAura var1, LivingEntity var2, float[] var3, boolean var4) {
      if (mc.player != null && var2 != null) {
         long var5 = System.currentTimeMillis();
         if (!this.initialized || this.previousTarget != var2 || var5 - this.lastUpdate > 250L) {
            this.lastYaw = mc.player.getYaw();
            this.lastPitch = mc.player.getPitch();
            this.legacyYawSpeed = 0.0F;
            this.legacyPitchSpeed = 0.0F;
            this.legacyIdleTicks = 0;
            this.reactionDelayTicks = 0;
            this.aimFatigue = 0.0F;
            this.previousTarget = var2;
            this.initialized = true;
         }

         this.lastUpdate = var5;
         Vec3d var7 = mc.player.getEyePos();
         Vec3d var8 = var2.getBoundingBox().getCenter();
         Vec3d var9 = var8.subtract(var7);
         float var10 = (float)Math.toDegrees(Math.atan2(-var9.x, var9.z));
         float var11 = (float)MathHelper.clamp(-Math.toDegrees(Math.atan2(var9.y, Math.hypot(var9.x, var9.z))), -90.0, 90.0);
         float var12 = MathHelper.wrapDegrees(var10 - this.lastYaw);
         float var13 = var11 - this.lastPitch;
         float var14 = (float)Math.hypot((double)var12, (double)var13);
         boolean var15 = RayTraceUtil.rayTraceEntity(this.lastYaw, this.lastPitch, 999.0, var2);
         boolean var16 = mc.player.getAbilities().flying;
         if (!var15) {
            int var17 = ThreadLocalRandom.current().nextInt(2);
            if (this.reactionDelayTicks < var17) {
               this.reactionDelayTicks++;
            } else {
               float var18 = var14 > 5.0F ? 1.0F : 0.85F;
               this.legacyYawSpeed = MathHelper.lerp(0.55F, this.legacyYawSpeed, var18);
               this.legacyPitchSpeed = MathHelper.lerp(0.55F, this.legacyPitchSpeed, var18);
            }

            this.legacyIdleTicks = 0;
         } else {
            this.reactionDelayTicks = 0;
            this.legacyYawSpeed = MathHelper.lerp(0.5F, this.legacyYawSpeed, 0.4F);
            this.legacyPitchSpeed = MathHelper.lerp(0.5F, this.legacyPitchSpeed, 0.4F);
            this.legacyIdleTicks++;
         }

         this.aimFatigue = MathHelper.clamp(this.aimFatigue + 1.0E-5F, 0.0F, 0.05F);
         float var27 = ThreadLocalRandom.current().nextFloat(60.0F, 120.0F) / (var16 ? 1.1F : 1.0F);
         float var28 = ThreadLocalRandom.current().nextFloat(40.0F, 80.0F) / (var16 ? 1.1F : 1.0F);
         float var19 = this.legacyYawSpeed * this.legacyYawSpeed * (3.0F - 2.0F * this.legacyYawSpeed);
         float var20 = this.legacyPitchSpeed * this.legacyPitchSpeed * (3.0F - 2.0F * this.legacyPitchSpeed);
         float var21 = Math.max(var27 * var19 * (1.0F - this.aimFatigue), 45.0F);
         float var22 = Math.max(var28 * var20 * (1.0F - this.aimFatigue), 30.0F);
         if (!mc.player.isOnGround()) {
            var13 *= 0.85F;
         }

         if (var15 && this.legacyIdleTicks > 2 && ThreadLocalRandom.current().nextFloat() < 0.05F) {
            var12 += ThreadLocalRandom.current().nextFloat(-0.3F, 0.3F);
            var13 += ThreadLocalRandom.current().nextFloat(-0.15F, 0.15F);
         }

         float var23 = MathHelper.clamp(var12, -var21, var21);
         float var24 = MathHelper.clamp(var13, -var22, var22);
         if (var15 && Math.abs(var23) < 0.05F) {
            var23 = 0.0F;
         }

         if (var15 && Math.abs(var24) < 0.05F) {
            var24 = 0.0F;
         }

         float var25 = this.lastYaw + var23;
         float var26 = MathHelper.clamp(this.lastPitch + var24, -90.0F, 90.0F);
         TargetESP.update(
            new RotationState(var25, var26),
            Math.max(1.0F, Math.abs(MathHelper.wrapDegrees(var25 - this.lastYaw))),
            Math.max(1.0F, Math.abs(var26 - this.lastPitch)),
            360.0F,
            360.0F,
            1,
            1,
            false
         );
         this.lastYaw = var25;
         this.lastPitch = var26;
      }
   }

   public Vec3d randomValue() {
      return new Vec3d(0.01, 0.07, 0.02);
   }
}
