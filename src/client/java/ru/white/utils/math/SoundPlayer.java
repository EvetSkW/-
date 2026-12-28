package ru.white.utils.math;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.AudioFormat.Encoding;
import javax.sound.sampled.FloatControl.Type;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class SoundPlayer {
   private static final CopyOnWriteArrayList<Clip> CLIPS_LIST = new CopyOnWriteArrayList<>();

   public static void playSound_wav(String var0, float var1) {
      playSound_wav(var0, var1, 1.0F);
   }

   public static void playSound_wav(String var0, float var1, float var2) {
      CompletableFuture.runAsync(() -> {
         try {
            cleanUpClips();
            String var3 = "/assets/client/sound/" + var0 + ".wav";
            InputStream var4 = SoundPlayer.class.getResourceAsStream(var3);
            if (var4 == null) {
               return;
            }

            try (AudioInputStream var5 = AudioSystem.getAudioInputStream(new BufferedInputStream(var4))) {
               Clip var6 = AudioSystem.getClip();
               if (Math.abs(var2 - 1.0F) < 0.001F) {
                  var6.open(var5);
               } else {
                  openPitched(var6, var5, var2);
               }

               if (var6.isControlSupported(Type.MASTER_GAIN)) {
                  FloatControl var7 = (FloatControl)var6.getControl(Type.MASTER_GAIN);
                  float var8 = Math.max(0.0F, Math.min(1.0F, var1));
                  float var9 = (float)(Math.log10(var8 <= 0.0F ? 1.0E-4 : (double)var8) * 20.0);
                  var7.setValue(var9);
               }

               var6.addLineListener(var1xx -> {
                  if (var1xx.getType() == javax.sound.sampled.LineEvent.Type.STOP) {
                     var6.close();
                     CLIPS_LIST.remove(var6);
                  }
               });
               CLIPS_LIST.add(var6);
               var6.start();
            }
         } catch (Exception var12) {
            var12.printStackTrace();
         }
      });
   }

   private static void openPitched(Clip var0, AudioInputStream var1, float var2) throws Exception {
      float var3 = Math.max(0.5F, Math.min(2.0F, var2));
      AudioInputStream var4 = var1;
      AudioFormat var5 = var1.getFormat();
      if (var5.getEncoding() != Encoding.PCM_SIGNED) {
         var4 = AudioSystem.getAudioInputStream(Encoding.PCM_SIGNED, var1);
         var5 = var4.getFormat();
      }

      byte[] var6 = var4.readAllBytes();
      if (var4 != var1) {
         var4.close();
      }

      int var7 = var5.getFrameSize();
      if (var7 <= 0) {
         var0.open(var5, var6, 0, var6.length);
      } else {
         int var8 = var6.length / var7;
         int var9 = (int)((float)var8 / var3);
         if (var9 <= 0) {
            var0.open(var5, var6, 0, var6.length);
         } else {
            byte[] var10 = new byte[var9 * var7];

            for (int var11 = 0; var11 < var9; var11++) {
               int var12 = Math.min(var8 - 1, (int)((float)var11 * var3));
               System.arraycopy(var6, var12 * var7, var10, var11 * var7, var7);
            }

            var0.open(var5, var10, 0, var10.length);
         }
      }
   }

   private static void cleanUpClips() {
      CLIPS_LIST.removeIf(var0 -> !var0.isOpen());
   }
}
