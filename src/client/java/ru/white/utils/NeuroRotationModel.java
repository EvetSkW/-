package ru.white.utils;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.AttackAuraListener;
import ru.white.manager.rotation.RotationState;
import ru.white.module.impl.combat.AttackAura;
import ru.white.utils.aura.CombatUtils;
import ru.white.utils.math.RenderMathUtils;

import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class NeuroRotationModel implements AttackAuraListener {
   private boolean initialized;
   private float lastCameraYaw;
   private float lastCameraPitch;
   private float prevAppliedYaw;
   private float prevAppliedPitch;
   private float lastHitX = 0.5F;
   private float lastHitY = 0.5F;
   private float lastHitZ = 0.5F;
   private float lastSmoothness = 1.0F;
   private float lastPeak = 0.0F;
   private int sinceAttack = 999;
   private float strikeX = 0.5F;
   private float strikeY = 0.5F;
   private float strikeZ = 0.5F;

   @Override
   public void onRotation(AttackAura var1, LivingEntity var2, float[] var3, boolean var4) {
      boolean var5 = CombatUtils.shouldAttackNeuro(var2, false, true, true, -350L, var3);
      float var6 = mc.player.getYaw();
      float var7 = mc.player.getPitch();
      if (!this.initialized) {
         this.lastCameraYaw = var6;
         this.lastCameraPitch = var7;
         this.initialized = true;
      }

      float var8 = MathHelper.wrapDegrees(var6 - this.lastCameraYaw);
      float var9 = var7 - this.lastCameraPitch;
      Vec3d var10 = var2.getBoundingBox().getCenter().subtract(mc.player.getEyePos());
      float var11 = yawTo(var10);
      float var12 = pitchTo(var10);
      float var13 = MathHelper.wrapDegrees(var11 - var6);
      float var14 = var12 - var7;
      float var15 = (float)mc.player.getEyePos().distanceTo(var2.getBoundingBox().getCenter());
      if (var5) {
         Vec3d var40 = this.pointFromHitbox(var2.getBoundingBox(), this.strikeX, this.strikeY, this.strikeZ).subtract(mc.player.getEyePos());
         TargetESP.update(new RotationState(yawTo(var40), pitchTo(var40)), 180.0F, 180.0F, 900.0F, 900.0F, 3, 15, false);
         this.prevAppliedYaw = var8;
         this.prevAppliedPitch = var9;
         this.lastCameraYaw = var6;
         this.lastCameraPitch = var7;
      } else {
         if (var1.justAttacked) {
            var1.justAttacked = false;
            this.sinceAttack = 0;
            this.pickStrikePoint();
         } else {
            this.sinceAttack = Math.min(this.sinceAttack + 1, 999);
         }

         float[] var16 = NeuroAimModelManager.get().nextMove(var13, var14, (float)Math.min(this.sinceAttack, 60));
         if (var16 != null) {
            float var41 = var6 + var16[0];
            float var42 = MathHelper.clamp(var7 + var16[1], -90.0F, 90.0F);
            TargetESP.update(
               new RotationState(var41, var42),
               Math.max(Math.abs(var16[0]), 1.0F),
               Math.max(Math.abs(var16[1]), 1.0F),
               (float)RenderMathUtils.randomInt(900, 1424),
               (float)RenderMathUtils.randomInt(900, 1424),
               RenderMathUtils.randomInt(3, 5),
               15,
               false
            );
            this.prevAppliedYaw = var8;
            this.prevAppliedPitch = var9;
            this.lastCameraYaw = var6;
            this.lastCameraPitch = var7;
         } else {
            double[] var17 = NeuroAimModel.features(
               var13,
               var14,
               var8,
               var9,
               this.prevAppliedYaw,
               this.prevAppliedPitch,
               this.lastHitX,
               this.lastHitY,
               this.lastHitZ,
               var15,
               this.lastSmoothness,
               this.lastPeak
            );
            NeuroAimModel.MoluchClient var18 = NeuroAimModelManager.get().predictDetailed(var17);
            this.lastHitX = var18.hitX;
            this.lastHitY = var18.hitY;
            this.lastHitZ = var18.hitZ;
            this.lastSmoothness = var18.smoothness;
            this.lastPeak = var18.peak;
            Vec3d var19 = this.pointFromHitbox(var2.getBoundingBox(), var18.hitX, var18.hitY, var18.hitZ);
            Vec3d var20 = var19.subtract(mc.player.getEyePos());
            float var21 = yawTo(var20);
            float var22 = pitchTo(var20);
            float var23 = MathHelper.wrapDegrees(var21 - var6);
            float var24 = var22 - var7;
            float var25 = (float)Math.hypot((double)var23, (double)var24);
            float var26 = MathHelper.clamp(1.0F - var25 / 35.0F, 0.15F, 1.0F);
            float var27 = 1.0F + (1.0F - var18.smoothness) * 0.9F;
            float var28 = (var18.yawShake + var18.yawLead * 0.16F + var18.yawAccel * 0.05F) * var26 * var27;
            float var29 = (var18.pitchShake + var18.pitchLead * 0.16F + var18.pitchAccel * 0.05F) * var26 * var27;
            float[] var30 = NeuroAimModelManager.get().nextJitter((float)Math.hypot((double)var8, (double)var9));
            float var31 = MathHelper.clamp(var30[0], -8.0F, 8.0F);
            float var32 = MathHelper.clamp(var30[1], -5.0F, 5.0F);
            float var33 = var21 + var28 + var31;
            float var34 = MathHelper.clamp(var22 + var29 + var32, -90.0F, 90.0F);
            float var35 = MathHelper.wrapDegrees(var33 - var6);
            float var36 = var34 - var7;
            float var37 = var18.peak * 18.0F;
            float var38 = MathHelper.clamp(Math.max(var18.yawSpeed, Math.abs(var23) * 0.6F) + var37, 0.0F, 80.0F);
            float var39 = MathHelper.clamp(Math.max(var18.pitchSpeed, Math.abs(var24) * 0.03F) + var37 * 0.4F, 0.0F, 11.0F);
            TargetESP.update(
               new RotationState(var33, var34),
               var38,
               var39,
               (float)RenderMathUtils.randomInt(900, 1424),
               (float)RenderMathUtils.randomInt(900, 1424),
               RenderMathUtils.randomInt(3, 5),
               15,
               false
            );
            this.prevAppliedYaw = var8;
            this.prevAppliedPitch = var9;
            this.lastCameraYaw = var6;
            this.lastCameraPitch = var7;
         }
      }
   }

   private void pickStrikePoint() {
      ThreadLocalRandom var1 = ThreadLocalRandom.current();
      this.strikeX = 0.3F + var1.nextFloat() * 0.4F;
      this.strikeY = 0.3F + var1.nextFloat() * 0.4F;
      this.strikeZ = 0.3F + var1.nextFloat() * 0.4F;
   }

   private Vec3d pointFromHitbox(Box var1, float var2, float var3, float var4) {
      return new Vec3d(
         MathHelper.lerp((double)var2, var1.minX, var1.maxX),
         MathHelper.lerp((double)var3, var1.minY, var1.maxY),
         MathHelper.lerp((double)var4, var1.minZ, var1.maxZ)
      );
   }

   private static float yawTo(Vec3d var0) {
      return (float)Math.toDegrees(Math.atan2(-var0.x, var0.z));
   }

   private static float pitchTo(Vec3d var0) {
      return (float)MathHelper.clamp(-Math.toDegrees(Math.atan2(var0.y, Math.hypot(var0.x, var0.z))), -90.0, 90.0);
   }
}