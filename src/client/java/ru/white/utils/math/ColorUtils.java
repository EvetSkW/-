package ru.white.utils.math;

import ru.white.MoluchClient;
import ru.white.module.impl.render.ClickGuiScreen;
import ru.white.module.impl.render.HudModule;
import ru.white.theme.Theme;
import ru.white.theme.ThemeColors;
import ru.white.theme.ThemeManager;
import ru.white.utils.animation.NumberLerp;

import it.unimi.dsi.fastutil.chars.Char2IntArrayMap;
import java.awt.Color;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.DelayQueue;
import java.util.concurrent.Delayed;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public final class ColorUtils {
   private static final long CACHE_EXPIRATION_TIME = 60000L;
   private static final ConcurrentHashMap<ColorUtils.iiliilliliilliliilliliillilliililliililiililli, ColorUtils.MoluchClient> colorCache = new ConcurrentHashMap<>();
   private static final ScheduledExecutorService cacheCleaner = Executors.newScheduledThreadPool(1);
   private static final DelayQueue<ColorUtils.MoluchClient> cleanupQueue = new DelayQueue<>();
   public static Char2IntArrayMap colorCodes = new Char2IntArrayMap() {
      {
         this.put('0', 0);
         this.put('1', 170);
         this.put('2', 43520);
         this.put('3', 43690);
         this.put('4', 11141120);
         this.put('5', 11141290);
         this.put('6', 16755200);
         this.put('7', 11184810);
         this.put('8', 5592405);
         this.put('9', 5592575);
         this.put('A', 5635925);
         this.put('B', 5636095);
         this.put('C', 16733525);
         this.put('D', 16733695);
         this.put('E', 16777045);
         this.put('F', 16777215);
      }
   };
   public static final Pattern FORMATTING_CODE_PATTERN = Pattern.compile("(?i)§[0-9a-f-or]");
   public static final int RED = getColor(255, 0, 0);
   public static final int GREEN = getColor(0, 255, 0);
   public static final int BLUE = getColor(0, 0, 255);
   public static final int YELLOW = getColor(255, 255, 0);
   public static final int WHITE = getColor(255);
   public static final int BLACK = getColor(0);

   public static int[] solid8(int var0) {
      return new int[]{var0, var0, var0, var0, var0, var0, var0, var0};
   }

   public static int interpolateColorsBackAndForth(int var0, int var1, int var2, int var3, boolean var4) {
      int var5 = (int)((System.currentTimeMillis() / (long)var0 + (long)var1) % 360L);
      var5 = (var5 >= 180 ? 360 - var5 : var5) * 2;
      return interpolateColor(var2, var3, (float)var5 / 360.0F, var4);
   }

   public static int getHealthColor(float var0, float var1) {
      float var2 = MathHelper.clamp(var0 / var1, 0.0F, 1.0F);
      return var2 <= 0.5F
         ? interpolateColor2(new Color(255, 0, 0).getRGB(), new Color(255, 255, 0).getRGB(), var2 / 0.5F)
         : interpolateColor2(new Color(255, 255, 0).getRGB(), new Color(0, 255, 0).getRGB(), (var2 - 0.5F) / 0.5F);
   }

   public static int client() {
      Theme var0 = getTheme();
      Theme var1 = getPreTheme();
      return interpolate(var0.get(0), var1.get(0), (double)(1.0F - ClickGuiScreen.animation14.getOutput()));
   }

   public static int background() {
      Theme var0 = getTheme();
      Theme var1 = getPreTheme();
      return interpolate(var0.get(1), var1.get(1), (double)(1.0F - ClickGuiScreen.animation14.getOutput()));
   }

   private static Theme getTheme() {
      return ClickGuiScreen.selectedTheme != null
         ? ClickGuiScreen.selectedTheme
         : ThemeManager.get().getActive();
   }

   private static Theme getPreTheme() {
      return ClickGuiScreen.preSelectedTheme != null
         ? ClickGuiScreen.preSelectedTheme
         : getTheme();
   }

   public static int interpolateColor2(int var0, int var1, float var2) {
      var2 = MathHelper.clamp(var2, 0.0F, 1.0F);
      Color var3 = new Color(var0, true);
      Color var4 = new Color(var1, true);
      int var5 = (int)((float)var3.getRed() + (float)(var4.getRed() - var3.getRed()) * var2);
      int var6 = (int)((float)var3.getGreen() + (float)(var4.getGreen() - var3.getGreen()) * var2);
      int var7 = (int)((float)var3.getBlue() + (float)(var4.getBlue() - var3.getBlue()) * var2);
      int var8 = (int)((float)var3.getAlpha() + (float)(var4.getAlpha() - var3.getAlpha()) * var2);
      return new Color(var5, var6, var7, var8).getRGB();
   }

   public static int interpolateColor(int var0, int var1, float var2, boolean var3) {
      var2 = Math.min(1.0F, Math.max(0.0F, var2));
      Color var4 = new Color(var0, true);
      Color var5 = new Color(var1, true);
      return new Color(
            (int)((float)var4.getRed() + (float)(var5.getRed() - var4.getRed()) * var2),
            (int)((float)var4.getGreen() + (float)(var5.getGreen() - var4.getGreen()) * var2),
            (int)((float)var4.getBlue() + (float)(var5.getBlue() - var4.getBlue()) * var2),
            (int)((float)var4.getAlpha() + (float)(var5.getAlpha() - var4.getAlpha()) * var2)
         )
         .getRGB();
   }

   public static int applyOpacity(int var0, float var1) {
      int var2 = var0 >> 24 & 0xFF;
      int var3 = (int)((float)var2 * var1);
      var3 = Math.max(0, Math.min(255, var3));
      return var0 & 16777215 | var3 << 24;
   }

   public static int interpolateColor(int var0, int var1, float var2) {
      var2 = Math.min(1.0F, Math.max(0.0F, var2));
      int var3 = var0 >> 24 & 0xFF;
      int var4 = var0 >> 16 & 0xFF;
      int var5 = var0 >> 8 & 0xFF;
      int var6 = var0 & 0xFF;
      int var7 = var1 >> 24 & 0xFF;
      int var8 = var1 >> 16 & 0xFF;
      int var9 = var1 >> 8 & 0xFF;
      int var10 = var1 & 0xFF;
      int var11 = (int)((float)var3 + (float)(var7 - var3) * var2);
      int var12 = (int)((float)var4 + (float)(var8 - var4) * var2);
      int var13 = (int)((float)var5 + (float)(var9 - var5) * var2);
      int var14 = (int)((float)var6 + (float)(var10 - var6) * var2);
      return var11 << 24 | var12 << 16 | var13 << 8 | var14;
   }

   public static int[] solid(int var0) {
      return new int[]{var0, var0, var0, var0, var0, var0, var0, var0, var0};
   }

   public static String removeFormatting(String var0) {
      return var0 != null && !var0.isEmpty() ? FORMATTING_CODE_PATTERN.matcher(var0).replaceAll("") : null;
   }

   public static int multRed(int var0, float var1) {
      return getColorRaw(red(var0), Math.min(255, Math.round((float)green(var0) / var1)), Math.min(255, Math.round((float)blue(var0) / var1)), alpha(var0));
   }

   public static int reAlphaInt(int var0, int var1) {
      return MathHelper.clamp(var1, 0, 255) << 24 | var0 & 16777215;
   }

   public static int swapAlpha(int var0, float var1) {
      int var2 = var0 >> 16 & 0xFF;
      int var3 = var0 >> 8 & 0xFF;
      int var4 = var0 & 0xFF;
      return getColor2(var2, var3, var4, (int)var1);
   }

   public static int getColor2(int var0, int var1, int var2, int var3) {
      int var4 = 0;
      var4 |= var3 << 24;
      var4 |= var0 << 16;
      var4 |= var1 << 8;
      int var8;
      return var8 = var4 | var2;
   }

   public static Color TwoColoreffect(Color var0, Color var1, double var2) {
      float var4 = MathHelper.clamp((float)Math.sin((Math.PI * 6) * (var2 / 4.0 % 1.0)) / 2.0F + 0.5F, 0.0F, 1.0F);
      return new Color(
         MathHelper.lerp((float)var0.getRed() / 255.0F, (float)var1.getRed() / 255.0F, var4),
         MathHelper.lerp((float)var0.getGreen() / 255.0F, (float)var1.getGreen() / 255.0F, var4),
         MathHelper.lerp((float)var0.getBlue() / 255.0F, (float)var1.getBlue() / 255.0F, var4),
         MathHelper.lerp((float)var0.getAlpha() / 255.0F, (float)var1.getAlpha() / 255.0F, var4)
      );
   }

   public static int interpolateInt(int var0, int var1, double var2) {
      return interpolateD((double)var0, (double)var1, (double)((float)var2)).intValue();
   }

   public static Double interpolateD(double var0, double var2, double var4) {
      return var0 + (var2 - var0) * var4;
   }

   public static int glColor(int var0) {
      float var1 = (float)(var0 >> 24 & 0xFF) / 255.0F;
      float var2 = (float)(var0 >> 16 & 0xFF) / 255.0F;
      float var3 = (float)(var0 >> 8 & 0xFF) / 255.0F;
      float var4 = (float)(var0 & 0xFF) / 255.0F;
      GL11.glColor4f(var2, var3, var4, var1);
      return var0;
   }

   public static int skyRainbow(int var0, int var1) {
      double var2 = (double)((int)((System.currentTimeMillis() / (long)var0 + (long)var1) % 360L));
      double var4;
      return Color.getHSBColor((var4 = var2 % 360.0) / 360.0 < 0.5 ? -((float)(var4 / 360.0)) : (float)(var4 / 360.0), 0.5F, 1.0F).hashCode();
   }

   public static float[] normalize(Color var0) {
      return new float[]{(float)var0.getRed() / 255.0F, (float)var0.getGreen() / 255.0F, (float)var0.getBlue() / 255.0F, (float)var0.getAlpha() / 255.0F};
   }

   public static float[] normalize(int var0) {
      int[] var1 = unpack(var0);
      return new float[]{(float)var1[0] / 255.0F, (float)var1[1] / 255.0F, (float)var1[2] / 255.0F, (float)var1[3] / 255.0F};
   }

   public static int[] unpack(int var0) {
      return new int[]{var0 >> 16 & 0xFF, var0 >> 8 & 0xFF, var0 & 0xFF, var0 >> 24 & 0xFF};
   }

   public static int fadeBetween(float var0, int var1, int var2, int var3) {
      long var4 = System.currentTimeMillis() + (long)var1;
      double var6 = (Math.sin((double)var4 * 0.001 * (double)var0) + 1.0) / 2.0;
      int var8 = var2 >> 16 & 0xFF;
      int var9 = var2 >> 8 & 0xFF;
      int var10 = var2 & 0xFF;
      int var11 = var3 >> 16 & 0xFF;
      int var12 = var3 >> 8 & 0xFF;
      int var13 = var3 & 0xFF;
      int var14 = (int)((double)var8 + (double)(var11 - var8) * var6);
      int var15 = (int)((double)var9 + (double)(var12 - var9) * var6);
      int var16 = (int)((double)var10 + (double)(var13 - var10) * var6);
      return var14 << 16 | var15 << 8 | var16;
   }

   public static int fadeBetween(int var0, int var1, float var2) {
      var2 = clamp01(var2);
      int var3 = var0 >> 24 & 0xFF;
      int var4 = var0 >> 16 & 0xFF;
      int var5 = var0 >> 8 & 0xFF;
      int var6 = var0 & 0xFF;
      int var7 = var1 >> 24 & 0xFF;
      int var8 = var1 >> 16 & 0xFF;
      int var9 = var1 >> 8 & 0xFF;
      int var10 = var1 & 0xFF;
      int var11 = (int)((float)var3 + (float)(var7 - var3) * var2);
      int var12 = (int)((float)var4 + (float)(var8 - var4) * var2);
      int var13 = (int)((float)var5 + (float)(var9 - var5) * var2);
      int var14 = (int)((float)var6 + (float)(var10 - var6) * var2);
      return (var11 & 0xFF) << 24 | (var12 & 0xFF) << 16 | (var13 & 0xFF) << 8 | var14 & 0xFF;
   }

   private static float clamp01(float var0) {
      if (var0 < 0.0F) {
         return 0.0F;
      } else {
         return var0 > 1.0F ? 1.0F : var0;
      }
   }

   public static float[] rgba(int var0) {
      return new float[]{
         (float)(var0 >> 16 & 0xFF) / 255.0F, (float)(var0 >> 8 & 0xFF) / 255.0F, (float)(var0 & 0xFF) / 255.0F, (float)(var0 >> 24 & 0xFF) / 255.0F
      };
   }

   public static int[] rgbas(int var0) {
      return new int[]{
         (int)((float)(var0 >> 16 & 0xFF) / 255.0F),
         (int)((float)(var0 >> 8 & 0xFF) / 255.0F),
         (int)((float)(var0 & 0xFF) / 255.0F),
         (int)((float)(var0 >> 24 & 0xFF) / 255.0F)
      };
   }

   public static int red(int var0) {
      return var0 >> 16 & 0xFF;
   }

   public static int green(int var0) {
      return var0 >> 8 & 0xFF;
   }

   public static int blue(int var0) {
      return var0 & 0xFF;
   }

   public static int alpha(int var0) {
      return var0 >> 24 & 0xFF;
   }

   public static float redf(int var0) {
      return (float)red(var0) / 255.0F;
   }

   public static float greenf(int var0) {
      return (float)green(var0) / 255.0F;
   }

   public static float bluef(int var0) {
      return (float)blue(var0) / 255.0F;
   }

   public static float alphaf(int var0) {
      return (float)alpha(var0) / 255.0F;
   }

   public static int[] getRGBA(int var0) {
      return new int[]{red(var0), green(var0), blue(var0), alpha(var0)};
   }

   public static int[] getRGB(int var0) {
      return new int[]{red(var0), green(var0), blue(var0)};
   }

   public static float[] getRGBAf(int var0) {
      return new float[]{redf(var0), greenf(var0), bluef(var0), alphaf(var0)};
   }

   public static float[] getRGBf(int var0) {
      return new float[]{redf(var0), greenf(var0), bluef(var0)};
   }

   public static int getColor(float var0, float var1, float var2, float var3) {
      return getColor(Math.round(var0 * 255.0F), Math.round(var1 * 255.0F), Math.round(var2 * 255.0F), Math.round(var3 * 255.0F));
   }

   public static int getColor(int var0, int var1, int var2, float var3) {
      return getColor(var0, var1, var2, Math.round(var3 * 255.0F));
   }

   public static int getColor(float var0, float var1, float var2) {
      return getColor(var0, var1, var2, 1.0F);
   }

   public static int getColor(int var0, int var1) {
      return getColor(var0, var0, var0, var1);
   }

   public static int getColor(int var0, float var1) {
      return getColor(var0, Math.round(var1 * 255.0F));
   }

   public static int getColor(int var0) {
      return getColor(var0, var0, var0);
   }

   public static int replAlpha(int var0, int var1) {
      return getColorRaw(red(var0), green(var0), blue(var0), var1);
   }

   public static int replAlpha(int var0, float var1) {
      return getColorRaw(red(var0), green(var0), blue(var0), Math.round(var1 * 255.0F));
   }

   public static int multAlpha(int var0, float var1) {
      return getColorRaw(red(var0), green(var0), blue(var0), Math.round((float)alpha(var0) * var1));
   }

   public static int toGray(int var0, float var1) {
      int var2 = red(var0);
      int var3 = green(var0);
      int var4 = blue(var0);
      int var5 = alpha(var0);
      short var6 = 128;
      var2 = Math.round((float)var2 + (float)(var6 - var2) * var1);
      var3 = Math.round((float)var3 + (float)(var6 - var3) * var1);
      var4 = Math.round((float)var4 + (float)(var6 - var4) * var1);
      float var7 = var1 / 2.0F;
      var2 = Math.round((float)var2 * var7);
      var3 = Math.round((float)var3 * var7);
      var4 = Math.round((float)var4 * var7);
      return getColorRaw(var2, var3, var4, var5);
   }

   public static int multDark(int var0, float var1) {
      return getColorRaw(Math.round((float)red(var0) * var1), Math.round((float)green(var0) * var1), Math.round((float)blue(var0) * var1), alpha(var0));
   }

   public static int multBright(int var0, float var1) {
      return getColorRaw(
         Math.min(255, Math.round((float)red(var0) / var1)),
         Math.min(255, Math.round((float)green(var0) / var1)),
         Math.min(255, Math.round((float)blue(var0) / var1)),
         alpha(var0)
      );
   }

   public static int overCol(int var0, int var1, float var2) {
      float var3 = MathHelper.clamp(var2, 0.0F, 1.0F);
      return getColorRaw(
         NumberLerp.lerp(red(var0), red(var1), (double)var3),
         NumberLerp.lerp(green(var0), green(var1), (double)var3),
         NumberLerp.lerp(blue(var0), blue(var1), (double)var3),
         NumberLerp.lerp(alpha(var0), alpha(var1), (double)var3)
      );
   }

   public static int overCol(int var0, int var1) {
      return overCol(var0, var1, 0.5F);
   }

   public static int[] genGradientForText(int var0, int var1, int var2) {
      int[] var3 = new int[var2];

      for (int var4 = 0; var4 < var2; var4++) {
         float var5 = (float)var4 / (float)(var2 - 1);
         var3[var4] = overCol(var0, var1, var5);
      }

      return var3;
   }

   public static int interpolate(int var0, int var1, double var2) {
      var2 = (double)((float)MathHelper.clamp(var2, 0.0, 1.0));
      return getColorRaw(
         NumberLerp.lerp(red(var0), red(var1), var2),
         NumberLerp.lerp(green(var0), green(var1), var2),
         NumberLerp.lerp(blue(var0), blue(var1), var2),
         NumberLerp.lerp(alpha(var0), alpha(var1), var2)
      );
   }

   public static int rainbow(int var0, int var1, float var2, float var3, float var4) {
      int var5 = (int)((System.currentTimeMillis() / (long)var0 + (long)var1) % 360L);
      float var6 = (float)var5 / 360.0F;
      int var7 = Color.HSBtoRGB(var6, var2, var3);
      return getColor(red(var7), green(var7), blue(var7), Math.round(var4 * 255.0F));
   }

   public static int fade(int var0, int var1, int var2, int var3) {
      int var4 = (int)((System.currentTimeMillis() / (long)var0 + (long)var1) % 360L);
      var4 = var4 >= 180 ? 360 - var4 : var4;
      return overCol(var2, var3, (float)var4 / 180.0F);
   }

   public static int fade(int var0) {
      return fade(10, var0, getClientColor1(var0), multBright(getClientColor1(var0), 0.75F));
   }

   public static int getClientColor1(int var0) {
      return HudModule.getVisualsColor();
   }

   public static int getRectColor(float var0) {
      return replAlpha(ThemeColors.getBackgroundColor(), var0 * HudModule.getAlpha());
   }

   public static int getClientColor(int var0) {
      return HudModule.getHudColor();
   }

   public static int gradient(int var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      double var7 = (double)((System.currentTimeMillis() + (long)var5 * 50L) % (long)var6);
      float var9 = (float)(var7 / (double)var6);
      int var10;
      int var11;
      float var12;
      if (var9 < 0.2F) {
         var10 = var0;
         var11 = var1;
         var12 = var9 / 0.2F;
      } else if (var9 < 0.4F) {
         var10 = var1;
         var11 = var2;
         var12 = (var9 - 0.2F) / 0.2F;
      } else if (var9 < 0.6F) {
         var10 = var2;
         var11 = var3;
         var12 = (var9 - 0.4F) / 0.2F;
      } else if (var9 < 0.8F) {
         var10 = var3;
         var11 = var4;
         var12 = (var9 - 0.6F) / 0.2F;
      } else {
         var10 = var4;
         var11 = var0;
         var12 = (var9 - 0.8F) / 0.2F;
      }

      return getHSBColor(var10, var11, var12);
   }

   private static int getHSBColor(int var0, int var1, float var2) {
      float[] var3 = Color.RGBtoHSB(var0 >> 16 & 0xFF, var0 >> 8 & 0xFF, var0 & 0xFF, null);
      float[] var4 = Color.RGBtoHSB(var1 >> 16 & 0xFF, var1 >> 8 & 0xFF, var1 & 0xFF, null);
      float var5 = (float)(1.0 - Math.cos((double)var2 * Math.PI)) / 2.0F;
      float var6 = interpolateFloat(var3[0], var4[0], var5);
      float var7 = interpolateFloat(var3[1], var4[1], var5);
      float var8 = interpolateFloat(var3[2], var4[2], var5);
      return Color.HSBtoRGB(var6, var7, var8);
   }

   private static float interpolateFloat(float var0, float var1, float var2) {
      if ((double)Math.abs(var1 - var0) > 0.5) {
         if (var1 > var0) {
            var0++;
         } else {
            var1++;
         }
      }

      float var3 = var0 + (var1 - var0) * var2;
      return var3 > 1.0F ? var3 - 1.0F : var3;
   }

   private static int interpolateChannel(int var0, int var1, float var2) {
      return (int)((float)var0 + (float)(var1 - var0) * var2);
   }

   public static int getColorRectMain(float var0) {
      return replAlpha(getClientColor(1), var0);
   }

   public static int gradient(int var0, int var1, int var2, int var3, int var4) {
      float var5 = ((float)System.currentTimeMillis() / (float)var4 + (float)var3) % 360.0F / 360.0F;
      int var6;
      if (var5 < 0.5F) {
         var6 = interpolate(var0, var1, (double)(var5 * 2.0F));
      } else {
         var6 = interpolate(var1, var2, (double)((var5 - 0.5F) * 2.0F));
      }

      float[] var7 = rgba(var6);
      float[] var8 = Color.RGBtoHSB((int)(var7[0] * 255.0F), (int)(var7[1] * 255.0F), (int)(var7[2] * 255.0F), null);
      var8[1] *= 1.5F;
      var8[1] = Math.min(var8[1], 1.0F);
      return Color.HSBtoRGB(var8[0], var8[1], var8[2]);
   }

   public static int gradient(int var0, int var1, int var2, int var3) {
      int var4 = (int)((System.currentTimeMillis() / (long)var3 + (long)var2) % 360L);
      var4 = (var4 > 180 ? 360 - var4 : var4) + 180;
      int var5 = interpolate(var0, var1, (double)MathHelper.clamp((float)var4 / 180.0F - 1.0F, 0.0F, 1.0F));
      float[] var6 = rgba(var5);
      float[] var7 = Color.RGBtoHSB((int)(var6[0] * 255.0F), (int)(var6[1] * 255.0F), (int)(var6[2] * 255.0F), null);
      var7[1] *= 1.5F;
      var7[1] = Math.min(var7[1], 1.0F);
      return Color.HSBtoRGB(var7[0], var7[1], var7[2]);
   }

   public static int getColor(int var0, int var1, int var2, int var3) {
      ColorUtils.iiliilliliilliliilliliillilliililliililiililli var4 = new ColorUtils.iiliilliliilliliilliliillilliililliililiililli(
         var0, var1, var2, var3
      );
      ColorUtils.MoluchClient var5 = colorCache.computeIfAbsent(
         var4,
         var4x -> {
            ColorUtils.MoluchClient var5x = new ColorUtils.MoluchClient(
               var4x, computeColor(var0, var1, var2, var3), 60000L
            );
            cleanupQueue.offer(var5x);
            return var5x;
         }
      );
      return var5.getColor();
   }

   public static int getColorRaw(int var0, int var1, int var2, int var3) {
      return MathHelper.clamp(var3, 0, 255) << 24
         | MathHelper.clamp(var0, 0, 255) << 16
         | MathHelper.clamp(var1, 0, 255) << 8
         | MathHelper.clamp(var2, 0, 255);
   }

   public static int getColorRaw(float var0, float var1, float var2, float var3) {
      return MathHelper.clamp(Math.round(var3), 0, 255) << 24
         | MathHelper.clamp(Math.round(var0), 0, 255) << 16
         | MathHelper.clamp(Math.round(var1), 0, 255) << 8
         | MathHelper.clamp(Math.round(var2), 0, 255);
   }

   public static int getColor(int var0, int var1, int var2) {
      return getColor(var0, var1, var2, 255);
   }

   private static int computeColor(int var0, int var1, int var2, int var3) {
      return MathHelper.clamp(var3, 0, 255) << 24
         | MathHelper.clamp(var0, 0, 255) << 16
         | MathHelper.clamp(var1, 0, 255) << 8
         | MathHelper.clamp(var2, 0, 255);
   }

   private static String generateKey(int var0, int var1, int var2, int var3) {
      return var0 + "," + var1 + "," + var2 + "," + var3;
   }

   public static void shutdownCacheCleaner() {
      cacheCleaner.shutdown();
   }

      private ColorUtils() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   static {
      cacheCleaner.scheduleWithFixedDelay(() -> {
         for (ColorUtils.MoluchClient var0 = cleanupQueue.poll(); var0 != null; var0 = cleanupQueue.poll()) {
            if (var0.isExpired()) {
               colorCache.remove(var0.getKey());
            }
         }
      }, 0L, 1L, TimeUnit.SECONDS);
   }

   @Environment(EnvType.CLIENT)
   static class iiliilliliilliliilliliillilliililliililiililli {
      final int red;
      final int green;
      final int blue;
      final int alpha;

            public int getRed() {
         return this.red;
      }

            public int getGreen() {
         return this.green;
      }

            public int getBlue() {
         return this.blue;
      }

            public int getAlpha() {
         return this.alpha;
      }

            public iiliilliliilliliilliliillilliililliililiililli(int var1, int var2, int var3, int var4) {
         this.red = var1;
         this.green = var2;
         this.blue = var3;
         this.alpha = var4;
      }

            @Override
      public boolean equals(Object var1) {
         if (var1 == this) {
            return true;
         } else if (!(var1 instanceof ColorUtils.iiliilliliilliliilliliillilliililliililiililli var2)) {
            return false;
         } else if (!var2.canEqual(this)) {
            return false;
         } else if (this.getRed() != var2.getRed()) {
            return false;
         } else if (this.getGreen() != var2.getGreen()) {
            return false;
         } else {
            return this.getBlue() != var2.getBlue() ? false : this.getAlpha() == var2.getAlpha();
         }
      }

            protected boolean canEqual(Object var1) {
         return var1 instanceof ColorUtils.iiliilliliilliliilliliillilliililliililiililli;
      }

            @Override
      public int hashCode() {
         byte var1 = 59;
         int var2 = 1;
         var2 = var2 * 59 + this.getRed();
         var2 = var2 * 59 + this.getGreen();
         var2 = var2 * 59 + this.getBlue();
         return var2 * 59 + this.getAlpha();
      }
   }

   @Environment(EnvType.CLIENT)
   static class MoluchClient implements Delayed {
      private final ColorUtils.iiliilliliilliliilliliillilliililliililiililli key;
      private final int color;
      private final long expirationTime;

      MoluchClient(ColorUtils.iiliilliliilliliilliliillilliililliililiililli var1, int var2, long var3) {
         this.key = var1;
         this.color = var2;
         this.expirationTime = System.currentTimeMillis() + var3;
      }

      @Override
      public long getDelay(TimeUnit var1) {
         long var2 = this.expirationTime - System.currentTimeMillis();
         return var1.convert(var2, TimeUnit.MILLISECONDS);
      }

      public int compareTo(Delayed var1) {
         return var1 instanceof ColorUtils.MoluchClient
            ? Long.compare(this.expirationTime, ((ColorUtils.MoluchClient)var1).expirationTime)
            : 0;
      }

      public boolean isExpired() {
         return System.currentTimeMillis() > this.expirationTime;
      }

            public ColorUtils.iiliilliliilliliilliliillilliililliililiililli getKey() {
         return this.key;
      }

            public int getColor() {
         return this.color;
      }

            public long getExpirationTime() {
         return this.expirationTime;
      }
   }
}
