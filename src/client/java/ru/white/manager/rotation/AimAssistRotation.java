package ru.white.manager.rotation;

import ru.white.manager.event_impl.AttackAuraListener;
import ru.white.module.impl.combat.AttackAura;
import ru.white.utils.TargetESP;
import ru.white.utils.aura.RayTraceUtil;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.player.PlayerUtil;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class AimAssistRotation implements AttackAuraListener {
   private float currentSpeedPitch = 12.0F;
   private float currentSpeedPitch2 = 0.0F;

   @Override
   public void onRotation(AttackAura var1, LivingEntity var2, float[] var3, boolean var4) {
      Vec3d var5 = PlayerUtil.getVector2(var2);
      float var6 = (float)Math.toDegrees(Math.atan2(-var5.x, var5.z));
      float var7 = (float)MathHelper.clamp(-Math.toDegrees(Math.atan2(var5.y, Math.hypot(var5.x, var5.z))), -90.0, 90.0);
      RotationState var8 = new RotationState(var6, var7);
      float var9 = RenderMathUtils.random1(480.0F, 625.0F);
      float var10 = RenderMathUtils.random1(455.0F, 555.0F);
      float var11 = 0.5F;
      if (RayTraceUtil.rayTraceEntity(
         mc.player.getYaw(), mc.player.getPitch(), (double)var1.attackRange.getValue().floatValue(), var2
      )) {
         var10 = 0.0F;
         var9 = RenderMathUtils.randomLerp(450.0F, 700.0F);
      }

      TargetESP.update(var8, var9, var10, 425.0F, 425.0F, 0, 1, false);
   }
}
