package ru.white.utils.render;

import ru.white.MoluchClient;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;

@Environment(EnvType.CLIENT)
public class GlowEspRenderer {
   private ESPGlowRenderer outlinePipeline;
   public final ESPGlowRenderer.MoluchClient params = new ESPGlowRenderer.MoluchClient();
   private static GlowEspRenderer instance;

   public GlowEspRenderer() {
      instance = this;
   }

   public static GlowEspRenderer getInstance() {
      if (instance == null) {
         instance = new GlowEspRenderer();
      }

      return instance;
   }

   private void ensureInitialized() {
      if (this.outlinePipeline == null) {
         this.outlinePipeline = new ESPGlowRenderer();
      }
   }

   public void renderFromFbo(RenderTarget var1, int var2, int var3) {
      if (var1 != null) {
         this.ensureInitialized();
         GpuTextureView var4 = var1.getColorTextureView();
         GpuTexture var5 = var1.getColorTexture();
         if (var4 != null && var5 != null) {
            RenderTarget var6 = Minecraft.getInstance().gameRenderer.mainRenderTarget();
            if (var6 != null && var6.getColorTextureView() != null) {
               this.outlinePipeline.render(var5, var4, var6.getColorTextureView(), var2, var3, this.params);
            }
         }
      }
   }

   public void invalidate() {
      if (this.outlinePipeline != null) {
         this.outlinePipeline.close();
         this.outlinePipeline = null;
      }
   }

   public void close() {
      this.invalidate();
   }
}

