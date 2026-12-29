package ru.white.manager.rotation;

import ru.white.manager.event_impl.AttackAuraListener;
import ru.white.module.impl.combat.AttackAura;
import ru.white.utils.TargetESP;
import ru.white.utils.aura.GcdHelper;
import ru.white.utils.aura.RaycastUtils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public final class RotationSmoothing implements AttackAuraListener {
   private float currentYaw;
   private float currentPitch;
   private long lastUpdate;
   private LivingEntity previousTarget;
   private boolean initialized;

   @Override
   public void onRotation(AttackAura var1, LivingEntity var2, float[] var3, boolean var4) {
      if (mc.player != null && var2 != null) {
         long var5 = System.currentTimeMillis();
         if (!this.initialized || this.previousTarget != var2 || var5 - this.lastUpdate > 250L) {
            this.currentYaw = mc.player.getYRot();
            this.currentPitch = mc.player.getXRot();
            this.initialized = true;
            this.previousTarget = var2;
         }

         this.lastUpdate = var5;
         Vec3 var7 = RaycastUtils.getBestVector3dOnEntityBox(var2.getBoundingBox(), false);
         Vec3 var8 = var7.subtract(mc.player.getEyePosition());
         float var9 = (float)Math.toDegrees(Math.atan2(-var8.x, var8.z));
         float var10 = Mth.clamp(
            (float)(-Math.toDegrees(Math.atan2(var8.y, Math.hypot(var8.x, var8.z)))), -90.0F, 90.0F
         );
         float var11 = Mth.wrapDegrees(var9 - this.currentYaw);
         float var12 = var10 - this.currentPitch;
         float var13 = this.currentYaw + var11 * 0.68F;
         float var14 = this.currentPitch + var12 * 0.68F;
         double var15 = (double)var5 / 1000.0;
         float var17 = var4 ? 0.35F : 1.0F;
         float var18 = ((float)Math.sin(var15 * 18.0) * 14.0F + (float)Math.cos(var15 * 9.0) * 6.0F) * var17;
         float var19 = ((float)Math.cos(var15 * 18.0) * 10.0F + (float)Math.sin(var15 * 9.0) * 5.0F) * var17;
         float var20 = var13 + var18;
         float var21 = Mth.clamp(var14 + var19, -89.9F, 89.9F);
         var20 = Mth.wrapDegrees(GcdHelper.applyGCD(var20, this.currentYaw));
         var21 = Mth.clamp(GcdHelper.applyGCD(var21, this.currentPitch), -90.0F, 90.0F);
         TargetESP.update(
            new RotationState(var20, var21),
            Math.max(1.0F, Math.abs(Mth.wrapDegrees(var20 - this.currentYaw))),
            Math.max(1.0F, Math.abs(var21 - this.currentPitch)),
            360.0F,
            360.0F,
            1,
            1,
            false
         );
         this.currentYaw = var20;
         this.currentPitch = var21;
      }
   }
}
