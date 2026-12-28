package ru.white.manager.rotation;

import ru.white.manager.event_impl.AttackAuraListener;
import ru.white.module.impl.combat.AttackAura;
import ru.white.utils.FreeLookController;
import ru.white.utils.TargetESP;
import ru.white.utils.aura.RayTraceUtil;
import ru.white.utils.aura.RaycastUtils;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class AimHumanizer implements AttackAuraListener {
   private final boolean fovMode;
   private final float[] pitchHistory = new float[30];
   private LivingEntity lastTarget;
   private long lastAttackMarker;
   private int ticksAfterAttack = 30;
   private int targetTicks;

   public AimHumanizer(boolean var1) {
      this.fovMode = var1;
   }

   @Override
   public void onRotation(AttackAura var1, LivingEntity var2, float[] var3, boolean var4) {
      if (var2 != this.lastTarget) {
         this.lastTarget = var2;
         Arrays.fill(this.pitchHistory, mc.player.getPitch());
         this.ticksAfterAttack = 30;
         this.targetTicks = 0;
      }

      Vec3d var5 = RaycastUtils.getBestVector3dOnEntityBox(var2.getBoundingBox(), false).subtract(mc.player.getEyePos());
      float var6 = (float)Math.toDegrees(Math.atan2(-var5.x, var5.z));
      float var7 = (float)MathHelper.clamp(-Math.toDegrees(Math.atan2(var5.y, Math.hypot(var5.x, var5.z))), -90.0, 90.0);
      System.arraycopy(this.pitchHistory, 0, this.pitchHistory, 1, this.pitchHistory.length - 1);
      this.pitchHistory[0] = var7;
      if (var1.attackFlickAt != this.lastAttackMarker) {
         this.lastAttackMarker = var1.attackFlickAt;
         this.ticksAfterAttack = 0;
      } else if (this.ticksAfterAttack < 30) {
         this.ticksAfterAttack++;
      }

      float var8 = (float)mc.player.age + mc.getRenderTickCounter().getTickProgress(false);
      float var9 = (float)(Math.sin((double)var8 * 0.4000000008323731) * 3.0 + Math.sin((double)var8 * 0.9500002390239708 + 1.4000004888461306) * 2.0);
      float var10 = (float)(Math.cos((double)var8 * 0.5 + 0.7000001555309916) * 0.5 + Math.cos((double)var8 * 0.7800000620494261 + 3.10000031689524) * 1.5);
      int var11 = MathHelper.clamp(10 - this.ticksAfterAttack, 0, this.pitchHistory.length - 1);
      float var12 = lerpAngle(mc.player.getPitch(), this.pitchHistory[var11] + var10 * 1.5F, random(0.1F, 0.5F));
      float var13 = lerpAngle(mc.player.getYaw(), var6 + var9, random(0.1F, 0.4F));
      if (this.targetTicks >= 2) {
         double var14 = (double)var3[0];
         if (!RayTraceUtil.rayTraceEntity(mc.player.getYaw(), mc.player.getPitch(), var14, var2)) {
            var13 = var6;
         }

         if (!RayTraceUtil.rayTraceEntity(var6, var12, var14, var2)) {
            var12 = var7;
         }

         if (!RayTraceUtil.rayTraceEntity(var13 + var9, var12 + var10, var14, var2)
            && RayTraceUtil.rayTraceEntity(var6, var7, var14, var2)) {
            var9 = MathHelper.clamp(var9, -0.05F, 0.05F);
            var10 = MathHelper.clamp(var10, -0.05F, 0.05F);
         }
      }

      if (this.ticksAfterAttack <= 4 && this.ticksAfterAttack % 2 == 0) {
         var13 = mc.player.getYaw();
      }

      float var16 = (this.fovMode ? FreeLookController.freePitch : var12) + var10;
      TargetESP.update(new RotationState(var13 + var9, var16), 220.0F, 220.0F, 35.0F, 35.0F, 1, 1, false);
      this.targetTicks++;
   }

   private static float lerpAngle(float var0, float var1, float var2) {
      float var3 = MathHelper.wrapDegrees(var1 - var0);
      return Math.abs(var3) < 0.5F ? var1 : MathHelper.wrapDegrees(var0 + var3 * MathHelper.clamp(var2, 0.0F, 1.0F));
   }

   private static float random(float var0, float var1) {
      return (float)ThreadLocalRandom.current().nextDouble((double)var0, (double)var1);
   }
}
