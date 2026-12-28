package ru.white.manager.rotation;

import ru.white.manager.event_impl.AttackAuraListener;
import ru.white.module.impl.combat.AttackAura;
import ru.white.utils.TargetESP;
import ru.white.utils.aura.RayTraceUtil;
import ru.white.utils.aura.RaycastUtils;
import ru.white.utils.math.RenderMathUtils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class SmartRotation implements AttackAuraListener {
   private float currentSpeedYaw = 34.0F;
   private float currentSpeedPitch = 12.0F;

   @Override
   public void onRotation(AttackAura var1, LivingEntity var2, float[] var3, boolean var4) {
      if (mc.player != null && var2 != null) {
         Vec3d var5 = RaycastUtils.getBestVector3dOnEntityBox(var2.getBoundingBox())
            .subtract(mc.player.getEyePos())
            .normalize();
         float var6 = (float)Math.toDegrees(Math.atan2(-var5.x, var5.z));
         float var7 = (float)MathHelper.clamp(-Math.toDegrees(Math.atan2(var5.y, Math.hypot(var5.x, var5.z))), -90.0, 90.0);
         float var8 = RenderMathUtils.randomLerp(50.0F, 80.0F);
         float var9 = RenderMathUtils.randomLerp(7.0F, 12.0F);
         if (RayTraceUtil.rayTraceEntity(
            mc.player.getYaw(), mc.player.getPitch(), (double)var1.attackRange.getValue().floatValue(), var2
         )) {
            var8 = RenderMathUtils.randomLerp(3.0F, 4.0F);
            var9 = RenderMathUtils.randomLerp(1.0F, 2.0F);
         }

         float var10 = 0.3F;
         this.currentSpeedYaw = this.currentSpeedYaw + (var8 - this.currentSpeedYaw) * var10;
         this.currentSpeedPitch = this.currentSpeedPitch + (var9 - this.currentSpeedPitch) * var10;
         TargetESP.update(
            new RotationState(var6, var7),
            this.currentSpeedYaw,
            this.currentSpeedPitch,
            RenderMathUtils.random(360.0, 390.0),
            RenderMathUtils.random(360.0, 390.0),
            (int)RenderMathUtils.random(3.0, 5.0),
            1,
            false
         );
      }
   }
}
