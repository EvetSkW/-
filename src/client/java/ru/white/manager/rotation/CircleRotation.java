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
public class CircleRotation implements AttackAuraListener {
   private float currentSpeedYaw = 24.0F;
   private float currentSpeedPitch = 6.0F;
   private float currentSpeedYawf = 0.0F;
   private float currentSpeedPitchf = 0.0F;

   @Override
   public void onRotation(AttackAura var1, LivingEntity var2, float[] var3, boolean var4) {
      if (mc.player != null && var2 != null) {
         Vec3d var5 = PlayerUtil.getVector2(var2);
         float var6 = (float)(Math.cos((double)System.currentTimeMillis() / 200.0) * (double)RenderMathUtils.randomLerp(6.0F, 8.0F));
         float var7 = (float)(Math.sin((double)System.currentTimeMillis() / 200.0) * (double)RenderMathUtils.randomLerp(6.0F, 8.0F));
         float var8 = RenderMathUtils.randomLerp(35.0F, 40.0F);
         float var9 = RenderMathUtils.randomLerp(4.0F, 8.0F);
         float var10 = (float)Math.toDegrees(Math.atan2(-var5.x, var5.z));
         float var11 = (float)MathHelper.clamp(-Math.toDegrees(Math.atan2(var5.y, Math.hypot(var5.x, var5.z))), -90.0, 90.0);
         float var12 = 0.3F;
         if (RayTraceUtil.rayTraceEntity(mc.player.getYaw(), mc.player.getPitch(), 5.0, var2)) {
            var8 = 0.0F;
            var9 = 0.0F;
         }

         this.currentSpeedYaw = this.currentSpeedYaw + (var8 - this.currentSpeedYaw) * var12;
         this.currentSpeedPitch = this.currentSpeedPitch + (var9 - this.currentSpeedPitch) * var12;
         TargetESP.update(
            new RotationState(var10, var11),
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
