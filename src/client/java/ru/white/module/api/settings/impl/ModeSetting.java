package ru.white.module.api.settings.impl;

import ru.white.module.api.Module;
import ru.white.module.api.settings.Setting;
import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.EaseOutQuad;
import ru.white.utils.math.EncodingRepairer;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ModeSetting extends Setting<String> {
   public List<String> values;
   private String cachedValue;
   public AnimationEasing animation = new EaseOutQuad(300, 1.0);
   public AnimationEasing animation2 = new EaseOutQuad(300, 1.0);
   public AnimationEasing animation3 = new EaseOutQuad(300, 1.0);
   public boolean opened;

   public ModeSetting(Module var1, String var2, String... var3) {
      super(var1, var2, var3[0]);
      this.values = Arrays.stream(var3).map(EncodingRepairer::repair).toList();
      this.set(this.values.get(0));
      this.cachedValue = var3[0];
   }

   public int getIndex() {
      int var1 = 0;

      for (String var3 : this.values) {
         if (var3.equalsIgnoreCase(this.getValue())) {
            return var1;
         }

         var1++;
      }

      return 0;
   }

   public boolean is(String var1) {
      return this.getValue().equalsIgnoreCase(EncodingRepairer.repair(var1)) && this.getVisible().get();
   }

   public ModeSetting set(String var1) {
      ModeSetting var2 = (ModeSetting)super.set(var1);
      this.cachedValue = (String)super.getValue();
      return var2;
   }

   public ModeSetting setVisible(Supplier<Boolean> var1) {
      return (ModeSetting)super.setVisible(var1);
   }

   public ModeSetting onAction(Runnable var1) {
      return (ModeSetting)super.onAction(() -> {
         var1.run();
         this.cachedValue = (String)super.getValue();
      });
   }

   public ModeSetting onSetVisible(Runnable var1) {
      return (ModeSetting)super.onSetVisible(var1);
   }

   public String getValue() {
      if (this.cachedValue == null) {
         this.cachedValue = (String)super.getValue();
      }

      return EncodingRepairer.repair(this.cachedValue);
   }
}
