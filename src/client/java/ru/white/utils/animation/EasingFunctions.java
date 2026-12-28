package ru.white.utils.animation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class EasingFunctions {
   public static final double c1 = 1.70158;
   public static final double c2 = 2.5949095;
   public static final double c3 = 2.70158;
   public static final double c4 = Math.PI * 2.0 / 3.0;
   public static final double c5 = Math.PI * 4.0 / 9.0;
   public static final EasingFunction LINEAR = var0 -> var0;
   public static final EasingFunction QUAD_IN = powIn(2);
   public static final EasingFunction QUAD_OUT = powOut(2);
   public static final EasingFunction QUAD_IN_OUT = powIN_OUT(2.0);
   public static final EasingFunction CUBIC_IN = powIn(3);
   public static final EasingFunction CUBIC_OUT = powOut(3);
   public static final EasingFunction CUBIC_IN_OUT = powIN_OUT(3.0);
   public static final EasingFunction QUART_IN = powIn(4);
   public static final EasingFunction QUART_OUT = powOut(4);
   public static final EasingFunction QUART_IN_OUT = powIN_OUT(4.0);
   public static final EasingFunction QUINT_IN = powIn(5);
   public static final EasingFunction QUINT_OUT = powOut(5);
   public static final EasingFunction QUINT_IN_OUT = powIN_OUT(5.0);
   public static final EasingFunction SINE_IN = var0 -> 1.0 - Math.cos(var0 * Math.PI / 2.0);
   public static final EasingFunction SINE_OUT = var0 -> Math.sin(var0 * Math.PI / 2.0);
   public static final EasingFunction SINE_IN_OUT = var0 -> -(Math.cos(Math.PI * var0) - 1.0) / 2.0;
   public static final EasingFunction CIRC_IN = var0 -> 1.0 - Math.sqrt(1.0 - Math.pow(var0, 2.0));
   public static final EasingFunction CIRC_OUT = var0 -> Math.sqrt(1.0 - Math.pow(var0 - 1.0, 2.0));
   public static final EasingFunction CIRC_IN_OUT = var0 -> var0 < 0.5
         ? (1.0 - Math.sqrt(1.0 - Math.pow(2.0 * var0, 2.0))) / 2.0
         : (Math.sqrt(1.0 - Math.pow(-2.0 * var0 + 2.0, 2.0)) + 1.0) / 2.0;
   public static final EasingFunction ELASTIC_IN = var0 -> var0 != 0.0 && var0 != 1.0
         ? Math.pow(-2.0, 10.0 * var0 - 10.0) * Math.sin((var0 * 10.0 - 10.75) * (Math.PI * 2.0 / 3.0))
         : var0;
   public static final EasingFunction ELASTIC_OUT = var0 -> var0 != 0.0 && var0 != 1.0
         ? Math.pow(2.0, -10.0 * var0) * Math.sin((var0 * 10.0 - 0.75) * (Math.PI * 2.0 / 3.0)) + 1.0
         : var0;
   public static final EasingFunction ELASTIC_IN_OUT = var0 -> {
      if (var0 != 0.0 && var0 != 1.0) {
         return var0 < 0.5
            ? -(Math.pow(2.0, 20.0 * var0 - 10.0) * Math.sin((20.0 * var0 - 11.125) * (Math.PI * 4.0 / 9.0))) / 2.0
            : Math.pow(2.0, -20.0 * var0 + 10.0) * Math.sin((20.0 * var0 - 11.125) * (Math.PI * 4.0 / 9.0)) / 2.0 + 1.0;
      } else {
         return var0;
      }
   };
   public static final EasingFunction EXPO_IN = var0 -> var0 != 0.0 ? Math.pow(2.0, 10.0 * var0 - 10.0) : var0;
   public static final EasingFunction EXPO_OUT = var0 -> var0 != 1.0 ? 1.0 - Math.pow(2.0, -10.0 * var0) : var0;
   public static final EasingFunction EXPO_IN_OUT = var0 -> {
      if (var0 != 0.0 && var0 != 1.0) {
         return var0 < 0.5 ? Math.pow(2.0, 20.0 * var0 - 10.0) / 2.0 : (2.0 - Math.pow(2.0, -20.0 * var0 + 10.0)) / 2.0;
      } else {
         return var0;
      }
   };
   public static final EasingFunction BACK_IN = var0 -> 2.70158 * Math.pow(var0, 3.0) - 1.70158 * Math.pow(var0, 2.0);
   public static final EasingFunction BACK_OUT_SMOOTH = var0 -> 1.0
         + 2.70158 * Math.pow(var0 - 1.0, 3.0)
         + 1.70158 * Math.pow(var0 - 1.0, 2.0);
   public static final EasingFunction BACK_OUT = var0 -> 1.0 + 2.70158 * Math.pow(var0 - 1.0, 3.0) + 1.70158 * Math.pow(var0 - 1.0, 2.0);
   public static final EasingFunction BACK_IN_OUT = var0 -> var0 < 0.5
         ? Math.pow(2.0 * var0, 2.0) * (7.189819 * var0 - 2.5949095) / 2.0
         : (Math.pow(2.0 * var0 - 2.0, 2.0) * (3.5949095 * (var0 * 2.0 - 2.0) + 2.5949095) + 2.0) / 2.0;
   public static final EasingFunction BOUNCE_OUT = var0 -> {
      double var2 = 7.5625;
      double var4 = 2.75;
      if (var0 < 1.0 / var4) {
         return var2 * Math.pow(var0, 2.0);
      } else if (var0 < 2.0 / var4) {
         return var2 * Math.pow(var0 - 1.5 / var4, 2.0) + 0.75;
      } else {
         return var0 < 2.5 / var4 ? var2 * Math.pow(var0 - 2.25 / var4, 2.0) + 0.9375 : var2 * Math.pow(var0 - 2.625 / var4, 2.0) + 0.984375;
      }
   };
   public static final EasingFunction BOUNCE_IN = var0 -> 1.0 - BOUNCE_OUT.ease(1.0 - var0);
   public static final EasingFunction BOUNCE_IN_OUT = var0 -> var0 < 0.5
         ? (1.0 - BOUNCE_OUT.ease(1.0 - 2.0 * var0)) / 2.0
         : (1.0 + BOUNCE_OUT.ease(2.0 * var0 - 1.0)) / 2.0;

   public static EasingFunction powIn(double var0) {
      return var2 -> Math.pow(var2, var0);
   }

   public static EasingFunction powIn(int var0) {
      return powIn((double)var0);
   }

   public static EasingFunction powOut(double var0) {
      return var2 -> 1.0 - Math.pow(1.0 - var2, var0);
   }

   public static EasingFunction powOut(int var0) {
      return powOut((double)var0);
   }

   public static EasingFunction powIN_OUT(double var0) {
      return var2 -> var2 < 0.5 ? Math.pow(2.0, var0 - 1.0) * Math.pow(var2, var0) : 1.0 - Math.pow(-2.0 * var2 + 2.0, var0) / 2.0;
   }

      private EasingFunctions() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
