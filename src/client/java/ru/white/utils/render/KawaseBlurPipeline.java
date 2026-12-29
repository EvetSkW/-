package ru.white.utils.render;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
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
import java.util.OptionalInt;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public class KawaseBlurPipeline {
   private static final Logger LOGGER = LoggerFactory.getLogger("client/KawaseBlurPipeline");
   private static final Identifier DOWN_PIPELINE_ID = Identifier.fromNamespaceAndPath("client", "pipeline/kawase_down");
   private static final Identifier DOWN_VERTEX_SHADER = Identifier.fromNamespaceAndPath("client", "core/kawase_down");
   private static final Identifier DOWN_FRAGMENT_SHADER = Identifier.fromNamespaceAndPath("client", "core/kawase_down");
   private static final Identifier UP_PIPELINE_ID = Identifier.fromNamespaceAndPath("client", "pipeline/kawase_up");
   private static final Identifier UP_VERTEX_SHADER = Identifier.fromNamespaceAndPath("client", "core/kawase_up");
   private static final Identifier UP_FRAGMENT_SHADER = Identifier.fromNamespaceAndPath("client", "core/kawase_up");
   private static final RenderPipeline DOWN_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(DOWN_PIPELINE_ID)
         .withVertexShader(DOWN_VERTEX_SHADER)
         .withFragmentShader(DOWN_FRAGMENT_SHADER)
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("KawaseData", UniformType.UNIFORM_BUFFER)
         .withSampler("Sampler0")
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final RenderPipeline UP_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(UP_PIPELINE_ID)
         .withVertexShader(UP_VERTEX_SHADER)
         .withFragmentShader(UP_FRAGMENT_SHADER)
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("KawaseData", UniformType.UNIFORM_BUFFER)
         .withSampler("Sampler0")
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   private static final Vector3f MODEL_OFFSET = new Vector3f(0.0F, 0.0F, 0.0F);
   private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   private static final int MAX_ITERATIONS = 8;
   private static final int MAX_PASSES = 17;
   private static final int UNIFORM_DATA_SIZE = 16;
   private GpuBuffer[] passUniformBuffers;
   private GpuBuffer dummyVertexBuffer;
   private ByteBuffer dataBuffer;
   private GpuTexture[] downTextures;
   private GpuTextureView[] downTextureViews;
   private GpuTexture[] upTextures;
   private GpuTextureView[] upTextureViews;
   private int[] downWidths;
   private int[] downHeights;
   private int[] upWidths;
   private int[] upHeights;
   private GpuTexture finalTexture;
   private GpuTextureView finalTextureView;
   private int lastWidth = 0;
   private int lastHeight = 0;
   private boolean initialized = false;

   private void ensureInitialized() {
      if (!this.initialized) {
         this.dataBuffer = MemoryUtil.memAlloc(16);
         ByteBuffer var1 = MemoryUtil.memAlloc(4);
         var1.putInt(0);
         var1.flip();
         this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "minecraft:kawase_dummy_vertex", 32, var1);
         MemoryUtil.memFree(var1);
         this.passUniformBuffers = new GpuBuffer[17];

         for (int var2 = 0; var2 < 17; var2++) {
            int var3 = var2;
            this.passUniformBuffers[var2] = RenderSystem.getDevice().createBuffer(() -> "minecraft:kawase_uniform_" + var3, 136, 16L);
         }

         this.downTextures = new GpuTexture[8];
         this.downTextureViews = new GpuTextureView[8];
         this.upTextures = new GpuTexture[8];
         this.upTextureViews = new GpuTextureView[8];
         this.downWidths = new int[8];
         this.downHeights = new int[8];
         this.upWidths = new int[8];
         this.upHeights = new int[8];
         this.initialized = true;
      }
   }

   private void ensureFramebuffers(int var1, int var2) {
      if (var1 != this.lastWidth || var2 != this.lastHeight) {
         this.cleanupFramebuffers();
         this.finalTexture = RenderSystem.getDevice().createTexture(() -> "minecraft:kawase_final", 13, GpuFormat.RGBA8_UNORM, var1, var2, 1, 1);
         this.finalTextureView = RenderSystem.getDevice().createTextureView(this.finalTexture);
         int var3 = var1;
         int var4 = var2;

         for (int var5 = 0; var5 < 8; var5++) {
            var3 = Math.max(1, var3 / 2);
            var4 = Math.max(1, var4 / 2);
            int var6 = var5;
            this.downWidths[var5] = var3;
            this.downHeights[var5] = var4;
            this.upWidths[var5] = var3;
            this.upHeights[var5] = var4;
            this.downTextures[var5] = RenderSystem.getDevice().createTexture(() -> "minecraft:kawase_down_" + var6, 13, GpuFormat.RGBA8_UNORM, var3, var4, 1, 1);
            this.downTextureViews[var5] = RenderSystem.getDevice().createTextureView(this.downTextures[var5]);
            this.upTextures[var5] = RenderSystem.getDevice().createTexture(() -> "minecraft:kawase_up_" + var6, 13, GpuFormat.RGBA8_UNORM, var3, var4, 1, 1);
            this.upTextureViews[var5] = RenderSystem.getDevice().createTextureView(this.upTextures[var5]);
         }

         this.lastWidth = var1;
         this.lastHeight = var2;
      }
   }

   private void cleanupFramebuffers() {
      if (this.finalTextureView != null) {
         this.finalTextureView.close();
         this.finalTextureView = null;
      }

      if (this.finalTexture != null) {
         this.finalTexture.close();
         this.finalTexture = null;
      }

      if (this.downTextureViews != null) {
         for (int var1 = 0; var1 < 8; var1++) {
            if (this.downTextureViews[var1] != null) {
               this.downTextureViews[var1].close();
               this.downTextureViews[var1] = null;
            }

            if (this.downTextures[var1] != null) {
               this.downTextures[var1].close();
               this.downTextures[var1] = null;
            }

            if (this.upTextureViews[var1] != null) {
               this.upTextureViews[var1].close();
               this.upTextureViews[var1] = null;
            }

            if (this.upTextures[var1] != null) {
               this.upTextures[var1].close();
               this.upTextures[var1] = null;
            }
         }
      }
   }

   public GpuTextureView blur(GpuTexture var1, GpuTextureView var2, int var3, int var4, int var5, float var6) {
      if (var1 == null || var2 == null) {
         LOGGER.warn("[Kawase] blur EARLY: texture null | tex={} view={} size={}x{}", new Object[]{var1, var2, var3, var4});
         return null;
      } else if (!var1.isClosed() && !var2.isClosed()) {
         this.ensureInitialized();
         this.ensureFramebuffers(var3, var4);
         var5 = Math.min(Math.max(var5, 1), 8);
         CommandEncoder var7 = RenderSystem.getDevice().createCommandEncoder();
         GpuSampler var8 = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
         GpuBufferSlice var9 = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
         GpuTextureView var10 = var2;
         int var11 = var3;
         int var12 = var4;
         int var13 = 0;

         for (int var14 = 0; var14 < var5; var14++) {
            GpuBuffer var15 = this.passUniformBuffers[var13++];
            this.writeUniform(var7, var15, var11, var12, var6);
            final int fi = var14;
            RenderPass var17 = var7.createRenderPass(() -> "minecraft:kawase_down_" + fi, this.downTextureViews[fi], Optional.empty());

            try {
               var17.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(DOWN_PIPELINE));
               var17.setVertexBuffer(0, this.dummyVertexBuffer.slice());
               var17.setUniform("Sampler0", var10, var8);
               RenderSystem.bindDefaultUniforms(var17);
               var17.setUniform("DynamicTransforms", var9);
               var17.setUniform("KawaseData", var15);
               var17.draw(6, 1, 0, 0);
            } catch (Throwable var25) {
               if (var17 != null) {
                  try {
                     var17.close();
                  } catch (Throwable var22) {
                     var25.addSuppressed(var22);
                  }
               }

               throw var25;
            }

            if (var17 != null) {
               var17.close();
            }

            var10 = this.downTextureViews[var14];
            var11 = this.downWidths[var14];
            var12 = this.downHeights[var14];
         }

         for (int var27 = var5 - 1; var27 >= 0; var27--) {
            GpuBuffer var29 = this.passUniformBuffers[var13++];
            this.writeUniform(var7, var29, var11, var12, var6);
            int var16 = var27;
            RenderPass var31 = var7.createRenderPass(() -> "minecraft:kawase_up_" + var16, this.upTextureViews[var16], Optional.empty());

            try {
               var31.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(UP_PIPELINE));
               var31.setVertexBuffer(0, this.dummyVertexBuffer.slice());
               var31.setUniform("Sampler0", var10, var8);
               RenderSystem.bindDefaultUniforms(var31);
               var31.setUniform("DynamicTransforms", var9);
               var31.setUniform("KawaseData", var29);
               var31.draw(6, 1, 0, 0);
            } catch (Throwable var24) {
               if (var31 != null) {
                  try {
                     var31.close();
                  } catch (Throwable var21) {
                     var24.addSuppressed(var21);
                  }
               }

               throw var24;
            }

            if (var31 != null) {
               var31.close();
            }

            var10 = this.upTextureViews[var27];
            var11 = this.upWidths[var27];
            var12 = this.upHeights[var27];
         }

         GpuBuffer var28 = this.passUniformBuffers[var13];
         this.writeUniform(var7, var28, var11, var12, var6);
         RenderPass var30 = var7.createRenderPass(() -> "minecraft:kawase_final", this.finalTextureView, Optional.empty());

         try {
            var30.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(UP_PIPELINE));
            var30.setVertexBuffer(0, this.dummyVertexBuffer.slice());
            var30.setUniform("Sampler0", var10, var8);
            RenderSystem.bindDefaultUniforms(var30);
            var30.setUniform("DynamicTransforms", var9);
            var30.setUniform("KawaseData", var28);
            var30.draw(6, 1, 0, 0);
         } catch (Throwable var23) {
            if (var30 != null) {
               try {
                  var30.close();
               } catch (Throwable var20) {
                  var23.addSuppressed(var20);
               }
            }

            throw var23;
         }

         if (var30 != null) {
            var30.close();
         }

         return this.finalTextureView;
      } else {
         LOGGER.warn("[Kawase] blur EARLY: texture CLOSED | texClosed={} viewClosed={} size={}x{}", new Object[]{var1.isClosed(), var2.isClosed(), var3, var4});
         return null;
      }
   }

   private void writeUniform(CommandEncoder var1, GpuBuffer var2, int var3, int var4, float var5) {
      this.dataBuffer.clear();
      this.dataBuffer.putFloat((float)var3);
      this.dataBuffer.putFloat((float)var4);
      this.dataBuffer.putFloat(var5);
      this.dataBuffer.putFloat(0.0F);
      this.dataBuffer.flip();
      var1.writeToBuffer(var2.slice(), this.dataBuffer);
   }

   public void close() {
      this.cleanupFramebuffers();
      if (this.passUniformBuffers != null) {
         for (GpuBuffer var4 : this.passUniformBuffers) {
            if (var4 != null) {
               var4.close();
            }
         }

         this.passUniformBuffers = null;
      }

      if (this.dummyVertexBuffer != null) {
         this.dummyVertexBuffer.close();
         this.dummyVertexBuffer = null;
      }

      if (this.dataBuffer != null) {
         MemoryUtil.memFree(this.dataBuffer);
         this.dataBuffer = null;
      }

      this.initialized = false;
   }
}
