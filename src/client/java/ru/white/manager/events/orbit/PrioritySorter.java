package ru.white.manager.events.orbit;

import ru.white.manager.events.orbit.listeners.LambdaListener;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class PrioritySorter {
   private static final int MIN_BINARY_SEARCH_THRESHOLD = 8;

   public static LambdaListener remove(List<LambdaListener> var0, LambdaListener var1) {
      int var2 = var1.getPriority();

      for (int var3 = 0; var3 < var0.size(); var3++) {
         LambdaListener var4 = (LambdaListener)var0.get(var3);
         if (var4 == var1) {
            return (LambdaListener)var0.remove(var3);
         }

         if (var4.getPriority() < var2) {
            break;
         }
      }

      return null;
   }

   public static boolean contains(List<LambdaListener> var0, LambdaListener var1) {
      int var2 = var1.getPriority();

      for (LambdaListener var4 : var0) {
         if (var4 == var1) {
            return true;
         }

         if (var4.getPriority() < var2) {
            break;
         }
      }

      return false;
   }

   public static void insert(List<LambdaListener> var0, LambdaListener var1) {
      int var2 = var0.size() < 8 ? linearSearch(var0, var1) : binarySearch(var0, var1);
      var0.add(var2, var1);
   }

   private static int linearSearch(List<LambdaListener> var0, LambdaListener var1) {
      int var2 = var0.size();

      for (int var3 = 0; var3 < var2; var3++) {
         if (var1.getPriority() > ((LambdaListener)var0.get(var3)).getPriority()) {
            return var3;
         }
      }

      return var2;
   }

   private static int binarySearch(List<LambdaListener> var0, LambdaListener var1) {
      int var2 = 0;
      int var3 = var0.size() - 1;

      while (var2 <= var3) {
         int var4 = var2 + (var3 - var2) / 2;
         LambdaListener var5 = (LambdaListener)var0.get(var4);
         int var6 = Integer.compare(var1.getPriority(), var5.getPriority());
         if (var6 == 0) {
            return var4;
         }

         if (var6 < 0) {
            var2 = var4 + 1;
         } else {
            var3 = var4 - 1;
         }
      }

      return var2;
   }
}
