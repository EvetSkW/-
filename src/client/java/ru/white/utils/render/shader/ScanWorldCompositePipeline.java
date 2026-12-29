package ru.white.utils.render.shader;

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
import java.awt.Color;
import java.nio.ByteBuffer;
import java.util.OptionalInt;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

@Environment(EnvType.CLIENT)
public final class ScanWorldCompositePipeline {
   private static final Identifier PIPELINE_ID = Identifier.fromNamespaceAndPath("client", "pipeline/scanworld_composite");
   private static final Identifier SHADER_ID = Identifier.fromNamespaceAndPath("client", "core/scanworld_composite");
   private static final BlendFunction ADD_BLEND = new BlendFunction(BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ONE);
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(PIPELINE_ID)
         .withVertexShader(SHADER_ID)
         .withFragmentShader(SHADER_ID)
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("ScanData", UniformType.UNIFORM_BUFFER)
         .withSampler("DepthSampler")
         .withBlend(ADD_BLEND)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   private static final Vector3f MODEL_OFFSET = new Vector3f(0.0F, 0.0F, 0.0F);
   private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   private static final int BUFFER_SIZE = 256;
   private static final int UNIFORM_RING = 16;
   private GpuBuffer[] uniformBuffers;
   private int uniformRingIndex;
   private GpuBuffer dummyVertexBuffer;
   private ByteBuffer dataBuffer;
   private boolean initialized;

   private void ensureInitialized() {
      if (!this.initialized) {
         this.dataBuffer = MemoryUtil.memAlloc(256);
         ByteBuffer var1 = MemoryUtil.memAlloc(4);
         var1.putInt(0).flip();
         this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "client:scanworld_dummy_vertex", 32, var1);
         MemoryUtil.memFree(var1);
         this.uniformBuffers = new GpuBuffer[16];
         this.initialized = true;
      }
   }

   private GpuBuffer nextUniformBuffer() {
      GpuBuffer var1 = this.uniformBuffers[this.uniformRingIndex];
      if (var1 == null) {
         int var2 = this.uniformRingIndex;
         var1 = RenderSystem.getDevice().createBuffer(() -> "client:scanworld_uniform_" + var2, 136, 256L);
         this.uniformBuffers[this.uniformRingIndex] = var1;
      }

      this.uniformRingIndex = (this.uniformRingIndex + 1) % 16;
      return var1;
   }

   public void render(
      GpuTextureView var1,
      GpuTextureView var2,
      int var3,
      int var4,
      Vec3 var5,
      Vec3 var6,
      Matrix4f var7,
      Matrix4f var8,
      float var9,
      float var10,
      float var11,
      Color var12,
      Color var13,
      Color var14,
      Color var15
   ) {
      this.ensureInitialized();
      this.prepareUniformData(var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13, var14, var15);
      GpuBuffer var16 = this.nextUniformBuffer();
      CommandEncoder var17 = RenderSystem.getDevice().createCommandEncoder();
      var17.writeToBuffer(var16.slice(0L, (long)this.dataBuffer.remaining()), this.dataBuffer);
      GpuBufferSlice var18 = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
      GpuSampler var19 = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
      RenderPass var20 = var17.createRenderPass(() -> "client:scanworld_pass", var1, Optional.empty());

      try {
         var20.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(PIPELINE));
         var20.setVertexBuffer(0, this.dummyVertexBuffer.slice());
         var20.setUniform("DepthSampler", var2, var19);
         RenderSystem.bindDefaultUniforms(var20);
         var20.setUniform("DynamicTransforms", var18);
         var20.setUniform("ScanData", var16);
         var20.draw(6, 1, 0, 0);
      } catch (Throwable var24) {
         if (var20 != null) {
            try {
               var20.close();
            } catch (Throwable var23) {
               var24.addSuppressed(var23);
            }
         }

         throw var24;
      }

      if (var20 != null) {
         var20.close();
      }
   }

   private void prepareUniformData(
      int var1,
      int var2,
      Vec3 var3,
      Vec3 var4,
      Matrix4f var5,
      Matrix4f var6,
      float var7,
      float var8,
      float var9,
      Color var10,
      Color var11,
      Color var12,
      Color var13
   ) {
      this.dataBuffer.clear();
      putMatrix(this.dataBuffer, var5);
      putMatrix(this.dataBuffer, var6);
      this.dataBuffer.putFloat((float)var3.x);
      this.dataBuffer.putFloat((float)var3.y);
      this.dataBuffer.putFloat((float)var3.z);
      this.dataBuffer.putFloat(0.0F);
      this.dataBuffer.putFloat((float)var4.x);
      this.dataBuffer.putFloat((float)var4.y);
      this.dataBuffer.putFloat((float)var4.z);
      this.dataBuffer.putFloat(var7);
      putColor(this.dataBuffer, var10);
      putColor(this.dataBuffer, var11);
      putColor(this.dataBuffer, var12);
      putColor(this.dataBuffer, var13);
      this.dataBuffer.putFloat((float)var1);
      this.dataBuffer.putFloat((float)var2);
      this.dataBuffer.putFloat(var8);
      this.dataBuffer.putFloat((float)(System.currentTimeMillis() % 1000000L) / 1000.0F);
      this.dataBuffer.putFloat(var9);
      this.dataBuffer.putFloat(0.0F);
      this.dataBuffer.putFloat(0.0F);
      this.dataBuffer.putFloat(0.0F);
      this.dataBuffer.flip();
   }

   private static void putColor(ByteBuffer var0, Color var1) {
      var0.putFloat((float)var1.getRed() / 255.0F);
      var0.putFloat((float)var1.getGreen() / 255.0F);
      var0.putFloat((float)var1.getBlue() / 255.0F);
      var0.putFloat((float)var1.getAlpha() / 255.0F);
   }

   private static void putMatrix(ByteBuffer var0, Matrix4f var1) {
      var0.putFloat(var1.m00()).putFloat(var1.m01()).putFloat(var1.m02()).putFloat(var1.m03());
      var0.putFloat(var1.m10()).putFloat(var1.m11()).putFloat(var1.m12()).putFloat(var1.m13());
      var0.putFloat(var1.m20()).putFloat(var1.m21()).putFloat(var1.m22()).putFloat(var1.m23());
      var0.putFloat(var1.m30()).putFloat(var1.m31()).putFloat(var1.m32()).putFloat(var1.m33());
   }

   public void close() {
      if (this.uniformBuffers != null) {
         for (int var1 = 0; var1 < this.uniformBuffers.length; var1++) {
            if (this.uniformBuffers[var1] != null) {
               this.uniformBuffers[var1].close();
               this.uniformBuffers[var1] = null;
            }
         }

         this.uniformBuffers = null;
      }

      this.uniformRingIndex = 0;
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
