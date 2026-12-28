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
public class GlassCompositeRenderer {
   private static final Identifier PIPELINE_ID = Identifier.fromNamespaceAndPath("client", "pipeline/glass_composite");
   private static final Identifier VERTEX_SHADER = Identifier.fromNamespaceAndPath("client", "core/glass_composite");
   private static final Identifier FRAGMENT_SHADER = Identifier.fromNamespaceAndPath("client", "core/glass_composite");
   private static final BlendFunction REPLACE_BLEND = new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE, BlendFactor.ZERO);
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(PIPELINE_ID)
         .withVertexShader(VERTEX_SHADER)
         .withFragmentShader(FRAGMENT_SHADER)
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("GlassData", UniformType.UNIFORM_BUFFER)
         .withSampler("SceneSampler")
         .withSampler("BlurSampler")
         .withSampler("MaskSampler")
         .withBlend(REPLACE_BLEND)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   private static final Vector3f MODEL_OFFSET = new Vector3f(0.0F, 0.0F, 0.0F);
   private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   private static final int BUFFER_SIZE = 80;
   private GpuBuffer uniformBuffer;
   private GpuBuffer dummyVertexBuffer;
   private ByteBuffer dataBuffer;
   private boolean initialized = false;

   private void ensureInitialized() {
      if (!this.initialized) {
         this.dataBuffer = MemoryUtil.memAlloc(80);
         ByteBuffer var1 = MemoryUtil.memAlloc(4);
         var1.putInt(0);
         var1.flip();
         this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "minecraft:glass_composite_dummy_vertex", 32, var1);
         MemoryUtil.memFree(var1);
         this.initialized = true;
      }
   }

   public void composite(
      GpuTextureView var1,
      GpuTextureView var2,
      GpuTextureView var3,
      GpuTextureView var4,
      int var5,
      int var6,
      float var7,
      boolean var8,
      int var9,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14,
      float var15,
      float var16,
      float var17,
      float var18,
      float var19
   ) {
      this.ensureInitialized();
      this.prepareUniformData(var5, var6, var7, var8, var9, var10, var11, var12, var13, var14, var15, var16, var17, var18, var19);
      int var20 = this.dataBuffer.remaining();
      if (this.uniformBuffer == null || this.uniformBuffer.size() < (long)var20) {
         if (this.uniformBuffer != null) {
            this.uniformBuffer.close();
         }

         this.uniformBuffer = RenderSystem.getDevice().createBuffer(() -> "minecraft:glass_composite_uniform", 136, (long)var20);
      }

      CommandEncoder var21 = RenderSystem.getDevice().createCommandEncoder();
      var21.writeToBuffer(this.uniformBuffer.slice(), this.dataBuffer);
      GpuBufferSlice var22 = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
      GpuSampler var23 = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
      RenderPass var24 = var21.createRenderPass(() -> "minecraft:glass_composite_pass", var1, Optional.empty());

      try {
         var24.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(PIPELINE));
         var24.setVertexBuffer(0, this.dummyVertexBuffer.slice());
         var24.setUniform("SceneSampler", var2, var23);
         var24.setUniform("BlurSampler", var3, var23);
         var24.setUniform("MaskSampler", var4, var23);
         RenderSystem.bindDefaultUniforms(var24);
         var24.setUniform("DynamicTransforms", var22);
         var24.setUniform("GlassData", this.uniformBuffer);
         var24.draw(6, 1, 0, 0);
      } catch (Throwable var28) {
         if (var24 != null) {
            try {
               var24.close();
            } catch (Throwable var27) {
               var28.addSuppressed(var27);
            }
         }

         throw var28;
      }

      if (var24 != null) {
         var24.close();
      }
   }

   private void prepareUniformData(
      int var1,
      int var2,
      float var3,
      boolean var4,
      int var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14,
      float var15
   ) {
      this.dataBuffer.clear();
      this.dataBuffer.putFloat((float)var1);
      this.dataBuffer.putFloat((float)var2);
      this.dataBuffer.putFloat(var3);
      this.dataBuffer.putFloat(var4 ? 1.0F : 0.0F);
      float var16 = (float)(var5 >> 24 & 0xFF) / 255.0F;
      float var17 = (float)(var5 >> 16 & 0xFF) / 255.0F;
      float var18 = (float)(var5 >> 8 & 0xFF) / 255.0F;
      float var19 = (float)(var5 & 0xFF) / 255.0F;
      this.dataBuffer.putFloat(var17);
      this.dataBuffer.putFloat(var18);
      this.dataBuffer.putFloat(var19);
      this.dataBuffer.putFloat(var16);
      this.dataBuffer.putFloat(var6);
      this.dataBuffer.putFloat(var7);
      this.dataBuffer.putFloat(var8);
      this.dataBuffer.putFloat(0.0F);
      float var20 = (float)(System.currentTimeMillis() % 100000L) / 1000.0F;
      this.dataBuffer.putFloat(var20);
      this.dataBuffer.putFloat(var9);
      this.dataBuffer.putFloat(var10);
      this.dataBuffer.putFloat(var11);
      this.dataBuffer.putFloat(var12);
      this.dataBuffer.putFloat(var13);
      this.dataBuffer.putFloat(var14);
      this.dataBuffer.putFloat(var15);
      this.dataBuffer.flip();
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
