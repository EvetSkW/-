package ru.white.module.impl.combat;

import ru.white.manager.event_impl.AttackTargetEvent;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.RotationState;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.FreeLookController;
import ru.white.utils.TargetESP;
import ru.white.utils.aura.RaycastUtils;
import ru.white.utils.math.RenderMathUtils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

@ModuleInfoAnnotation(
   name = "Hit Boxes",
   desc = "Увеличивает хит бокс игрока",
   category = ModuleCategory.COMBAT
)
@Environment(EnvType.CLIENT)
public class HitBoxesModule extends Module {
   public FloatSetting size = new FloatSetting(this, "Размер хит бокса", 0.3F, 0.1F, 1.0F, 0.1F);
   public ModeSetting type = new ModeSetting(this, "Режим", "Обычный", "Ротация");
   public ModeSetting typeRot = new ModeSetting(this, "Режим ротации", "Постоянный", "При ударе")
      .setVisible(() -> this.type.is("Ротация"));
   public static LivingEntity pendingTarget = null;
   public static int attackTimer = 0;

   public static HitBoxesModule get() {
      return ModuleRegistry.get(HitBoxesModule.class);
   }

   @PriorityAnnotation
   public void onEvent(AttackTargetEvent var1) {
      if (this.typeRot.is("При ударе")) {
         pendingTarget = (LivingEntity)var1.getTarget();
         attackTimer = 0;
      }
   }

   @PriorityAnnotation
   public void onUpdate(TickEvent var1) {
      if (mc.player != null && mc.world != null && this.type.is("Ротация")) {
         if (this.typeRot.is("Постоянный")) {
            if (!(mc.crosshairTarget instanceof EntityHitResult var3)) {
               pendingTarget = null;
               return;
            }

            if (!(var3.getEntity() instanceof LivingEntity var5) || mc.player.distanceTo(var5) > 4.0F) {
               pendingTarget = null;
               return;
            }

            if (var5 instanceof PlayerEntity var6) {
               pendingTarget = var6;
               this.onHitBox(var6);
            } else {
               pendingTarget = null;
            }
         }

         if (this.typeRot.is("При ударе") && pendingTarget != null) {
            if (!pendingTarget.isAlive() || mc.player.distanceTo(pendingTarget) > 4.0F) {
               pendingTarget = null;
               return;
            }

            this.onHitBox(pendingTarget);
            attackTimer++;
            if (attackTimer >= 3) {
               pendingTarget = null;
               attackTimer = 0;
            }
         }
      }
   }

   public void onHitBox(LivingEntity var1) {
      if (this.typeRot.is("Постоянный")) {
         Vec3d var2 = RaycastUtils.getBestVector3dOnEntityBox(var1.getBoundingBox(), false).subtract(mc.player.getEyePos());
         float var3 = (float)Math.toDegrees(Math.atan2(-var2.x, var2.z));
         float var4 = (float)MathHelper.clamp(-Math.toDegrees(Math.atan2(var2.y, Math.hypot(var2.x, var2.z))), -90.0, 90.0);
         float var5 = (float)Math.cos((double)System.currentTimeMillis() / 40.0);
         float var6 = (float)Math.sin((double)System.currentTimeMillis() / 70.0);
         float var7 = var5 * RenderMathUtils.randomLerp(1.0F, 2.0F);
         float var8 = var6 * RenderMathUtils.randomLerp(1.0F, 2.0F);
         RotationState var9 = new RotationState(var3 + var7, FreeLookController.freePitch + var8);
         TargetESP.update(
            var9,
            RenderMathUtils.randomLerp(12.0F, 25.0F),
            RenderMathUtils.randomLerp(22.0F, 25.0F),
            RenderMathUtils.randomLerp(24.0F, 26.0F),
            RenderMathUtils.randomLerp(24.0F, 26.0F),
            0,
            15,
            false
         );
      }

      if (this.typeRot.is("При ударе")) {
         Vec3d var10 = var1.getEntityPos().add(0.0, (double)(var1.getHeight() / 2.0F), 0.0).subtract(mc.player.getEyePos()).normalize();
         float var11 = (float)Math.toDegrees(Math.atan2(-var10.x, var10.z));
         float var12 = (float)MathHelper.clamp(
            -Math.toDegrees(Math.atan2(var10.y, Math.hypot(var10.x, var10.z))), -90.0, 90.0
         );
         float var13 = (float)Math.cos((double)System.currentTimeMillis() / 180.0);
         float var14 = (float)Math.sin((double)System.currentTimeMillis() / 180.0);
         float var15 = var13 * RenderMathUtils.randomLerp(2.0F, 4.0F);
         float var16 = var14 * RenderMathUtils.randomLerp(2.0F, 4.0F);
         RotationState var17 = new RotationState(var11 + var15, var12 + var16);
         TargetESP.update(
            var17,
            RenderMathUtils.randomLerp(152.0F, 255.0F),
            RenderMathUtils.randomLerp(125.0F, 255.0F),
            RenderMathUtils.randomLerp(152.0F, 255.0F),
            RenderMathUtils.randomLerp(152.0F, 255.0F),
            0,
            15,
            false
         );
      }
   }
}
