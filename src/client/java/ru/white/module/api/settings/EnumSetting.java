package ru.white.module.api.settings;

import ru.white.module.api.Module;

import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class EnumSetting<T> extends Setting<T> {
   public List<T> values;
   private T cachedValue;

   @SafeVarargs
   public EnumSetting(Module var1, String var2, T... var3) {
      super(var1, var2, (T)var3[0]);
      this.values = List.of((T[])var3);
      this.set((T)var3[0]);
      this.cachedValue = (T)var3[0];
   }

   public int getIndex() {
      int var1 = 0;

      for (Object var3 : this.values) {
         if (var3.equals(this.getValue())) {
            return var1;
         }

         var1++;
      }

      return 0;
   }

   public boolean is(T var1) {
      return this.getValue().equals(var1);
   }

   public EnumSetting<T> set(T var1) {
      EnumSetting var2 = (EnumSetting)super.set(var1);
      this.cachedValue = (T)super.getValue();
      return var2;
   }

      @SuppressWarnings({"unchecked", "rawtypes"})
      public EnumSetting<T> setAsObject(Object var1) {
         EnumSetting var2 = (EnumSetting) super.set((T) var1);
       this.cachedValue = (T)super.getValue();
      return var2;
   }

   public EnumSetting<T> setVisible(Supplier<Boolean> var1) {
      return (EnumSetting<T>)super.setVisible(var1);
   }

   public EnumSetting<T> onAction(Runnable var1) {
      return (EnumSetting<T>)super.onAction(() -> {
         var1.run();
         this.cachedValue = (T)super.getValue();
      });
   }

   public EnumSetting<T> onSetVisible(Runnable var1) {
      return (EnumSetting<T>)super.onSetVisible(var1);
   }

   @Override
   public T getValue() {
      if (this.cachedValue == null) {
         this.cachedValue = (T)super.getValue();
      }

      return this.cachedValue;
   }
}
