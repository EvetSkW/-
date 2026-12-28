package ru.white.utils;

import ru.white.manager.event_impl.AttackAuraListener;
import ru.white.manager.rotation.RotationState;
import ru.white.module.impl.combat.AttackAura;
import ru.white.utils.aura.CombatUtils;
import ru.white.utils.aura.RaycastUtils;
import ru.white.utils.math.RenderMathUtils;

import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class SmoothAimAssist implements AttackAuraListener {
   private static final long NO_TIMESTAMP = -1L;
   private long timestamp = -1L;

   @Override
   public void onRotation(AttackAura var1, LivingEntity var2, float[] var3, boolean var4) {
      if (mc.player != null && var2 != null) {
         RotationState var5 = new RotationState(mc.player.getYaw(), mc.player.getPitch());
         RotationState var6 = this.resolveTarget(var2);
         boolean var7 = CombatUtils.shouldAttack(var2, false, true, true, (long)(-RenderMathUtils.random(150.0, 250.0)), var3);
         RotationState var8 = this.resolve(var5, var6, var2, true, var7, var3);
         TargetESP.update(var8, 360.0F, 360.0F, 45.0F, 45.0F, 0, 15, false);
      }
   }

   private RotationState resolve(RotationState var1, RotationState var2, LivingEntity var3, boolean var4, boolean var5, float[] var6) {
      if (mc.player == null) {
         return var1;
      } else if (var4 && var3 != null && var5) {
         this.timestamp = -1L;
         return this.approach(var1, var2, 130.0F, 130.0F, 0.85F, 0.0F, 0.0F);
      } else {
         RotationState var7 = this.deltaTo(var1, var2);
         float var8 = Math.max((float)Math.hypot((double)Math.abs(var7.yaw), (double)Math.abs(var7.pitch)), 1.0E-4F);
         long var9 = System.currentTimeMillis();
         float var11 = measure(4.0F, 15.0F) * (float)Math.sin((double)var9 / 95.0);
         float var12 = measure(6.0F, 7.0F) * (float)Math.cos((double)var9 / 45.0);
         boolean var13 = CombatUtils.shouldAttack(var3, false, true, true, -535L, var6);
         float var14 = Math.abs(var7.yaw / var8) * (var13 ? 45.0F : 0.0F);
         float var15 = Math.abs(var7.pitch / var8) * (var13 ? 45.0F : 0.0F);
         return new RotationState(
            smooth(0.85F, var1.yaw, var1.yaw + MathHelper.clamp(var7.yaw, -var14, var14) + var11),
            MathHelper.clamp(smooth(0.85F, var1.pitch, var1.pitch + MathHelper.clamp(var7.pitch, -var15, var15) + var12), -90.0F, 90.0F)
         );
      }
   }

   private RotationState approach(RotationState var1, RotationState var2, float var3, float var4, float var5, float var6, float var7) {
      RotationState var8 = this.deltaTo(var1, var2);
      float var9 = Math.max((float)Math.hypot((double)Math.abs(var8.yaw), (double)Math.abs(var8.pitch)), 1.0E-4F);
      float var10 = Math.abs(var8.yaw / var9) * var3;
      float var11 = Math.abs(var8.pitch / var9) * var4;
      return new RotationState(
         smooth(var5, var1.yaw, var1.yaw + MathHelper.clamp(var8.yaw, -var10, var10) + var6),
         MathHelper.clamp(smooth(var5, var1.pitch, var1.pitch + MathHelper.clamp(var8.pitch, -var11, var11) + var7), -90.0F, 90.0F)
      );
   }

   private RotationState resolveTarget(LivingEntity var1) {
      Vec3d var2 = RaycastUtils.getBestVector3dOnEntityBox(var1.getBoundingBox(), false);
      if (var2 == null) {
         var2 = var1.getBoundingBox().getCenter();
      }

      Vec3d var3 = var2.subtract(mc.player.getEyePos());
      return new RotationState(
         (float)MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(var3.z, var3.x)) - 90.0),
         (float)MathHelper.clamp(-Math.toDegrees(Math.atan2(var3.y, Math.hypot(var3.x, var3.z))), -90.0, 90.0)
      );
   }

   private RotationState deltaTo(RotationState var1, RotationState var2) {
      return new RotationState(
         MathHelper.wrapDegrees(var2.yaw - var1.yaw), MathHelper.clamp(MathHelper.wrapDegrees(var2.pitch - var1.pitch), -90.0F, 90.0F)
      );
   }

   private static float measure(float var0, float var1) {
      return (float)ThreadLocalRandom.current().nextDouble((double)var0, (double)var1);
   }

   private static float smooth(float var0, float var1, float var2) {
      return var1 + var0 * (var2 - var1);
   }
}
