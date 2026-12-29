package ru.white.utils.render;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.util.Optional;
import java.nio.ByteBuffer;
import java.util.OptionalDouble;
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
public class GrayscaleRenderer {
   private static final Identifier PIPELINE_ID = Identifier.fromNamespaceAndPath("client", "pipeline/grayscale");
   private static final Identifier VERTEX_SHADER = Identifier.fromNamespaceAndPath("client", "core/grayscale");
   private static final Identifier FRAGMENT_SHADER = Identifier.fromNamespaceAndPath("client", "core/grayscale");
   private static final Vector3f MODEL_OFFSET = new Vector3f(0.0F, 0.0F, 0.0F);
   private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   private static final float FIXED_GUI_SCALE = 2.0F;
   private static final int BUFFER_SIZE = 16;
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(PIPELINE_ID)
         .withVertexShader(VERTEX_SHADER)
         .withFragmentShader(FRAGMENT_SHADER)
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("GrayscaleData", UniformType.UNIFORM_BUFFER)
         .withSampler("Sampler0")
         .withColorWrite(true)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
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

         this.sceneTexture = RenderSystem.getDevice().createTexture(() -> "client:grayscale_scene", 5, GpuFormat.RGBA8_UNORM, var1, var2, 1, 1);
         this.sceneTextureView = RenderSystem.getDevice().createTextureView(this.sceneTexture);
         this.lastWidth = var1;
         this.lastHeight = var2;
      }
   }

   public void draw(float var1) {
      if (!(var1 <= 0.01F)) {
         Minecraft var2 = Minecraft.getInstance();
         if (var2 != null && var2.gameRenderer.mainRenderTarget() != null) {
            if (var2.gameRenderer.mainRenderTarget().getColorTexture() != null) {
               this.ensureInitialized();
               int var3 = var2.gameRenderer.mainRenderTarget().width;
               int var4 = var2.gameRenderer.mainRenderTarget().height;
               if (var3 > 0 && var4 > 0) {
                  this.ensureSceneTexture(var3, var4);
                  RenderBatchManager.flushPending();
                  this.dataBuffer.clear();
                  this.dataBuffer.putFloat((float)var2.getWindow().getWidth() / 2.0F);
                  this.dataBuffer.putFloat((float)var2.getWindow().getHeight() / 2.0F);
                  this.dataBuffer.putFloat(2.0F);
                  this.dataBuffer.putFloat(Math.max(0.0F, Math.min(1.0F, var1)));
                  this.dataBuffer.flip();
                  CommandEncoder var5 = RenderSystem.getDevice().createCommandEncoder();
                  var5.copyTextureToTexture(var2.gameRenderer.mainRenderTarget().getColorTexture(), this.sceneTexture, 0, 0, 0, 0, 0, var3, var4);
                  var5.writeToBuffer(this.uniformBuffer.slice(), this.dataBuffer);
                  GpuBufferSlice var6 = RenderSystem.getDynamicUniforms()
                     .writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
                  GpuSampler var7 = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
                  RenderPass var8 = var5.createRenderPass(
                     () -> "client:grayscale_pass",
                     var2.gameRenderer.mainRenderTarget().getColorTextureView(),
                     Optional.empty(),
                     var2.gameRenderer.mainRenderTarget().getDepthTextureView(),
                     OptionalDouble.empty()
                  );

                  try {
                     var8.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(PIPELINE));
                     var8.setVertexBuffer(0, this.dummyVertexBuffer.slice());
                     var8.setUniform("Sampler0", this.sceneTextureView, var7);
                     RenderSystem.bindDefaultUniforms(var8);
                     var8.setUniform("DynamicTransforms", var6);
                     var8.setUniform("GrayscaleData", this.uniformBuffer);
                     var8.draw(6, 1, 0, 0);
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
