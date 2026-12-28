package ru.white.module.api.settings;

import ru.white.module.api.Module;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class GridSetting extends Setting<boolean[][]> {
   public final int size;

   public GridSetting(Module var1, String var2, int var3) {
      super(var1, var2, new boolean[var3][var3]);
      this.size = var3;
      this.reset();
      this.captureDefault();
   }

   public int center() {
      return this.size / 2;
   }

   public boolean inBounds(int var1, int var2) {
      return var1 >= 0 && var2 >= 0 && var1 < this.size && var2 < this.size;
   }

   public boolean get(int var1, int var2) {
      return this.inBounds(var1, var2) && this.getValue()[var2][var1];
   }

   public void put(int var1, int var2, boolean var3) {
      if (this.inBounds(var1, var2)) {
         this.getValue()[var2][var1] = var3;
      }
   }

   public void clear() {
      for (boolean[] var4 : this.getValue()) {
         Arrays.fill(var4, false);
      }
   }

   public boolean isEmpty() {
      for (boolean[] var4 : this.getValue()) {
         for (boolean var8 : var4) {
            if (var8) {
               return false;
            }
         }
      }

      return true;
   }

   @Override
   public void reset() {
      this.clear();
      int var1 = this.center();
      int var2 = Math.max(1, this.size / 7);
      int var3 = Math.max(2, this.size / 5);

      for (int var4 = var2; var4 < var2 + var3 && var1 + var4 < this.size; var4++) {
         this.put(var1, var1 - var4, true);
         this.put(var1, var1 + var4, true);
         this.put(var1 - var4, var1, true);
         this.put(var1 + var4, var1, true);
      }
   }

   public List<String> toRows() {
      ArrayList var1 = new ArrayList(this.size);

      for (boolean[] var5 : this.getValue()) {
         StringBuilder var6 = new StringBuilder(this.size);

         for (boolean var10 : var5) {
            var6.append((char)(var10 ? '1' : '0'));
         }

         var1.add(var6.toString());
      }

      return var1;
   }

   public void fromRows(List<String> var1) {
      this.clear();

      for (int var2 = 0; var2 < this.size && var2 < var1.size(); var2++) {
         String var3 = (String)var1.get(var2);

         for (int var4 = 0; var4 < this.size && var4 < var3.length(); var4++) {
            this.getValue()[var2][var4] = var3.charAt(var4) == '1';
         }
      }
   }

   public GridSetting setVisible(Supplier<Boolean> var1) {
      return (GridSetting)super.setVisible(var1);
   }
}
