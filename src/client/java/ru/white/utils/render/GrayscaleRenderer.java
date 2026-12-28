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
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

@Environment(EnvType.CLIENT)
public class GrayscaleRenderer {
   private static final Identifier PIPELINE_ID = Identifier.of("client", "pipeline/grayscale");
   private static final Identifier VERTEX_SHADER = Identifier.of("client", "core/grayscale");
   private static final Identifier FRAGMENT_SHADER = Identifier.of("client", "core/grayscale");
   private static final Vector3f MODEL_OFFSET = new Vector3f(0.0F, 0.0F, 0.0F);
   private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   private static final float FIXED_GUI_SCALE = 2.0F;
   private static final int BUFFER_SIZE = 16;
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET})
         .withLocation(PIPELINE_ID)
         .withVertexShader(VERTEX_SHADER)
         .withFragmentShader(FRAGMENT_SHADER)
         .withVertexFormat(VertexFormats.EMPTY, DrawMode.TRIANGLES)
         .withUniform("GrayscaleData", UniformType.UNIFORM_BUFFER)
         .withSampler("Sampler0")
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private GpuBuffer uniformBuffer;
   private GpuBuffer dummyVertexBuffer;
   private GpuTexture sceneTexture;
   private GpuTextureView sceneTextureView;
   private ByteBuffer dataBuffer;
   private int lastWidth;
   private int lastHeight;
   private boolean initialized;

   private void ensureInitialized() {
      if (!this.initialized) {
         this.dataBuffer = MemoryUtil.memAlloc(16);
         ByteBuffer var1 = MemoryUtil.memAlloc(4);
         var1.putInt(0);
         var1.flip();
         this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "client:grayscale_dummy_vertex", 32, var1);
         MemoryUtil.memFree(var1);
         this.uniformBuffer = RenderSystem.getDevice().createBuffer(() -> "client:grayscale_uniform", 136, 16L);
         this.initialized = true;
      }
   }

   private void ensureSceneTexture(int var1, int var2) {
      if (this.sceneTexture == null || var1 != this.lastWidth || var2 != this.lastHeight) {
         if (this.sceneTextureView != null) {
            this.sceneTextureView.close();
            this.sceneTextureView = null;
         }

         if (this.sceneTexture != null) {
            this.sceneTexture.close();
            this.sceneTexture = null;
         }

         this.sceneTexture = RenderSystem.getDevice().createTexture(() -> "client:grayscale_scene", 5, TextureFormat.RGBA8, var1, var2, 1, 1);
         this.sceneTextureView = RenderSystem.getDevice().createTextureView(this.sceneTexture);
         this.lastWidth = var1;
         this.lastHeight = var2;
      }
   }

   public void draw(float var1) {
      if (!(var1 <= 0.01F)) {
         MinecraftClient var2 = MinecraftClient.getInstance();
         if (var2 != null && var2.getFramebuffer() != null) {
            if (var2.getFramebuffer().getColorAttachment() != null) {
               this.ensureInitialized();
               int var3 = var2.getFramebuffer().textureWidth;
               int var4 = var2.getFramebuffer().textureHeight;
               if (var3 > 0 && var4 > 0) {
                  this.ensureSceneTexture(var3, var4);
                  RenderBatchManager.flushPending();
                  this.dataBuffer.clear();
                  this.dataBuffer.putFloat((float)var2.getWindow().getFramebufferWidth() / 2.0F);
                  this.dataBuffer.putFloat((float)var2.getWindow().getFramebufferHeight() / 2.0F);
                  this.dataBuffer.putFloat(2.0F);
                  this.dataBuffer.putFloat(Math.max(0.0F, Math.min(1.0F, var1)));
                  this.dataBuffer.flip();
                  CommandEncoder var5 = RenderSystem.getDevice().createCommandEncoder();
                  var5.copyTextureToTexture(var2.getFramebuffer().getColorAttachment(), this.sceneTexture, 0, 0, 0, 0, 0, var3, var4);
                  var5.writeToBuffer(this.uniformBuffer.slice(), this.dataBuffer);
                  GpuBufferSlice var6 = RenderSystem.getDynamicUniforms()
                     .write(RenderSystem.getModelViewMatrix(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
                  GpuSampler var7 = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
                  RenderPass var8 = var5.createRenderPass(
                     () -> "client:grayscale_pass",
                     var2.getFramebuffer().getColorAttachmentView(),
                     OptionalInt.empty(),
                     var2.getFramebuffer().getDepthAttachmentView(),
                     OptionalDouble.empty()
                  );

                  try {
                     var8.setPipeline(PIPELINE);
                     var8.setVertexBuffer(0, this.dummyVertexBuffer);
                     var8.bindTexture("Sampler0", this.sceneTextureView, var7);
                     RenderSystem.bindDefaultUniforms(var8);
                     var8.setUniform("DynamicTransforms", var6);
                     var8.setUniform("GrayscaleData", this.uniformBuffer);
                     var8.draw(0, 6);
                  } catch (Throwable var12) {
                     if (var8 != null) {
                        try {
                           var8.close();
                        } catch (Throwable var11) {
                           var12.addSuppressed(var11);
                        }
                     }

                     throw var12;
                  }

                  if (var8 != null) {
                     var8.close();
                  }
               }
            }
         }
      }
   }

   public void close() {
      if (this.sceneTextureView != null) {
         this.sceneTextureView.close();
         this.sceneTextureView = null;
      }

      if (this.sceneTexture != null) {
         this.sceneTexture.close();
         this.sceneTexture = null;
      }

      if (this.uniformBuffer != null) {
         this.uniformBuffer.close();
         this.uniformBuffer = null;
      }

      if (this.dummyVertexBuffer != null) {
         this.dummyVertexBuffer.close();
         this.dummyVertexBuffer = null;
      }

      if (this.dataBuffer != null) {
         MemoryUtil.memFree(this.dataBuffer);
         this.dataBuffer = null;
      }

      this.lastWidth = 0;
      this.lastHeight = 0;
      this.initialized = false;
   }
}
