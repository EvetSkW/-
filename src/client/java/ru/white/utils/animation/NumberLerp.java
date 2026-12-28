package ru.white.utils.animation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class NumberLerp {
   @SuppressWarnings("unchecked")
   public static <T extends Number> T lerp(T var0, T var1, double var2) {
      double var4 = var0.doubleValue();
      double var6 = var1.doubleValue();
      double var8 = var4 + var2 * (var6 - var4);
      if (var0 instanceof Integer) {
         return (T)(Number)(int)Math.round(var8);
      } else if (var0 instanceof Double) {
         return (T)(Number)var8;
      } else if (var0 instanceof Float) {
         return (T)(Number)(float)var8;
      } else if (var0 instanceof Long) {
         return (T)(Number)Math.round(var8);
      } else if (var0 instanceof Short) {
         return (T)(Number)(short)((int)Math.round(var8));
      } else if (var0 instanceof Byte) {
         return (T)(Number)(byte)((int)Math.round(var8));
      } else {
         throw new IllegalArgumentException("Unsupported type: " + var0.getClass().getSimpleName());
      }
   }
}
