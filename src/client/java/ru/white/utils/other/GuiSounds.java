package ru.white.utils.other;

import ru.white.utils.math.SoundPlayer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class GuiSounds {
   private static final String DIR = "gui/";
   private static long lastTick;
   private static long lastType;

   private static boolean pass(long var0, long var2) {
      return System.currentTimeMillis() - var0 >= var2;
   }

   private static void play(String var0, float var1) {
      SoundPlayer.playSound_wav("gui/" + var0, var1);
   }

   private static void play(String var0, float var1, float var2) {
      SoundPlayer.playSound_wav("gui/" + var0, var1, var2);
   }

   public static void open() {
      play("gui_open", 0.45F);
   }

   public static void close() {
      play("gui_close", 0.45F);
   }

   public static void editor() {
      play("gui_anime", 0.4F);
   }

   public static void category(int var0, int var1) {
      float var2 = var1 <= 1 ? 0.0F : (float)var0 / (float)(var1 - 1);
      play("gui_category", 0.45F, 0.97F + 0.08F * var2);
   }

   public static void theme(int var0, int var1) {
      float var2 = var1 <= 1 ? 0.0F : (float)var0 / (float)(var1 - 1);
      play("gui_theme", 0.45F, 0.95F + 0.14F * var2);
   }

   public static void expand(boolean var0) {
      play(var0 ? "gui_module_open" : "gui_module_close", 0.45F);
   }

   public static void toggle(boolean var0) {
      play(var0 ? "gui_boolean_enable" : "gui_boolean_disable", 0.4F);
   }

   public static void chip(int var0, int var1) {
      float var2 = var1 <= 1 ? 0.0F : (float)var0 / (float)(var1 - 1);
      play("gui_mode_multi", 0.45F, 0.95F + 0.15F * var2);
   }

   public static void chipMulti(boolean var0) {
      play(var0 ? "gui_boolean2_enable" : "gui_boolean2_disable", 0.4F);
   }

   public static void button() {
      play("gui_open_button", 0.4F);
   }

   public static void sliderGrab() {
      play("gui_click", 0.35F);
   }

   public static void sliderTick(float var0) {
      if (pass(lastTick, 22L)) {
         lastTick = System.currentTimeMillis();
         play("gui_slider", 0.35F, 0.9F + 0.35F * Math.max(0.0F, Math.min(1.0F, var0)));
      }
   }

   public static void sliderRelease() {
      play("gui_slider", 0.3F, 1.25F);
   }

   public static void bindStart() {
      play("gui_binding", 0.45F);
   }

   public static void bindSet() {
      play("gui_bind", 0.4F);
   }

   public static void bindReset() {
      play("gui_clear", 0.4F);
   }

   public static void editStart() {
      play("gui_click", 0.4F);
   }

   public static void editCommit() {
      play("gui_bind", 0.35F);
   }

   public static void editCancel() {
      play("gui_clear", 0.35F);
   }

   public static void type() {
      if (pass(lastType, 25L)) {
         lastType = System.currentTimeMillis();
         play("gui_key_click", 0.35F, 1.0F + (float)(Math.random() * 0.12F - 0.06F));
      }
   }

   public static void erase() {
      if (pass(lastType, 25L)) {
         lastType = System.currentTimeMillis();
         play("gui_key_click", 0.3F, 0.88F);
      }
   }

   public static void searchClear() {
      play("gui_clear", 0.4F);
   }

   public static void picker(boolean var0) {
      play(var0 ? "gui_multi_open" : "gui_multi_close", 0.4F);
   }

   public static void colorTick(float var0) {
      if (pass(lastTick, 28L)) {
         lastTick = System.currentTimeMillis();
         play("gui_slider", 0.3F, 0.9F + 0.35F * Math.max(0.0F, Math.min(1.0F, var0)));
      }
   }

   public static void scroll() {
      if (pass(lastTick, 55L)) {
         lastTick = System.currentTimeMillis();
         play("gui_scroll", 0.35F);
      }
   }
}
