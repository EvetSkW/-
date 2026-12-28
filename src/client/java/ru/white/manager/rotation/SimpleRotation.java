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
public class SimpleRotation implements AttackAuraListener {
   private float currentSpeedYaw = 24.0F;
   private float currentSpeedPitch = 6.0F;

   @Override
   public void onRotation(AttackAura var1, LivingEntity var2, float[] var3, boolean var4) {
      if (mc.player != null && var2 != null) {
         Vec3d var5 = PlayerUtil.getVector2(var2);
         float var6 = RenderMathUtils.randomLerp(35.0F, 40.0F);
         float var7 = RenderMathUtils.randomLerp(4.0F, 8.0F);
         float var8 = (float)Math.toDegrees(Math.atan2(-var5.x, var5.z));
         float var9 = (float)MathHelper.clamp(-Math.toDegrees(Math.atan2(var5.y, Math.hypot(var5.x, var5.z))), -90.0, 90.0);
         float var10 = 0.3F;
         if (RayTraceUtil.rayTraceEntity(mc.player.getYaw(), mc.player.getPitch(), 5.0, var2)) {
            var6 = 0.0F;
            var7 = 0.0F;
         }

         this.currentSpeedYaw = this.currentSpeedYaw + (var6 - this.currentSpeedYaw) * var10;
         this.currentSpeedPitch = this.currentSpeedPitch + (var7 - this.currentSpeedPitch) * var10;
         TargetESP.update(
            new RotationState(var8, var9),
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
