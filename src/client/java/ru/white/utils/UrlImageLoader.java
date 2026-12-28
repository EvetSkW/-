package ru.white.utils;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.NativeImage.Format;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public class UrlImageLoader {
   private static final Map<String, UrlImageLoader> CACHE = new ConcurrentHashMap<>();
   private final String url;
   private final Identifier id;
   private volatile boolean loading = false;
   private volatile boolean loaded = false;
   private volatile boolean failed = false;
   private int width = 0;
   private int height = 0;

   private UrlImageLoader(String var1) {
      this.url = var1;
      this.id = Identifier.of("white", "url_images/" + Integer.toHexString(var1.hashCode()));
   }

   public static UrlImageLoader get(String var0) {
      return CACHE.computeIfAbsent(var0, UrlImageLoader::new);
   }

   public static Identifier getIdentifier(String var0) {
      UrlImageLoader var1 = get(var0);
      var1.loadAsync();
      return var1.isLoaded() ? var1.id : null;
   }

   public void loadAsync() {
      if (!this.loaded && !this.loading && !this.failed) {
         this.loading = true;
         Thread var1 = new Thread(() -> {
            try {
               if (isSupportedImageUrl(this.url)) {
                  URL var1x = URI.create(this.url).toURL();
                  HttpURLConnection var2 = (HttpURLConnection)var1x.openConnection();
                  var2.setConnectTimeout(5000);
                  var2.setReadTimeout(8000);
                  var2.setRequestProperty("User-Agent", "WhiteClient/1.0");

                  try (InputStream var3 = var2.getInputStream()) {
                     BufferedImage var4 = ImageIO.read(var3);
                     if (var4 != null) {
                        int var5 = var4.getWidth();
                        int var6 = var4.getHeight();
                        int[] var7 = var4.getRGB(0, 0, var5, var6, null, 0, var5);
                        MinecraftClient.getInstance().execute(() -> this.upload(var5, var6, var7));
                        return;
                     }

                     this.failed = true;
                     return;
                  } finally {
                     var2.disconnect();
                  }
               }

               this.failed = true;
            } catch (Exception var23) {
               this.failed = true;
               return;
            } finally {
               this.loading = false;
            }
         }, "url-image-loader");
         var1.setDaemon(true);
         var1.start();
      }
   }

   private void upload(int var1, int var2, int[] var3) {
      if (!this.loaded) {
         NativeImage var4 = new NativeImage(Format.RGBA, var1, var2, false);

         for (int var5 = 0; var5 < var2; var5++) {
            for (int var6 = 0; var6 < var1; var6++) {
               var4.setColorArgb(var6, var5, var3[var5 * var1 + var6]);
            }
         }

         NativeImageBackedTexture var7 = new NativeImageBackedTexture(() -> this.id.toString(), var4);
         var7.upload();
         MinecraftClient.getInstance().getTextureManager().registerTexture(this.id, var7);
         this.width = var1;
         this.height = var2;
         this.loaded = true;
         this.failed = false;
      }
   }

   private static boolean isSupportedImageUrl(String var0) {
      String var1 = var0.toLowerCase(Locale.ROOT);
      int var2 = var1.indexOf(63);
      if (var2 >= 0) {
         var1 = var1.substring(0, var2);
      }

      return var1.endsWith(".png") || var1.endsWith(".jpg") || var1.endsWith(".jpeg");
   }

   public Identifier getId() {
      this.loadAsync();
      return this.loaded ? this.id : null;
   }

   public boolean isLoaded() {
      return this.loaded;
   }

   public boolean isFailed() {
      return this.failed;
   }

   public int getWidth() {
      return this.width;
   }

   public int getHeight() {
      return this.height;
   }

   public void destroy() {
      MinecraftClient.getInstance().execute(() -> MinecraftClient.getInstance().getTextureManager().destroyTexture(this.id));
      this.loaded = false;
      this.failed = false;
   }

   public static void clearCache() {
      CACHE.values().forEach(UrlImageLoader::destroy);
      CACHE.clear();
   }
}
