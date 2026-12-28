package ru.white.utils.animation;

import ru.white.MoluchClient;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class AnimationState {
   private static final Map<String, AnimationState.MoluchClient> STATES = new HashMap<>();
   private static final Deque<Float> STACK = new ArrayDeque<>();
   private static float current = 1.0F;
   private static final float APPEAR_TIME = 0.1F;
   private static final float DISAPPEAR_TIME = 0.1F;

   private AnimationState() {
   }

   public static float progress(String var0, boolean var1) {
      AnimationState.MoluchClient var2 = STATES.computeIfAbsent(
         var0, var0x -> new AnimationState.MoluchClient()
      );
      if (!var2.started || var2.enabled != var1) {
         var2.started = true;
         var2.enabled = var1;
         var2.anim.run(var1 ? 1.0 : 0.0, var1 ? 0.1F : 0.1F, EasingFunctions.LINEAR);
      }

      var2.anim.update();
      return Math.max(0.0F, Math.min(1.0F, var2.anim.get()));
   }

   public static float raw(String var0) {
      AnimationState.MoluchClient var1 = STATES.get(var0);
      return var1 == null ? 0.0F : var1.anim.get();
   }

   public static void begin(float var0) {
      STACK.push(current);
      current = Math.max(0.0F, Math.min(1.0F, var0));
   }

   public static void end() {
      current = STACK.isEmpty() ? 1.0F : STACK.pop();
   }

   public static float alpha() {
      return current;
   }

   @Environment(EnvType.CLIENT)
   static final class MoluchClient {
      final Animator anim = new Animator();
      boolean started;
      boolean enabled;
   }
}

