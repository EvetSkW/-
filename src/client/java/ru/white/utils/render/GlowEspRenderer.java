package ru.white.utils.render;

import ru.white.MoluchClient;

import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;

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

   public void renderFromFbo(Framebuffer var1, int var2, int var3) {
      if (var1 != null) {
         this.ensureInitialized();
         GpuTextureView var4 = var1.getColorAttachmentView();
         GpuTexture var5 = var1.getColorAttachment();
         if (var4 != null && var5 != null) {
            Framebuffer var6 = MinecraftClient.getInstance().getFramebuffer();
            if (var6 != null && var6.getColorAttachmentView() != null) {
               this.outlinePipeline.render(var5, var4, var6.getColorAttachmentView(), var2, var3, this.params);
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

