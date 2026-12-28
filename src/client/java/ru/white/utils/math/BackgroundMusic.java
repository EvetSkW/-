package ru.white.utils.math;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.concurrent.CompletableFuture;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.FloatControl.Type;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class BackgroundMusic {
   private static final String RESOURCE = "/assets/client/sound/gui/gui_bg.wav";
   private static final int FADE_MS = 500;
   private static final int FADE_STEPS = 60;
   private static volatile Clip currentClip = null;
   private static volatile float targetVolume = 0.0F;
   private static volatile int generation = 0;

   private BackgroundMusic() {
   }

   public static void start(float var0) {
      synchronized (BackgroundMusic.class) {
         if (currentClip != null && currentClip.isRunning()) {
            return;
         }

         generation++;
      }

      int var4 = generation;
      targetVolume = var0;
      CompletableFuture.runAsync(() -> {
         Clip var2 = null;
         AudioInputStream var3 = null;

         try {
            try {
               InputStream var4x = BackgroundMusic.class.getResourceAsStream("/assets/client/sound/gui/gui_bg.wav");
               if (var4x == null) {
                  return;
               }

               var3 = AudioSystem.getAudioInputStream(new BufferedInputStream(var4x));
               var2 = AudioSystem.getClip();
               var2.open(var3);
               synchronized (BackgroundMusic.class) {
                  if (var4 != generation) {
                     var2.close();
                     return;
                  }

                  currentClip = var2;
               }

               applyVolume(var2, 0.0F);
               var2.loop(-1);
               var2.start();
               fadeIn(var2, var0);
            } catch (Exception var20) {
               var20.printStackTrace();
            }
         } finally {
            try {
               if (var3 != null) {
                  var3.close();
               }
            } catch (Exception var18) {
            }
         }
      });
   }

   public static void stop() {
      synchronized (BackgroundMusic.class) {
         generation++;
         Clip var1 = currentClip;
         if (var1 != null) {
            var1.stop();
            var1.close();
            currentClip = null;
         }
      }
   }

   public static void setVolume(float var0) {
      targetVolume = var0;
      Clip var1 = currentClip;
      if (var1 != null && var1.isOpen()) {
         applyVolume(var1, var0);
      }
   }

   private static void fadeIn(Clip var0, float var1) throws InterruptedException {
      long var2 = 8L;

      for (int var4 = 1; var4 <= 60 && var0.isOpen(); var4++) {
         float var5 = (float)var4 / 60.0F;
         float var6 = 1.0F - (1.0F - var5) * (1.0F - var5);
         applyVolume(var0, var6 * var1);
         Thread.sleep(var2);
      }

      if (var0.isOpen()) {
         applyVolume(var0, var1);
      }
   }

   private static void applyVolume(Clip var0, float var1) {
      if (var0.isControlSupported(Type.MASTER_GAIN)) {
         FloatControl var2 = (FloatControl)var0.getControl(Type.MASTER_GAIN);
         float var3 = (float)(Math.log10(var1 <= 1.0E-4F ? 1.0E-4F : (double)var1) * 20.0);
         var2.setValue(Math.max(var2.getMinimum(), Math.min(var2.getMaximum(), var3)));
      }
   }
}
