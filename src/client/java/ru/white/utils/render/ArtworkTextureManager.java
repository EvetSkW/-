package ru.white.utils.render;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Arrays;
import javax.imageio.ImageIO;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.NativeImage.Format;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public final class ArtworkTextureManager {
   public static final Identifier ARTWORK_ID = Identifier.of("client", "media/artwork");
   private static byte[] lastArtwork = new byte[0];
   private static boolean registered;

   private ArtworkTextureManager() {
   }

   public static void updateArtwork(byte[] var0) {
      if (var0 == null) {
         var0 = new byte[0];
      }

      if (!Arrays.equals(var0, lastArtwork)) {
         lastArtwork = (byte[])var0.clone();
         if (var0.length == 0) {
            registered = false;
         } else {
            byte[] var1 = var0;
            MinecraftClient.getInstance().execute(() -> upload(var1));
         }
      }
   }

   private static void upload(byte[] var0) {
      try {
         BufferedImage var1 = ImageIO.read(new ByteArrayInputStream(var0));
         if (var1 == null) {
            registered = false;
            return;
         }

         int var2 = var1.getWidth();
         int var3 = var1.getHeight();
         NativeImage var4 = new NativeImage(Format.RGBA, var2, var3, false);

         for (int var5 = 0; var5 < var3; var5++) {
            for (int var6 = 0; var6 < var2; var6++) {
               var4.setColorArgb(var6, var5, var1.getRGB(var6, var5));
            }
         }

         NativeImageBackedTexture var8 = new NativeImageBackedTexture(() -> ARTWORK_ID.toString(), var4);
         var8.upload();
         MinecraftClient.getInstance().getTextureManager().registerTexture(ARTWORK_ID, var8);
         registered = true;
      } catch (Exception var7) {
         registered = false;
      }
   }

   public static boolean hasArtwork() {
      return registered;
   }

   public static void reset() {
      lastArtwork = new byte[0];
      registered = false;
   }
}
