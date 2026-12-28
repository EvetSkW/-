package ru.white.module.api.settings.impl;

import ru.white.module.api.Module;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.Setting;

import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class BooleanSetting extends Setting<Boolean> {
   private Boolean cachedValue;

   public BooleanSetting(String var1, Boolean var2) {
      super(var1, var2);
      this.cachedValue = var2;
   }

   public BooleanSetting(Module var1, String var2, Boolean var3) {
      super(var1, var2, var3);
      this.cachedValue = var3;
   }

   public static BooleanSetting of(String var0, Boolean var1) {
      return new BooleanSetting(var0, var1);
   }

   public BooleanSetting setVisible(Supplier<Boolean> var1) {
      return (BooleanSetting)super.setVisible(var1);
   }

   public BooleanSetting set(Boolean var1) {
      BooleanSetting var2 = (BooleanSetting)super.set(var1);
      this.cachedValue = (Boolean)super.getValue() && this.getVisible().get();
      return var2;
   }

   public BooleanSetting onAction(Runnable var1) {
      return (BooleanSetting)super.onAction(() -> {
         var1.run();
         this.cachedValue = (Boolean)super.getValue() && this.getVisible().get();
      });
   }

   public BoolSetting onSetVisible(Runnable var1) {
      return (BoolSetting)super.onSetVisible(var1);
   }

   public Boolean getValue() {
      if (this.cachedValue == null) {
         this.cachedValue = (Boolean)super.getValue();
      }

      return this.cachedValue && this.getVisible().get();
   }
}
