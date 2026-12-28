package ru.white.module.impl.render;

import ru.white.alt.AccountData;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ColorSetting;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.DrawUtils;

import java.awt.Color;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@ModuleInfoAnnotation(
   name = "Color Grade",
   desc = "Цветовая гамма мира (руки не затрагивает)",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class ColorGradeModule extends Module {
   public ColorSetting tintColor = new ColorSetting(this, "Цвет", new Color(80, 130, 255).getRGB());
   public FloatSetting intensity = new FloatSetting(this, "Сила тинта", 0.25F, 0.02F, 0.7F, 0.01F);
   public FloatSetting brightness = new FloatSetting(this, "Яркость", 0.0F, -0.4F, 0.4F, 0.01F);
   public BoolSetting vignetteOn = new BoolSetting(this, "Виньетка", false);
   public FloatSetting vignetteStr = new FloatSetting(
         this, "Сила виньетки", 0.45F, 0.1F, 0.85F, 0.05F
      )
      .setVisible(() -> this.vignetteOn.getValue());
   private static final int[][] PRESETS = new int[][]{{255, 110, 40}, {25, 60, 190}, {45, 165, 65}, {135, 25, 215}, {215, 150, 75}};

   @PriorityAnnotation(
      priority = 500
   )
   public void onRender3D(WorldRenderEvent var1) {
      if (mc.player != null && mc.world != null) {
         float var2 = (float)mc.getWindow().getFramebufferWidth() / 2.0F;
         float var3 = (float)mc.getWindow().getFramebufferHeight() / 2.0F;
         int var7 = this.tintColor.getValue();
         int var4 = var7 >> 16 & 0xFF;
         int var5 = var7 >> 8 & 0xFF;
         int var6 = var7 & 0xFF;
         int var8 = clamp255(this.intensity.getValue() * 255.0F);
         DrawUtils.Shape.rect(0.0F, 0.0F, var2, var3, ColorUtils.getColor(var4, var5, var6, var8));
         float var9 = this.brightness.getValue();
         if (var9 < -0.005F) {
            DrawUtils.Shape.rect(0.0F, 0.0F, var2, var3, ColorUtils.getColor(0, 0, 0, clamp255(-var9 * 255.0F)));
         } else if (var9 > 0.005F) {
            DrawUtils.Shape.rect(0.0F, 0.0F, var2, var3, ColorUtils.getColor(255, 255, 255, clamp255(var9 * 255.0F)));
         }

         if (this.vignetteOn.getValue()) {
            this.drawVignette(var2, var3, this.vignetteStr.getValue());
         }
      }
   }

   private void drawVignette(float var1, float var2, float var3) {
      int var4 = clamp255(var3 * 255.0F);
      int var5 = ColorUtils.getColor(0, 0, 0, var4);
      int var6 = ColorUtils.getColor(0, 0, 0, 0);
      float var7 = var1 * 0.52F;
      float var8 = var2 * 0.52F;
      DrawUtils.Shape.gradientRect(0.0F, 0.0F, var1, var8, new int[]{var5, var5, var6, var6}, 0.0F);
      DrawUtils.Shape.gradientRect(0.0F, var2 - var8, var1, var8, new int[]{var6, var6, var5, var5}, 0.0F);
      DrawUtils.Shape.gradientRect(0.0F, 0.0F, var7, var2, new int[]{var5, var6, var6, var5}, 0.0F);
      DrawUtils.Shape.gradientRect(var1 - var7, 0.0F, var7, var2, new int[]{var6, var5, var5, var6}, 0.0F);
   }

   private static int[] presetRgb(String var0) {
      return switch (var0) {
         case "Закат" -> PRESETS[0];
         case "Ночь" -> PRESETS[1];
         case "Лес" -> PRESETS[2];
         case "Пурпур" -> PRESETS[3];
         case "Ретро" -> PRESETS[4];
         default -> new int[]{128, 128, 128};
      };
   }

   private static int clamp255(float var0) {
      return (int)Math.max(0.0F, Math.min(255.0F, var0));
   }
}
