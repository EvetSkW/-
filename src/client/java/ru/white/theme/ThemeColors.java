package ru.white.theme;

import ru.white.utils.math.ColorUtils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class ThemeColors {
   private static final ThreadLocal<Integer> forcedDistortion = ThreadLocal.withInitial(() -> 0);

   private ThemeColors() {
   }

   public static int getVisualColor() {
      return ThemeManager.get().getActive().get(0);
   }

   public static int getHudColor() {
      return ThemeManager.get().getActive().get(5);
   }

   public static int getHudColor(float var0) {
      return ColorUtils.replAlpha(getHudColor(), var0);
   }

   public static int getTextColor() {
      return ThemeManager.get().getActive().get(3);
   }

   public static int getDarkTextColor() {
      return ThemeManager.get().getActive().get(4);
   }

   public static int getBackgroundColor() {
      return ThemeManager.get().getActive().get(1);
   }

   public static int getOutlineColor() {
      return ThemeManager.get().getActive().get(2);
   }

   public static int getSeparatorColor() {
      return ColorUtils.getColor(255, 0.1F);
   }

   public static int getLightBackgroundColor() {
      return ThemeManager.get().getActive().get(7);
   }

   public static int byIndex(int var0) {
      return ThemeManager.get().getActive().get(var0);
   }

   public static float getOpacity() {
      return ThemeManager.get().getActive().getSlider(0);
   }

   public static int getBlur() {
      return Math.round(ThemeManager.get().getActive().getSlider(1));
   }

   public static boolean getShadow() {
      return ThemeManager.get().getActive().getBool(0);
   }

   public static boolean getDistortion() {
      return forcedDistortion.get() > 0 || ThemeManager.get().getActive().getBool(1);
   }

   public static boolean getThemeBlur() {
      Theme var0 = ThemeManager.get().getActive();
      return !var0.builtin && var0.getSlider(1) > 0.0F;
   }

   public static void forceDistortion() {
      forcedDistortion.set(forcedDistortion.get() + 1);
   }

   public static void restoreForcedDistortion() {
      int var0 = forcedDistortion.get() - 1;
      if (var0 <= 0) {
         forcedDistortion.remove();
      } else {
         forcedDistortion.set(var0);
      }
   }

   public static int getSeparatorColor(float var0) {
      return ColorUtils.multAlpha(ThemeManager.get().getActive().get(6), var0);
   }

   public static int getTextColor(float var0) {
      return ColorUtils.replAlpha(ThemeManager.get().getActive().get(3), var0);
   }

   public static int getLightBackgroundColor(float var0) {
      return ColorUtils.multAlpha(ThemeManager.get().getActive().get(7), var0);
   }

   public static int getOutlineColor(float var0) {
      return ColorUtils.multAlpha(ThemeManager.get().getActive().get(2), var0);
   }

   public static int getDarkTextColor(float var0) {
      return ColorUtils.replAlpha(ThemeManager.get().getActive().get(4), var0);
   }

   public static int getBackgroundColor(float var0) {
      return ColorUtils.replAlpha(ThemeManager.get().getActive().get(1), var0);
   }
}
