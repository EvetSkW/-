package ru.white.utils.render;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.util.Optional;
import java.nio.ByteBuffer;
import java.util.OptionalInt;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

@Environment(EnvType.CLIENT)
public final class FogBlurPipeline {
   private static final int UNIFORM_SIZE = 256;
   private static final float NEAR = 0.05F;
   private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   private static final Vector3f MODEL_OFFSET = new Vector3f(0.0F, 0.0F, 0.0F);
   private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "pipeline/fog_blur"))
         .withVertexShader(Identifier.fromNamespaceAndPath("client", "core/fog_blur"))
         .withFragmentShader(Identifier.fromNamespaceAndPath("client", "core/fog_blur"))
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("FogData", UniformType.UNIFORM_BUFFER)
         .withSampler("DepthTex")
         .withSampler("MinecraftTex")
         .withSampler("BlurTex")
         .withColorWrite(true)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static GpuBuffer dummyVertexBuffer;
   private static GpuBuffer uniformBuffer;
   private static ByteBuffer uniformData;
   private static GpuTexture colorCopy;
   private static GpuTextureView colorCopyView;
   private static TextureTarget depthCopy;
   private static KawaseBlurPipeline kawaseBlur;
   private static int lastWidth = -1;
   private static int lastHeight = -1;

   private FogBlurPipeline() {
   }

   public static boolean draw(float var0, float var1, boolean var2, int var3, int var4, int var5, int var6) {
      if (!ensureBuffers()) {
         return false;
      } else {
         Minecraft var7 = Minecraft.getInstance();
         if (var7 != null && var7.gameRenderer.mainRenderTarget() != null && var7.gameRenderer.mainRenderTarget().getColorTexture() != null) {
            RenderTarget var8 = var7.gameRenderer.mainRenderTarget();
            int var9 = var8.width;
            int var10 = var8.height;
            ensureTextures(var9, var10);
            if (colorCopy != null && depthCopy != null && var8.getDepthTexture() != null && depthCopy.getDepthTexture() != null) {
               CommandEncoder var11 = RenderSystem.getDevice().createCommandEncoder();
               var11.copyTextureToTexture(var8.getColorTexture(), colorCopy, 0, 0, 0, 0, 0, var9, var10);
               var11.copyTextureToTexture(var8.getDepthTexture(), depthCopy.getDepthTexture(), 0, 0, 0, 0, 0, var9, var10);
               GpuTextureView var12 = depthCopy.getDepthTextureView();
               if (var12 == null) {
                  return false;
               } else {
                  GpuTextureView var13 = kawaseBlur.blur(colorCopy, colorCopyView, var9, var10, 3, 2.5F);
                  if (var13 == null) {
                     var13 = colorCopyView;
                  }

                  float var14 = (float)((Integer)var7.options.renderDistance().get()).intValue() * 16.0F;
                  writeUniforms(0.05F, var14, var0, var1, var2, var3, var4, var5, var6);
                  GpuBufferSlice var15 = uniformBuffer.slice(0L, 256L);
                  var11.writeToBuffer(var15, uniformData);
                  GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms().writeTransform(
                     RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX
                  );

                  try {
                     RenderPass var16 = var11.createRenderPass(() -> "client:fog_blur", var8.getColorTextureView(), Optional.empty());

                     boolean var17;
                     try {
                        var16.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(PIPELINE));
                        var16.setVertexBuffer(0, dummyVertexBuffer.slice());
                        var16.setUniform("DepthTex", var12, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                        var16.setUniform("MinecraftTex", colorCopyView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                        var16.setUniform("BlurTex", var13, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                        RenderSystem.bindDefaultUniforms(var16);
                        var16.setUniform("DynamicTransforms", dynamicTransforms);
                        var16.setUniform("FogData", var15);
                        var16.draw(6, 1, 0, 0);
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
         colorCopy = RenderSystem.getDevice().createTexture(() -> "client:fog_blur_color", 5, GpuFormat.RGBA8_UNORM, var0, var1, 1, 1);
         colorCopyView = RenderSystem.getDevice().createTextureView(colorCopy);
         depthCopy = new TextureTarget("client_fog_blur_depth", var0, var1, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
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
