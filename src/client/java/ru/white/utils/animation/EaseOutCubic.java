package ru.white.utils.animation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class EaseOutCubic extends AnimationEasing {
   public EaseOutCubic(int var1, double var2) {
      super(var1, var2);
   }

   public EaseOutCubic(int var1, double var2, EasingDirection var4) {
      super(var1, var2, var4);
   }

   @Override
   protected double getEquation(double var1) {
      double var3 = var1 / (double)this.duration;
      return 1.0 - Math.pow(1.0 - var3, 3.0);
   }
}
