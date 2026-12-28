package ru.white.module.impl.render;

import ru.white.alt.AccountData;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.FloatSetting;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.DrawUtils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Matrix3x2fStack;

@ModuleInfoAnnotation(
   name = "Health Alert",
   category = ModuleCategory.RENDER,
   desc = "Визуальный эффект когда мало здоровья"
)
@Environment(EnvType.CLIENT)
public class HealthAlertModule extends Module {
   public FloatSetting heath = new FloatSetting(this, "Кол в хп", 5.0F, 1.0F, 15.0F, 1.0F);
   public Animator animation_1 = new Animator();
   public Animator animation_2 = new Animator();
   public Animator animation_3 = new Animator();

   @PriorityAnnotation
   public void onDisplay(RenderContextEvent var1) {
      Matrix3x2fStack var2 = var1.getDrawContext().pose();
      var2.pushMatrix();
      if (mc.player != null && mc.level != null) {
         float var3 = mc.player.getHealth() + mc.player.getAbsorptionAmount();
         boolean var4 = false;
         if (var3 < this.heath.getValue()) {
            var4 = true;
         }

         this.animation_1.update();
         this.animation_1.run(var4 ? 1.0 : 0.0, 0.15F, EasingFunctions.SINE_OUT);
         if (this.animation_1.get() > 0.0F) {
            float var5 = (float)(0.6F + 0.15F * Math.sin((double)System.currentTimeMillis() / 150.0));
            float var6 = (float)(0.0 + 0.2F * Math.sin((double)System.currentTimeMillis() / 300.0));
            DrawUtils.Shape.gradientRect(
               0.0F,
               0.0F,
               (float)mc.getWindow().getGuiScaledWidth(),
               (float)mc.getWindow().getGuiScaledHeight(),
               new int[]{ColorUtils.getColor(0, var5 * this.animation_1.get()), 0, 0, 0},
               0.0F
            );
            DrawUtils.Shape.gradientRect(
               0.0F,
               0.0F,
               (float)mc.getWindow().getGuiScaledWidth(),
               (float)mc.getWindow().getGuiScaledHeight(),
               new int[]{0, ColorUtils.getColor(0, var5 * this.animation_1.get()), 0, 0},
               0.0F
            );
            DrawUtils.Shape.gradientRect(
               0.0F,
               0.0F,
               (float)mc.getWindow().getGuiScaledWidth(),
               (float)mc.getWindow().getGuiScaledHeight(),
               new int[]{0, 0, ColorUtils.getColor(0, var5 * this.animation_1.get()), 0},
               0.0F
            );
            DrawUtils.Shape.gradientRect(
               0.0F,
               0.0F,
               (float)mc.getWindow().getGuiScaledWidth(),
               (float)mc.getWindow().getGuiScaledHeight(),
               new int[]{0, 0, 0, ColorUtils.getColor(0, var5 * this.animation_1.get())},
               0.0F
            );
            DrawUtils.Shape.gradientRect(
               0.0F,
               0.0F,
               (float)mc.getWindow().getGuiScaledWidth(),
               (float)mc.getWindow().getGuiScaledHeight(),
               new int[]{ColorUtils.getColor(255, 0, 0, var6 * this.animation_1.get()), 0, 0, 0},
               0.0F
            );
            DrawUtils.Shape.gradientRect(
               0.0F,
               0.0F,
               (float)mc.getWindow().getGuiScaledWidth(),
               (float)mc.getWindow().getGuiScaledHeight(),
               new int[]{0, ColorUtils.getColor(255, 0, 0, var6 * this.animation_1.get()), 0, 0},
               0.0F
            );
            DrawUtils.Shape.gradientRect(
               0.0F,
               0.0F,
               (float)mc.getWindow().getGuiScaledWidth(),
               (float)mc.getWindow().getGuiScaledHeight(),
               new int[]{0, 0, ColorUtils.getColor(255, 0, 0, var6 * this.animation_1.get()), 0},
               0.0F
            );
            DrawUtils.Shape.gradientRect(
               0.0F,
               0.0F,
               (float)mc.getWindow().getGuiScaledWidth(),
               (float)mc.getWindow().getGuiScaledHeight(),
               new int[]{0, 0, 0, ColorUtils.getColor(255, 0, 0, var6 * this.animation_1.get())},
               0.0F
            );
         }
      }

      var2.popMatrix();
   }
}
