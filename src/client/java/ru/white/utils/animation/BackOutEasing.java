package ru.white.utils.animation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class BackOutEasing extends AnimationEasing {
   public BackOutEasing(int var1, double var2) {
      super(var1, var2);
   }

   public BackOutEasing(int var1, double var2, EasingDirection var4) {
      super(var1, var2, var4);
   }

   @Override
   protected double getEquation(double var1) {
      double var3 = var1 / (double)this.duration;
      return 1.0 + 2.70158 * Math.pow(var3 - 1.0, 3.0) + 1.70158 * Math.pow(var3 - 1.0, 2.0);
   }
}
