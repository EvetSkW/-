package ru.white.utils.render;

import ru.white.utils.render.font.FontManager;
import ru.white.utils.render.font.FontRegistry;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

@Environment(EnvType.CLIENT)
public class Render2D {
   private final FontManager fontRenderer;
   private final RectShader rectPipeline;
   private final CircleProgressShader circleProgressPipeline;
   private final OutlineShader outlinePipeline;
   private final TexturePipeline texturePipeline;
   private final GpuBlurPipeline blurPipeline;
   private boolean fontsLoaded = false;
   private static boolean inOverlayMode = false;
   private static boolean savedDepthTest = false;
   private static boolean savedDepthMask = false;
   private static boolean savedBlend = false;

   public Render2D() {
      this.fontRenderer = new FontManager();
      this.rectPipeline = new RectShader();
      this.circleProgressPipeline = new CircleProgressShader();
      this.outlinePipeline = new OutlineShader();
      this.blurPipeline = new GpuBlurPipeline();
      this.texturePipeline = new TexturePipeline();
   }

   private void ensureFontsLoaded() {
      if (!this.fontsLoaded) {
         this.fontsLoaded = true;
         this.fontRenderer.loadAllFonts(FontRegistry.getRegistry());
      }
   }

   public TexturePipeline getTexturePipeline() {
      return this.texturePipeline;
   }

   public GpuBlurPipeline getBlurPipeline() {
      return this.blurPipeline;
   }

   public FontManager getFontRenderer() {
      this.ensureFontsLoaded();
      return this.fontRenderer;
   }

   public void flushAll() {
      RenderBatchManager.flushPending();
      this.blurPipeline.flush();
      this.rectPipeline.flush();
      this.circleProgressPipeline.flush();
      this.fontRenderer.flush();
   }

   public void close() {
      this.rectPipeline.close();
      this.circleProgressPipeline.close();
      this.fontRenderer.close();
      this.texturePipeline.close();
      this.blurPipeline.close();
      this.outlinePipeline.close();
      ScreenBlur.close();
   }

   public OutlineShader getOutlinePipeline() {
      return this.outlinePipeline;
   }

   public RectShader getRectPipeline() {
      return this.rectPipeline;
   }

   public CircleProgressShader getCircleProgressPipeline() {
      return this.circleProgressPipeline;
   }

   public static void beginOverlay() {
      inOverlayMode = true;
      RenderBatchManager.setEnabled(true);
      savedDepthTest = GL11.glIsEnabled(2929);
      savedDepthMask = GL11.glGetBoolean(2930);
      savedBlend = GL11.glIsEnabled(3042);
      GL11.glDisable(2929);
      GL11.glDepthMask(false);
      GL11.glEnable(3042);
      GL14.glBlendFuncSeparate(770, 771, 1, 771);
   }

   public static void endOverlay() {
      RenderBatchManager.setEnabled(false);
      if (savedDepthMask) {
         GL11.glDepthMask(true);
      }

      if (savedDepthTest) {
         GL11.glEnable(2929);
      } else {
         GL11.glDisable(2929);
      }

      if (!savedBlend) {
         GL11.glDisable(3042);
      }

      inOverlayMode = false;
   }

   public static void drawSprite(TextureAtlasSprite var0, float var1, float var2, float var3, float var4, int var5, boolean var6) {
      if (var0 != null && var3 != 0.0F && var4 != 0.0F) {
         float var7 = var6 ? 1.0F : 0.0F;
         DrawUtils.Texture.texture(
            var0.atlasLocation(), var1, var2, var3, var4, var0.getU0(), var0.getV0(), var0.getU1(), var0.getV1(), var5, var7, 0.0F
         );
      }
   }
}
