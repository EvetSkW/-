package ru.white.manager;

import ru.white.MoluchClient;
import ru.white.utils.animation.Animator;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

@Environment(EnvType.CLIENT)
public class ToastManager {
   private static final List<ToastManager.MoluchClient> entries = new ArrayList<>();

   public static void send(String var0) {
      add(var0, ToastManager.iiliilliliilliliilliliillilliililliililiililli.INFO, null, null, null, 3000L);
   }

   public static void send(String var0, ToastManager.iiliilliliilliliilliliillilliililliililiililli var1) {
      add(var0, var1, null, null, null, 3000L);
   }

   public static void send(String var0, ToastManager.iiliilliliilliliilliliillilliililliililiililli var1, long var2) {
      add(var0, var1, null, null, null, var2);
   }

   public static void send(String var0, ToastManager.iiliilliliilliliilliliillilliililliililiililli var1, String var2) {
      add(var0, var1, var2, null, null, 3000L);
   }

   public static void send(String var0, ToastManager.iiliilliliilliliilliliillilliililliililiililli var1, String var2, long var3) {
      add(var0, var1, var2, null, null, var3);
   }

   public static void send(String var0, ToastManager.iiliilliliilliliilliliillilliililliililiililli var1, Identifier var2) {
      add(var0, var1, null, var2, null, 3000L);
   }

   public static void send(String var0, ToastManager.iiliilliliilliliilliliillilliililliililiililli var1, Identifier var2, long var3) {
      add(var0, var1, null, var2, null, var3);
   }

   public static void send(String var0, ToastManager.iiliilliliilliliilliliillilliililliililiililli var1, ItemStack var2) {
      add(var0, var1, null, null, var2, 3000L);
   }

   public static void send(String var0, ToastManager.iiliilliliilliliilliliillilliililliililiililli var1, ItemStack var2, long var3) {
      add(var0, var1, null, null, var2, var3);
   }

   private static void add(
      String var0,
      ToastManager.iiliilliliilliliilliliillilliililliililiililli var1,
      String var2,
      Identifier var3,
      ItemStack var4,
      long var5
   ) {
      synchronized (entries) {
         entries.add(new ToastManager.MoluchClient(var0, var1, var2, var3, var4, var5));
      }
   }

   public static List<ToastManager.MoluchClient> entries() {
      return entries;
   }

   @Environment(EnvType.CLIENT)
   public static enum iiliilliliilliliilliliillilliililliililiililli {
      MODULE,
      EFFECT,
      INFO,
      WARNING;
   }

   @Environment(EnvType.CLIENT)
   public static class MoluchClient {
      public final String text;
      public final ToastManager.iiliilliliilliliilliliillilliililliililiililli type;
      public final Animator anim = new Animator();
      public boolean removing = false;
      private final long created = System.currentTimeMillis();
      private final long duration;
      public final String iconGlyph;
      public final Identifier effectTexture;
      public final ItemStack itemStack;

      MoluchClient(
         String var1,
         ToastManager.iiliilliliilliliilliliillilliililliililiililli var2,
         String var3,
         Identifier var4,
         ItemStack var5,
         long var6
      ) {
         this.text = var1;
         this.type = var2;
         this.iconGlyph = var3;
         this.effectTexture = var4;
         this.itemStack = var5;
         this.duration = var6;
      }

      public boolean isExpired() {
         return System.currentTimeMillis() - this.created >= this.duration;
      }
   }
}

