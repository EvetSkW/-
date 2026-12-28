package ru.white.utils.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import java.nio.ByteBuffer;
import java.util.OptionalInt;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.lwjgl.system.MemoryUtil;

@Environment(EnvType.CLIENT)
public final class FogBlurPipeline {
   private static final int UNIFORM_SIZE = 256;
   private static final float NEAR = 0.05F;
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET})
         .withLocation(Identifier.of("client", "pipeline/fog_blur"))
         .withVertexShader(Identifier.of("client", "core/fog_blur"))
         .withFragmentShader(Identifier.of("client", "core/fog_blur"))
         .withVertexFormat(VertexFormats.EMPTY, DrawMode.TRIANGLES)
         .withUniform("FogData", UniformType.UNIFORM_BUFFER)
         .withSampler("DepthTex")
         .withSampler("MinecraftTex")
         .withSampler("BlurTex")
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static GpuBuffer dummyVertexBuffer;
   private static GpuBuffer uniformBuffer;
   private static ByteBuffer uniformData;
   private static GpuTexture colorCopy;
   private static GpuTextureView colorCopyView;
   private static SimpleFramebuffer depthCopy;
   private static KawaseBlurPipeline kawaseBlur;
   private static int lastWidth = -1;
   private static int lastHeight = -1;

   private FogBlurPipeline() {
   }

   public static boolean draw(float var0, float var1, boolean var2, int var3, int var4, int var5, int var6) {
      if (!ensureBuffers()) {
         return false;
      } else {
         MinecraftClient var7 = MinecraftClient.getInstance();
         if (var7 != null && var7.getFramebuffer() != null && var7.getFramebuffer().getColorAttachment() != null) {
            Framebuffer var8 = var7.getFramebuffer();
            int var9 = var8.textureWidth;
            int var10 = var8.textureHeight;
            ensureTextures(var9, var10);
            if (colorCopy != null && depthCopy != null && var8.getDepthAttachment() != null && depthCopy.getDepthAttachment() != null) {
               CommandEncoder var11 = RenderSystem.getDevice().createCommandEncoder();
               var11.copyTextureToTexture(var8.getColorAttachment(), colorCopy, 0, 0, 0, 0, 0, var9, var10);
               var11.copyTextureToTexture(var8.getDepthAttachment(), depthCopy.getDepthAttachment(), 0, 0, 0, 0, 0, var9, var10);
               GpuTextureView var12 = depthCopy.getDepthAttachmentView();
               if (var12 == null) {
                  return false;
               } else {
                  GpuTextureView var13 = kawaseBlur.blur(colorCopy, colorCopyView, var9, var10, 3, 2.5F);
                  if (var13 == null) {
                     var13 = colorCopyView;
                  }

                  float var14 = (float)((Integer)var7.options.getViewDistance().getValue()).intValue() * 16.0F;
                  writeUniforms(0.05F, var14, var0, var1, var2, var3, var4, var5, var6);
                  GpuBufferSlice var15 = uniformBuffer.slice(0L, 256L);
                  var11.writeToBuffer(var15, uniformData);

                  try {
                     RenderPass var16 = var11.createRenderPass(() -> "client:fog_blur", var8.getColorAttachmentView(), OptionalInt.empty());

                     boolean var17;
                     try {
                        var16.setPipeline(PIPELINE);
                        var16.setVertexBuffer(0, dummyVertexBuffer);
                        var16.bindTexture("DepthTex", var12, RenderSystem.getSamplerCache().get(FilterMode.NEAREST));
                        var16.bindTexture("MinecraftTex", colorCopyView, RenderSystem.getSamplerCache().get(FilterMode.LINEAR));
                        var16.bindTexture("BlurTex", var13, RenderSystem.getSamplerCache().get(FilterMode.LINEAR));
                        var16.setUniform("FogData", var15);
                        var16.draw(0, 6);
                        var17 = true;
                     } catch (Throwable var20) {
                        if (var16 != null) {
                           try {
                              var16.close();
                           } catch (Throwable var19) {
                              var20.addSuppressed(var19);
                           }
                        }

                        throw var20;
                     }

                     if (var16 != null) {
                        var16.close();
                     }

                     return var17;
                  } catch (Exception var21) {
                     return false;
                  }
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      }
   }

   private static boolean ensureBuffers() {
      if (dummyVertexBuffer != null && uniformBuffer != null && uniformData != null) {
         if (kawaseBlur == null) {
            kawaseBlur = new KawaseBlurPipeline();
         }

         return true;
      } else {
         try {
            ByteBuffer var0 = MemoryUtil.memAlloc(4);
            var0.putInt(0).flip();
            dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "client:fog_blur_dummy_vertex", 32, var0);
            MemoryUtil.memFree(var0);
            uniformBuffer = RenderSystem.getDevice().createBuffer(() -> "client:fog_blur_uniform", 136, 256L);
            uniformData = MemoryUtil.memAlloc(256);
            kawaseBlur = new KawaseBlurPipeline();
            return true;
         } catch (Exception var1) {
            return false;
         }
      }
   }

   private static void ensureTextures(int var0, int var1) {
      if (colorCopy == null || var0 != lastWidth || var1 != lastHeight) {
         if (colorCopyView != null) {
            colorCopyView.close();
            colorCopyView = null;
         }

         if (colorCopy != null) {
            colorCopy.close();
            colorCopy = null;
         }

         depthCopy = null;
         colorCopy = RenderSystem.getDevice().createTexture(() -> "client:fog_blur_color", 5, TextureFormat.RGBA8, var0, var1, 1, 1);
         colorCopyView = RenderSystem.getDevice().createTextureView(colorCopy);
         depthCopy = new SimpleFramebuffer("client_fog_blur_depth", var0, var1, true);
         lastWidth = var0;
         lastHeight = var1;
      }
   }

   private static void writeUniforms(float var0, float var1, float var2, float var3, boolean var4, int var5, int var6, int var7, int var8) {
      uniformData.clear();
      uniformData.putFloat(var0).putFloat(var1).putFloat(var2).putFloat(var3);
      uniformData.putFloat(var4 ? 1.0F : 0.0F).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);
      putColor(uniformData, var5);
      putColor(uniformData, var6);
      putColor(uniformData, var7);
      putColor(uniformData, var8);

      while (uniformData.position() < 256) {
         uniformData.put((byte)0);
      }

      uniformData.flip();
   }

   private static void putColor(ByteBuffer var0, int var1) {
      var0.putFloat((float)(var1 >> 16 & 0xFF) / 255.0F);
      var0.putFloat((float)(var1 >> 8 & 0xFF) / 255.0F);
      var0.putFloat((float)(var1 & 0xFF) / 255.0F);
      var0.putFloat((float)(var1 >>> 24 & 0xFF) / 255.0F);
   }
}
