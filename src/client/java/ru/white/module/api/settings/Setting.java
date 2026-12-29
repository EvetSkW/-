package ru.white.module.api.settings;

import ru.white.module.api.Module;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EaseOutQuad;
import ru.white.utils.math.EncodingRepairer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Vector2f;

@Environment(EnvType.CLIENT)
public class Setting<Value> implements SettingVisibility, MinecraftAccessor {
   private Runnable onAction;
   private Runnable onSetVisible;
   private Value value;
   private Value defaultValue;
   public final String name;
   private Supplier<Boolean> visible = () -> true;
   private Module parent;
   private final Animator animation = new Animator();
   private final AnimationEasing animation1 = new EaseOutQuad(300, 1.0);

   public Setting(String var1, Value var2) {
      this.name = EncodingRepairer.repair(var1);
      this.value = (Value)var2;
      this.defaultValue = this.copyValue((Value)var2);
   }

   public Setting(Module var1, String var2, Value var3) {
      this.parent = var1;
      this.name = EncodingRepairer.repair(var2);
      this.value = (Value)var3;
      this.defaultValue = this.copyValue((Value)var3);
      var1.getSettings().add(this);
   }

   public Setting<?> set(Value var1) {
      this.value = (Value)var1;
      if (mc.level != null && mc.player != null && this.onAction != null) {
         this.onAction.run();
      }

      return this;
   }

   public void reset() {
      this.set(this.copyValue(this.defaultValue));
   }

   protected final void captureDefault() {
      this.defaultValue = this.copyValue(this.value);
   }

   private Value copyValue(Value var1) {
      if (var1 instanceof ArrayList var8) {
         return (Value)(new ArrayList(var8));
      } else if (var1 instanceof Map var7) {
         return (Value)(new HashMap(var7));
      } else if (var1 instanceof float[][] var6) {
         float[][] var9 = new float[var6.length][];

         for (int var10 = 0; var10 < var6.length; var10++) {
            var9[var10] = (float[])var6[var10].clone();
         }

         return (Value)var9;
      } else if (!(var1 instanceof boolean[][] var2)) {
         return (Value)(var1 instanceof Vector2f var5 ? new Vector2f(var5) : var1);
      } else {
         boolean[][] var3 = new boolean[var2.length][];

         for (int var4 = 0; var4 < var2.length; var4++) {
            var3[var4] = (boolean[])var2[var4].clone();
         }

         return (Value)var3;
      }
   }

   @Override
   public Setting<?> setVisible(Supplier<Boolean> var1) {
      this.visible = var1;
      if (mc.level != null && mc.player != null && this.onSetVisible != null) {
         this.onSetVisible.run();
      }

      return this;
   }

   public Setting<?> onAction(Runnable var1) {
      this.onAction = var1;
      return this;
   }

   public Setting<?> onSetVisible(Runnable var1) {
      this.onSetVisible = var1;
      return this;
   }

      public Runnable getOnAction() {
      return this.onAction;
   }

      public Runnable getOnSetVisible() {
      return this.onSetVisible;
   }

      public Value getValue() {
      return this.value;
   }

      public Value getDefaultValue() {
      return this.defaultValue;
   }

      public Supplier<Boolean> getVisible() {
      return this.visible;
   }

      public Module getParent() {
      return this.parent;
   }

      public Animator getAnimation() {
      return this.animation;
   }

      public AnimationEasing getAnimation1() {
      return this.animation1;
   }

      public String getName() {
      return this.name;
   }
}
