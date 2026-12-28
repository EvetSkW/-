package ru.white.utils.math;

import ru.white.utils.MinecraftAccessor;
import ru.white.utils.animation.NumberLerp;

import java.security.SecureRandom;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class RenderMathUtils implements MinecraftAccessor {
   private static final double[] TRIG_TABLE = new double[65536];
   private static float[] lastSmoothRandom;
   private static float[] lastSmoothTarget;
   private static long lastSmoothTime = 0L;
   public static double PI2 = Math.PI * 2;
   private static final Random RANDOM = new Random();
   public static final Matrix4f lastProjMat = new Matrix4f();
   public static final Matrix4f lastModMat = new Matrix4f();
   public static final Matrix4f lastWorldSpaceMatrix = new Matrix4f();

   public static int floorNearestMulN(int var0, int var1) {
      return var1 * (int)Math.floor((double)var0 / (double)var1);
   }

   public static double deltaTime() {
      return mc.getCurrentFps() > 0 ? 1.0 / (double)mc.getCurrentFps() : 1.0;
   }

   public static float invertScaleValue(float var0, float var1, float var2, float var3, float var4) {
      if (var2 - var1 == 0.0F) {
         throw new IllegalArgumentException("Диапазон входных значений не может быть равен нулю.");
      } else {
         float var5 = (var2 - var0) / (var2 - var1) * (var4 - var3) + var3;
         return Math.max(var3, Math.min(var4, var5));
      }
   }

   public static float smoothRandom(float var0, float var1, float var2) {
      if (lastSmoothRandom == null) {
         lastSmoothRandom = new float[]{(var0 + var1) / 2.0F};
         lastSmoothTarget = new float[]{randomValue(var0, var1)};
      }

      long var3 = System.currentTimeMillis();
      if ((double)(var3 - lastSmoothTime) > 250.0 + Math.random() * 300.0) {
         lastSmoothTarget[0] = randomValue(var0, var1);
         lastSmoothTime = var3;
      }

      lastSmoothRandom[0] = lastSmoothRandom[0] + (lastSmoothTarget[0] - lastSmoothRandom[0]) * var2;
      return lastSmoothRandom[0];
   }

   public static Vec3d cosSin(int var0, int var1, double var2) {
      int var4 = Math.min(var0, var1);
      float var5 = (float)(Math.cos((double)var4 * PI2 / (double)var1) * var2);
      float var6 = (float)(-Math.sin((double)var4 * PI2 / (double)var1) * var2);
      return new Vec3d((double)var5, 0.0, (double)var6);
   }

   public static float wrapLerp(float var0, float var1, float var2) {
      return var1 + var0 * MathHelper.wrapDegrees(var2 - var1);
   }

   public static double easeInOutQuadWave(double var0) {
      var0 = (var0 > 0.5 ? 1.0 - var0 : var0) * 2.0;
      var0 = var0 < 0.5 ? 2.0 * var0 * var0 : 1.0 - Math.pow(-2.0 * var0 + 2.0, 2.0) / 2.0;
      return var0 > 1.0 ? 1.0 : (var0 < 0.0 ? 0.0 : var0);
   }

   public static float wrapAngleTo180_float(float var0) {
      if ((var0 = var0 % 360.0F) >= 180.0F) {
         var0 -= 360.0F;
      }

      if (var0 < -180.0F) {
         var0 += 360.0F;
      }

      return var0;
   }

   public static double sin(double var0) {
      int var2 = (int)(var0 * 10430.378350470453) & 65535;
      return TRIG_TABLE[var2];
   }

   public static double cos(double var0) {
      int var2 = (int)(var0 * 10430.378350470453 + 16384.0) & 65535;
      return TRIG_TABLE[var2];
   }

   public static float random1(float var0, float var1) {
      return (float)(Math.random() * (double)(var1 - var0) + (double)var0);
   }

   public static float random(double var0, double var2) {
      return (float)(var0 + (var2 - var0) * Math.random());
   }

   public static float randomSin(double var0, double var2, double var4) {
      return (float)(Math.sin((double)System.currentTimeMillis() / var4) * (double)randomLerp((float)var0, (float)var2));
   }

   public static float randomCos(double var0, double var2, double var4) {
      return (float)(Math.cos((double)System.currentTimeMillis() / var4) * (double)randomLerp((float)var0, (float)var2));
   }

   public static float randomGaussian(double var0, double var2) {
      double var4 = (var0 + var2) * 0.5;
      double var6 = (var2 - var0) / 6.0;
      double var8 = var4 + RANDOM.nextGaussian() * var6;
      return (float)Math.max(var0, Math.min(var2, var8));
   }

   public static float randomGaussianSmooth(double var0, double var2, double var4) {
      double var6 = (var0 + var2) * 0.5;
      double var8 = (var2 - var0) / 6.0;
      double var10 = RANDOM.nextGaussian() * var8;
      double var12 = Math.sin((double)System.currentTimeMillis() / var4);
      double var14 = var6 + var10 * var12;
      return (float)Math.max(var0, Math.min(var2, var14));
   }

   public static double lerp(double var0, double var2, double var4) {
      return var2 + var0 * (var4 - var2);
   }

   public static float lerp(float var0, float var1, float var2) {
      return var1 + var0 * (var2 - var1);
   }

   public static float fast(float var0, float var1, float var2) {
      return (1.0F - MathHelper.clamp((float)(deltaTime() * (double)var2), 0.0F, 1.0F)) * var0
         + MathHelper.clamp((float)(deltaTime() * (double)var2), 0.0F, 1.0F) * var1;
   }

   public static double clamps(double var0, double var2, double var4) {
      return Math.max(var0, Math.min(var2, var4));
   }

   public static float randomLerp(float var0, float var1) {
      return NumberLerp.lerp(var1, var0, (double)new SecureRandom().nextFloat());
   }

   public static double getRandomNumberBetween(double var0, double var2) {
      return Math.random() * (var2 - var0) + var0;
   }

   public static float interpolate(double var0, double var2, double var4) {
      return (float)(var0 + (var2 - var0) * var4);
   }

   public static Vec3d interpolate(Vec3d var0, Vec3d var1) {
      return new Vec3d(
         interpolate(var0.x, var1.x), interpolate(var0.y, var1.y), interpolate(var0.z, var1.z)
      );
   }

   public static double interpolate(double var0, double var2) {
      return lerp((double)mc.getRenderTickCounter().getTickProgress(false), var0, var2);
   }

   public static double clamp(double var0, double var2, double var4) {
      return Math.max(var2, Math.min(var4, var0));
   }

   public static float clamp(float var0, float var1, float var2) {
      if (var0 < var1) {
         return var1;
      } else {
         return var0 > var2 ? var2 : var0;
      }
   }

   public static int randomInt(int var0, int var1) {
      return var0 + (int)(Math.random() * (double)(var1 - var0 + 1));
   }

   public static double randomValue(double var0, double var2) {
      validateRange(var0, var2);
      return var0 + ThreadLocalRandom.current().nextDouble() * (var2 - var0);
   }

   public static float randomValue(float var0, float var1) {
      validateRange((double)var0, (double)var1);
      return var0 + ThreadLocalRandom.current().nextFloat() * (var1 - var0);
   }

   private static void validateRange(double var0, double var2) {
      if (var2 < var0) {
         throw new IllegalArgumentException("max не может быть меньше min.");
      }
   }

   public static float textScrolling(float var0) {
      short var1 = 6000;
      return (float)MathHelper.clamp((double)(System.currentTimeMillis() % (long)var1) * Math.PI / (double)var1, 0.0, 1.0) * var0;
   }

   public static int clampMin(int var0, int var1) {
      return var0 < var1 ? var1 : var0;
   }

   public static float clampMin(float var0, float var1) {
      return var0 < var1 ? var1 : var0;
   }

   public static double clampMin(double var0, double var2) {
      return var0 < var2 ? var2 : var0;
   }

   public static boolean isInRegion(int var0, int var1, float var2, float var3, float var4, float var5) {
      return (float)var0 >= var2 && (float)var1 >= var3 && (float)var0 <= var2 + var4 && (float)var1 <= var3 + var5;
   }

   public static boolean isHovered(float var0, float var1, float var2, float var3, float var4, float var5) {
      return var0 > var2 && var0 < var2 + var4 && var1 > var3 && var1 < var3 + var5;
   }

   public static float step(float var0, float var1) {
      return (float)Math.round(var0 / var1) * var1;
   }

   public static double round(double var0, int var2) {
      double var3 = Math.pow(10.0, (double)var2);
      return (double)Math.round(var0 * var3) / var3;
   }

   public static float round(float var0, int var1) {
      float var2 = (float)Math.pow(10.0, (double)var1);
      return (float)Math.round(var0 * var2) / var2;
   }

   public static float round(float var0, float var1) {
      return (float)Math.round(var0 / var1) * var1;
   }

   public static double getScaleFactor() {
      return (double)mc.getWindow().getScaleFactor();
   }

      private RenderMathUtils() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   static {
      for (int var0 = 0; var0 < 65536; var0++) {
         TRIG_TABLE[var0] = Math.sin((double)var0 * (Math.PI * 2) / 65536.0);
      }
   }
}
