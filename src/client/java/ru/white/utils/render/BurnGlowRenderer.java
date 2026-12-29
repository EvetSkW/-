package ru.white.utils.render;

import com.mojang.renderpearl.api.pipeline.BlendFactor;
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
import com.mojang.renderpearl.api.textures.GpuTextureView;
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

@Environment(EnvType.CLIENT)
public class BurnGlowRenderer {
   private static final BlendFunction REPLACE_BLEND = new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE, BlendFactor.ZERO);
   private static final BlendFunction ADDITIVE_BLEND = new BlendFunction(BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE);
   private static final RenderPipeline GLOW_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "pipeline/burn_glow"))
         .withVertexShader(Identifier.fromNamespaceAndPath("client", "core/burn_glow"))
         .withFragmentShader(Identifier.fromNamespaceAndPath("client", "core/burn_glow"))
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("BurnData", UniformType.UNIFORM_BUFFER)
         .withSampler("HandSampler")
         .withSampler("MaskSampler")
         .withBlend(REPLACE_BLEND)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final RenderPipeline TRAIL_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "pipeline/burn_trail"))
         .withVertexShader(Identifier.fromNamespaceAndPath("client", "core/burn_trail"))
         .withFragmentShader(Identifier.fromNamespaceAndPath("client", "core/burn_trail"))
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("BurnData", UniformType.UNIFORM_BUFFER)
         .withSampler("TrailSampler")
         .withSampler("GlowSampler")
         .withSampler("HandSampler")
         .withSampler("MaskSampler")
         .withBlend(REPLACE_BLEND)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final RenderPipeline COMPOSITE_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "pipeline/burn_composite"))
         .withVertexShader(Identifier.fromNamespaceAndPath("client", "core/burn_composite"))
         .withFragmentShader(Identifier.fromNamespaceAndPath("client", "core/burn_composite"))
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("BurnData", UniformType.UNIFORM_BUFFER)
         .withSampler("MaskSampler")
         .withSampler("GlowSampler")
         .withSampler("TrailSampler")
         .withBlend(ADDITIVE_BLEND)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   private static final Vector3f MODEL_OFFSET = new Vector3f(0.0F, 0.0F, 0.0F);
   private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   private static final int BUFFER_SIZE = 64;
   private GpuBuffer uniformBuffer;
   private GpuBuffer dummyVertexBuffer;
   private ByteBuffer dataBuffer;
   private boolean initialized = false;

   private void ensureInitialized() {
      if (!this.initialized) {
         this.dataBuffer = MemoryUtil.memAlloc(64);
         ByteBuffer var1 = MemoryUtil.memAlloc(4);
         var1.putInt(0);
         var1.flip();
         this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "minecraft:burn_dummy_vertex", 32, var1);
         MemoryUtil.memFree(var1);
         this.initialized = true;
      }
   }

   public void updateUniforms(
      int var1,
      int var2,
      boolean var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      int var12,
      float var13
   ) {
      this.ensureInitialized();
      this.dataBuffer.clear();
      float var14 = (float)(System.currentTimeMillis() % 100000L) / 1000.0F;
      this.dataBuffer.putFloat((float)var1);
      this.dataBuffer.putFloat((float)var2);
      this.dataBuffer.putFloat(var14);
      this.dataBuffer.putFloat(var3 ? 1.0F : 0.0F);
      this.dataBuffer.putFloat(var4);
      this.dataBuffer.putFloat(var5);
      this.dataBuffer.putFloat(var6);
      this.dataBuffer.putFloat(var7);
      this.dataBuffer.putFloat(var8);
      this.dataBuffer.putFloat(var9);
      this.dataBuffer.putFloat(var10);
      this.dataBuffer.putFloat(var11);
      this.dataBuffer.putFloat((float)(var12 >> 16 & 0xFF) / 255.0F);
      this.dataBuffer.putFloat((float)(var12 >> 8 & 0xFF) / 255.0F);
      this.dataBuffer.putFloat((float)(var12 & 0xFF) / 255.0F);
      this.dataBuffer.putFloat(var13);
      this.dataBuffer.flip();
      int var15 = this.dataBuffer.remaining();
      if (this.uniformBuffer == null || this.uniformBuffer.size() < (long)var15) {
         if (this.uniformBuffer != null) {
            this.uniformBuffer.close();
         }

         this.uniformBuffer = RenderSystem.getDevice().createBuffer(() -> "minecraft:burn_uniform", 136, (long)var15);
      }

      CommandEncoder var16 = RenderSystem.getDevice().createCommandEncoder();
      var16.writeToBuffer(this.uniformBuffer.slice(), this.dataBuffer);
   }

   public void renderGlow(GpuTextureView var1, GpuTextureView var2, GpuTextureView var3) {
      GpuSampler var4 = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
      CommandEncoder var5 = RenderSystem.getDevice().createCommandEncoder();
      GpuBufferSlice var6 = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
      RenderPass var7 = var5.createRenderPass(() -> "minecraft:burn_glow_pass", var1, Optional.of(new org.joml.Vector4f(0.0F, 0.0F, 0.0F, 0.0F)));

      try {
         var7.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(GLOW_PIPELINE));
         var7.setVertexBuffer(0, this.dummyVertexBuffer.slice());
         var7.setUniform("HandSampler", var2, var4);
         var7.setUniform("MaskSampler", var3, var4);
         RenderSystem.bindDefaultUniforms(var7);
         var7.setUniform("DynamicTransforms", var6);
         var7.setUniform("BurnData", this.uniformBuffer);
         var7.draw(6, 1, 0, 0);
      } catch (Throwable var11) {
         if (var7 != null) {
            try {
               var7.close();
            } catch (Throwable var10) {
               var11.addSuppressed(var10);
            }
         }

         throw var11;
      }

      if (var7 != null) {
         var7.close();
      }
   }

   public void renderTrail(GpuTextureView var1, GpuTextureView var2, GpuTextureView var3, GpuTextureView var4, GpuTextureView var5) {
      GpuSampler var6 = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
      CommandEncoder var7 = RenderSystem.getDevice().createCommandEncoder();
      GpuBufferSlice var8 = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
      RenderPass var9 = var7.createRenderPass(() -> "minecraft:burn_trail_pass", var1, Optional.of(new org.joml.Vector4f(0.0F, 0.0F, 0.0F, 0.0F)));

      try {
         var9.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(TRAIL_PIPELINE));
         var9.setVertexBuffer(0, this.dummyVertexBuffer.slice());
         var9.setUniform("TrailSampler", var2, var6);
         var9.setUniform("GlowSampler", var3, var6);
         var9.setUniform("HandSampler", var4, var6);
         var9.setUniform("MaskSampler", var5, var6);
         RenderSystem.bindDefaultUniforms(var9);
         var9.setUniform("DynamicTransforms", var8);
         var9.setUniform("BurnData", this.uniformBuffer);
         var9.draw(6, 1, 0, 0);
      } catch (Throwable var13) {
         if (var9 != null) {
            try {
               var9.close();
            } catch (Throwable var12) {
               var13.addSuppressed(var12);
            }
         }

         throw var13;
      }

      if (var9 != null) {
         var9.close();
      }
   }

   public void composite(GpuTextureView var1, GpuTextureView var2, GpuTextureView var3, GpuTextureView var4) {
      GpuSampler var5 = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
      CommandEncoder var6 = RenderSystem.getDevice().createCommandEncoder();
      GpuBufferSlice var7 = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
      RenderPass var8 = var6.createRenderPass(() -> "minecraft:burn_composite_pass", var1, Optional.empty());

      try {
         var8.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(COMPOSITE_PIPELINE));
         var8.setVertexBuffer(0, this.dummyVertexBuffer.slice());
         var8.setUniform("MaskSampler", var2, var5);
         var8.setUniform("GlowSampler", var3, var5);
         var8.setUniform("TrailSampler", var4, var5);
         RenderSystem.bindDefaultUniforms(var8);
         var8.setUniform("DynamicTransforms", var7);
         var8.setUniform("BurnData", this.uniformBuffer);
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

   public void close() {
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

      this.initialized = false;
   }
}
