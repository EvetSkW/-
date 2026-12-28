package ru.white.manager.rotation;

import ru.white.manager.event_impl.AttackAuraListener;
import ru.white.module.impl.combat.AttackAura;
import ru.white.utils.FreeLookController;
import ru.white.utils.TargetESP;
import ru.white.utils.aura.CombatUtils;
import ru.white.utils.aura.RaycastUtils;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.player.PlayerUtil;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class RotationSnap implements AttackAuraListener {
   @Override
   public void onRotation(AttackAura var1, LivingEntity var2, float[] var3, boolean var4) {
      if (var1.typeSnap.is("Fov")) {
         this.fov(var1, var2, var4);
      } else {
         this.snap360(var1, var2, var3);
      }
   }

   private void snap360(AttackAura var1, LivingEntity var2, float[] var3) {
      boolean var4 = CombatUtils.shouldAttack(var2, false, true, true, -100L, var3);
      Vec3d var5 = PlayerUtil.getVector3(var2);
      float var6 = (float)Math.toDegrees(Math.atan2(-var5.x, var5.z));
      float var7 = (float)MathHelper.clamp(-Math.toDegrees(Math.atan2(var5.y, Math.hypot(var5.x, var5.z))), -90.0, 90.0);
      float var8 = RenderMathUtils.randomLerp(80.0F, 90.0F);
      float var9 = RenderMathUtils.randomLerp(80.0F, 90.0F);
      float var10 = (float)Math.cos((double)System.currentTimeMillis() / 30.0);
      float var11 = (float)Math.sin((double)System.currentTimeMillis() / 30.0);
      float var12 = var10 * RenderMathUtils.randomLerp(8.0F, 16.0F);
      float var13 = var11 * RenderMathUtils.randomLerp(8.0F, 16.0F);
      boolean var14 = false;
      if (var4) {
         var1.tick = 1.0F;
      }

      if (var1.tick > 0.0F) {
         var14 = true;
         var1.tick--;
      }

      if (!var14) {
         var12 = 0.0F;
         var13 = 0.0F;
         var6 = FreeLookController.freeYaw;
         var7 = FreeLookController.freePitch;
      }

      RotationState var15 = new RotationState(var6 + var12, var7 + var13);
      TargetESP.update(
         var15,
         var8,
         var9,
         (float)RenderMathUtils.randomInt(90, 180),
         (float)RenderMathUtils.randomInt(90, 180),
         RenderMathUtils.randomInt(0, 3),
         15,
         false
      );
   }

   private void fov(AttackAura var1, LivingEntity var2, boolean var3) {
      Vec3d var4 = RaycastUtils.getBestVector3dOnEntityBox(var2.getBoundingBox(), false)
         .add(
            0.3F * Math.sin((double)System.currentTimeMillis() / 50.0),
            0.1F * Math.sin((double)System.currentTimeMillis() / 50.0) + 0.3F * Math.cos((double)System.currentTimeMillis() / 50.0),
            0.3F * Math.cos((double)System.currentTimeMillis() / 50.0)
         )
         .subtract(mc.player.getEyePos());
      float var5 = (float)Math.toDegrees(Math.atan2(-var4.x, var4.z));
      float var6 = (float)MathHelper.clamp(-Math.toDegrees(Math.atan2(var4.y, Math.hypot(var4.x, var4.z))), -90.0, 90.0);
      float var7 = (float)Math.cos((double)System.currentTimeMillis() / 40.0) * 4.0F;
      float var8 = (float)Math.sin((double)System.currentTimeMillis() / 70.0) * 4.0F;
      if (!var3 || var1.getTargetFov(var2) >= (double)var1.fov.getValue().floatValue()) {
         var7 = 0.0F;
         var8 = 0.0F;
         var5 = FreeLookController.freeYaw;
         var6 = FreeLookController.freePitch;
      }

      TargetESP.update(new RotationState(var5 + var7, var6 + var8), 30.0F, 30.0F, 30.0F, 30.0F, 1, 15, false);
   }
}
