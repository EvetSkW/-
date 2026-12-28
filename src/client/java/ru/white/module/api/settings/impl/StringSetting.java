package ru.white.module.api.settings.impl;

import ru.white.module.api.Module;
import ru.white.module.api.settings.Setting;

import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class StringSetting extends Setting<String> {
   private final boolean onlyNumber;
   private String cachedValue;

    public StringSetting(Module var1, String var2) {
       this(var1, var2, "");
    }

    public StringSetting(Module var1, String var2, String var3) {
       super(var1, var2, var3);
       this.onlyNumber = false;
       this.cachedValue = var3;
    }

   public StringSetting(Module var1, String var2, String var3, boolean var4) {
      super(var1, var2, var3);
      this.onlyNumber = var4;
      this.cachedValue = var3;
   }

   public StringSetting set(String var1) {
      StringSetting var2 = (StringSetting)super.set(var1);
      this.cachedValue = (String)super.getValue();
      return var2;
   }

   public StringSetting setVisible(Supplier<Boolean> var1) {
      return (StringSetting)super.setVisible(var1);
   }

   public StringSetting onAction(Runnable var1) {
      return (StringSetting)super.onAction(() -> {
         var1.run();
         this.cachedValue = (String)super.getValue();
      });
   }

   public StringSetting onSetVisible(Runnable var1) {
      return (StringSetting)super.onSetVisible(var1);
   }

   public String getValue() {
      if (this.cachedValue == null) {
         this.cachedValue = (String)super.getValue();
      }

      return this.cachedValue;
   }

      public boolean isOnlyNumber() {
      return this.onlyNumber;
   }

      public String getCachedValue() {
      return this.cachedValue;
   }
}
