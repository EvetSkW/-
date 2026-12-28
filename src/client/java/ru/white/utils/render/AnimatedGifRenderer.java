package ru.white.utils.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageInputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public class AnimatedGifRenderer {
   private final List<Identifier> frameIds = new ArrayList<>();
   private final List<Integer> delays = new ArrayList<>();
   private int totalDuration = 0;
   private long startTime = -1L;
   private volatile boolean loaded = false;
   private int width = 0;
   private int height = 0;
   private final boolean removeWhiteBackground;
   private final boolean whiteIcon;

   public AnimatedGifRenderer(InputStream var1) {
      this(var1, false);
   }

   public AnimatedGifRenderer(InputStream var1, boolean var2) {
      this(var1, var2, false);
   }

   public AnimatedGifRenderer(InputStream var1, boolean var2, boolean var3) {
      this.removeWhiteBackground = var2;
      this.whiteIcon = var3;
      this.load(var1);
   }

   public AnimatedGifRenderer(boolean var1) {
      this.removeWhiteBackground = var1;
      this.whiteIcon = false;
   }

   private void load(InputStream var1) {
      try {
         ImageInputStream var2 = ImageIO.createImageInputStream(var1);
         Iterator var3 = ImageIO.getImageReadersByFormatName("gif");
         if (!var3.hasNext()) {
            return;
         }

         ImageReader var4 = (ImageReader)var3.next();
         var4.setInput(var2, false);
         int var5 = var4.getNumImages(true);
         String var6 = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
         IIOMetadataNode var7 = null;

         try {
            var7 = (IIOMetadataNode)var4.getStreamMetadata().getAsTree(var4.getStreamMetadata().getNativeMetadataFormatName());
         } catch (Exception var28) {
         }

         BufferedImage var8 = var4.read(0);
         int var9 = var8.getWidth();
         int var10 = var8.getHeight();
         if (var7 != null) {
            IIOMetadataNode var11 = this.findNode(var7, "LogicalScreenDescriptor");
            if (var11 != null) {
               try {
                  var9 = Integer.parseInt(var11.getAttribute("logicalScreenWidth"));
               } catch (Exception var27) {
               }

               try {
                  var10 = Integer.parseInt(var11.getAttribute("logicalScreenHeight"));
               } catch (Exception var26) {
               }
            }
         }

         this.width = var9;
         this.height = var10;
         ArrayList var30 = new ArrayList();
         BufferedImage var12 = new BufferedImage(var9, var10, 2);
         BufferedImage var13 = null;

         for (int var14 = 0; var14 < var5; var14++) {
            BufferedImage var15 = var14 == 0 ? var8 : var4.read(var14);
            IIOMetadataNode var16 = null;

            try {
               var16 = (IIOMetadataNode)var4.getImageMetadata(var14).getAsTree(var4.getImageMetadata(var14).getNativeMetadataFormatName());
            } catch (Exception var25) {
            }

            int var17 = 0;
            int var18 = 0;
            String var19 = "none";
            if (var16 != null) {
               IIOMetadataNode var20 = this.findNode(var16, "ImageDescriptor");
               if (var20 != null) {
                  try {
                     var17 = Integer.parseInt(var20.getAttribute("imageLeftPosition"));
                  } catch (Exception var24) {
                  }

                  try {
                     var18 = Integer.parseInt(var20.getAttribute("imageTopPosition"));
                  } catch (Exception var23) {
                  }
               }

               IIOMetadataNode var21 = this.findNode(var16, "GraphicControlExtension");
               if (var21 != null) {
                  var19 = var21.getAttribute("disposalMethod");
               }
            }

            if ("restoreToPrevious".equalsIgnoreCase(var19)) {
               var13 = this.copyImage(var12);
            }

            Graphics2D var33 = var12.createGraphics();
            var33.drawImage(var15, var17, var18, null);
            var33.dispose();
            int[] var34 = var12.getRGB(0, 0, var9, var10, null, 0, var9);
            if (this.whiteIcon) {
               whitenToWhiteMask(var34);
            } else {
               maybeStripWhiteBackground(this.removeWhiteBackground, var34);
            }

            var30.add(var34);
            this.delays.add(this.readDelay(var4, var14));
            this.frameIds.add(Identifier.fromNamespaceAndPath("white", "gif/" + var6 + "/" + var14));
            Graphics2D var22 = var12.createGraphics();
            var22.setComposite(AlphaComposite.Clear);
            if ("restoreToBackgroundColor".equalsIgnoreCase(var19)) {
               var22.fillRect(var17, var18, var15.getWidth(), var15.getHeight());
            } else if ("restoreToPrevious".equalsIgnoreCase(var19) && var13 != null) {
               var22.setComposite(AlphaComposite.Src);
               var22.drawImage(var13, 0, 0, null);
            }

            var22.dispose();
         }

         var4.dispose();

         for (int var32 : this.delays) {
            this.totalDuration += var32;
         }

         this.uploadFrames(var30, var6);
      } catch (Exception var29) {
         var29.printStackTrace();
      }
   }

   public static AnimatedGifRenderer ofStatic(BufferedImage var0) {
      AnimatedGifRenderer var1 = new AnimatedGifRenderer(true);
      var1.loadStatic(var0);
      return var1;
   }

   private void loadStatic(BufferedImage var1) {
      try {
         int var2 = Math.max(1, var1.getWidth());
         int var3 = Math.max(1, var1.getHeight());
         BufferedImage var4 = new BufferedImage(var2, var3, 2);
         Graphics2D var5 = var4.createGraphics();
         var5.drawImage(var1, 0, 0, null);
         var5.dispose();
         this.width = var2;
         this.height = var3;
         String var6 = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
         int[] var7 = var4.getRGB(0, 0, var2, var3, null, 0, var2);
         maybeStripWhiteBackground(this.removeWhiteBackground, var7);
         ArrayList var8 = new ArrayList();
         var8.add(var7);
         this.delays.add(100);
         this.frameIds.add(Identifier.fromNamespaceAndPath("white", "gif/" + var6 + "/0"));
         this.uploadFrames(var8, var6);
      } catch (Exception var9) {
         var9.printStackTrace();
      }
   }

   private void uploadFrames(List<int[]> var1, String var2) {
      int var3 = Math.max(1, this.width);
      int var4 = Math.max(1, this.height);
      Minecraft.getInstance().execute(() -> {
         for (int var5 = 0; var5 < var1.size(); var5++) {
            int[] var6 = (int[])var1.get(var5);
            NativeImage var7 = new NativeImage(Format.RGBA, var3, var4, false);

            for (int var8 = 0; var8 < var4; var8++) {
               for (int var9 = 0; var9 < var3; var9++) {
                  var7.setPixel(var9, var8, var6[var8 * var3 + var9]);
               }
            }

            int var10 = var5;
            DynamicTexture var11 = new DynamicTexture(() -> "white:gif_" + var2 + "_" + var10, var7);
            var11.upload();
            Minecraft.getInstance().getTextureManager().register(this.frameIds.get(var10), var11);
         }

         this.loaded = true;
      });
   }

   private static void whitenToWhiteMask(int[] var0) {
      for (int var1 = 0; var1 < var0.length; var1++) {
         int var2 = var0[var1];
         int var3 = var2 >>> 24;
         if (var3 == 0) {
            var0[var1] = 0;
         } else {
            int var4 = var2 >> 16 & 0xFF;
            int var5 = var2 >> 8 & 0xFF;
            int var6 = var2 & 0xFF;
            int var7 = Math.min(var4, Math.min(var5, var6));
            if (var3 < 250) {
               var0[var1] = var3 << 24 | 16777215;
            } else {
               int var8 = 255 - var7;
               var0[var1] = var8 <= 8 ? 0 : var8 << 24 | 16777215;
            }
         }
      }
   }

   private static void maybeStripWhiteBackground(boolean var0, int[] var1) {
      if (var0) {
         for (int var5 : var1) {
            if (var5 >>> 24 < 250) {
               return;
            }
         }

         stripWhiteBackground(var1);
      }
   }

   private static void stripWhiteBackground(int[] var0) {
      for (int var1 = 0; var1 < var0.length; var1++) {
         int var2 = var0[var1];
         int var3 = var2 >> 16 & 0xFF;
         int var4 = var2 >> 8 & 0xFF;
         int var5 = var2 & 0xFF;
         int var6 = Math.min(var3, Math.min(var4, var5));
         if (var6 >= 242) {
            var0[var1] = 0;
         } else if (var6 >= 200) {
            int var7 = (242 - var6) * 255 / 42;
            var0[var1] = var7 << 24 | var2 & 16777215;
         }
      }
   }

   private int readDelay(ImageReader var1, int var2) {
      try {
         IIOMetadataNode var3 = (IIOMetadataNode)var1.getImageMetadata(var2).getAsTree(var1.getImageMetadata(var2).getNativeMetadataFormatName());
         IIOMetadataNode var4 = this.findNode(var3, "GraphicControlExtension");
         if (var4 != null) {
            int var5 = Integer.parseInt(var4.getAttribute("delayTime"));
            return Math.max(var5 * 10, 20);
         }
      } catch (Exception var6) {
      }

      return 100;
   }

   private IIOMetadataNode findNode(IIOMetadataNode var1, String var2) {
      for (int var3 = 0; var3 < var1.getLength(); var3++) {
         if (var1.item(var3).getNodeName().equalsIgnoreCase(var2)) {
            return (IIOMetadataNode)var1.item(var3);
         }

         if (var1.item(var3) instanceof IIOMetadataNode var4) {
            IIOMetadataNode var6 = this.findNode(var4, var2);
            if (var6 != null) {
               return var6;
            }
         }
      }

      return null;
   }

   private BufferedImage copyImage(BufferedImage var1) {
      BufferedImage var2 = new BufferedImage(var1.getWidth(), var1.getHeight(), 2);
      Graphics2D var3 = var2.createGraphics();
      var3.drawImage(var1, 0, 0, null);
      var3.dispose();
      return var2;
   }

   public Identifier firstFrame() {
      return this.loaded && !this.frameIds.isEmpty() ? this.frameIds.get(0) : null;
   }

   public Identifier currentFrame() {
      if (this.loaded && !this.frameIds.isEmpty()) {
         if (this.frameIds.size() == 1) {
            return this.frameIds.get(0);
         } else {
            if (this.startTime == -1L) {
               this.startTime = System.currentTimeMillis();
            }

            long var1 = (System.currentTimeMillis() - this.startTime) % (long)this.totalDuration;
            int var3 = 0;

            for (int var4 = 0; var4 < this.frameIds.size(); var4++) {
               var3 += this.delays.get(var4);
               if (var1 < (long)var3) {
                  return this.frameIds.get(var4);
               }
            }

            return this.frameIds.get(this.frameIds.size() - 1);
         }
      } else {
         return null;
      }
   }

   public void draw(GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5) {
      this.draw(var1, var2, var3, var4, var5, 1.0F);
   }

   public void draw(GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, float var6) {
      int var7 = (int)(Math.min(Math.max(var6, 0.0F), 1.0F) * 255.0F) & 0xFF;
      this.draw(var1, var2, var3, var4, var5, var7 << 24 | 16777215);
   }

   public void draw(GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, int var6) {
      Identifier var7 = this.currentFrame();
      if (var7 != null) {
         int var8 = Math.max(1, this.width);
         int var9 = Math.max(1, this.height);
         var1.blit(RenderPipelines.GUI_TEXTURED, var7, var2, var3, 0.0F, 0.0F, var4, var5, var8, var9, var8, var9, var6);
      }
   }

   public void reset() {
      this.startTime = System.currentTimeMillis();
   }

   public boolean isLoaded() {
      return this.loaded;
   }

   public int getWidth() {
      return this.width;
   }

   public int getHeight() {
      return this.height;
   }

   public void destroy() {
      Minecraft var1 = Minecraft.getInstance();
      ArrayList<Identifier> var2 = new ArrayList<>(this.frameIds);
      var1.execute(() -> var2.forEach(var1xx -> var1.getTextureManager().release(var1xx)));
      this.frameIds.clear();
      this.delays.clear();
      this.loaded = false;
   }
}
