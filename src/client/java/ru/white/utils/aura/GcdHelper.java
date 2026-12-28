package ru.white.utils.aura;

import ru.white.utils.MinecraftAccessor;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class GcdHelper implements MinecraftAccessor {
   public static float getSensitivity(float var0) {
      return getDeltaMouse(var0) * getGCDValue();
   }

   public static float getGCDValue() {
      return (float)((double)getGCD() * 0.15);
   }

   public static float getGCD() {
      float var0;
      return (var0 = (float)((Double)mc.options.getMouseSensitivity().getValue() * 0.6 + 0.2)) * var0 * var0 * 8.0F;
   }

   public static float getDeltaMouse(float var0) {
      return (float)Math.round(var0 / getGCDValue());
   }

   public static float applyGCD(float var0, float var1) {
      float var2 = ((Double)mc.options.getMouseSensitivity().getValue()).floatValue();
      float var3 = var2 * 0.6F + 0.2F;
      float var4 = var3 * var3 * var3 * 8.0F;
      float var5 = var0 - var1;
      float var6 = (float)Math.round(var5 / (var4 * 0.15F)) * var4 * 0.15F;
      return var1 + var6;
   }
}
