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
public class ScanlinesShader {
   private static final Identifier PIPELINE_ID = Identifier.fromNamespaceAndPath("client", "pipeline/scanlines");
   private static final Identifier VERTEX_SHADER = Identifier.fromNamespaceAndPath("client", "core/scanlines");
   private static final Identifier FRAGMENT_SHADER = Identifier.fromNamespaceAndPath("client", "core/scanlines");
   private static final Vector3f MODEL_OFFSET = new Vector3f(0.0F, 0.0F, 0.0F);
   private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   private static final float FIXED_GUI_SCALE = 2.0F;
   private static final int BUFFER_SIZE = 64;
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(PIPELINE_ID)
         .withVertexShader(VERTEX_SHADER)
         .withFragmentShader(FRAGMENT_SHADER)
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("ScanLinesData", UniformType.UNIFORM_BUFFER)
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private GpuBuffer uniformBuffer;
   private GpuBuffer dummyVertexBuffer;
   private ByteBuffer dataBuffer;
   private boolean initialized;

   private void ensureInitialized() {
      if (!this.initialized) {
         this.dataBuffer = MemoryUtil.memAlloc(64);
         ByteBuffer var1 = MemoryUtil.memAlloc(4);
         var1.putInt(0);
         var1.flip();
         this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "client:scanlines_dummy_vertex", 32, var1);
         MemoryUtil.memFree(var1);
         this.initialized = true;
      }
   }

   public void draw(float var1, float var2, float var3, int var4, float var5, float var6, float var7, float var8, float var9) {
      if (!(var3 <= 0.01F) && !(var1 <= 0.0F) && !(var2 <= 0.0F) && !(var5 <= 0.0F)) {
         Minecraft var10 = Minecraft.getInstance();
         if (var10.gameRenderer.mainRenderTarget() != null) {
            this.ensureInitialized();
            RenderBatchManager.flushPending();
            float var11 = (float)(System.currentTimeMillis() % (long)Math.max(1.0F, var8)) / Math.max(1.0F, var8);
            this.dataBuffer.clear();
            this.dataBuffer.putFloat((float)var10.getWindow().getWidth() / 2.0F);
            this.dataBuffer.putFloat((float)var10.getWindow().getHeight() / 2.0F);
            this.dataBuffer.putFloat(var1);
            this.dataBuffer.putFloat(var2);
            this.dataBuffer.putFloat(var5);
            this.dataBuffer.putFloat(var6);
            this.dataBuffer.putFloat(var7);
            this.dataBuffer.putFloat(var9);
            this.dataBuffer.putFloat((float)(var4 >> 16 & 0xFF) / 255.0F);
            this.dataBuffer.putFloat((float)(var4 >> 8 & 0xFF) / 255.0F);
            this.dataBuffer.putFloat((float)(var4 & 0xFF) / 255.0F);
            this.dataBuffer.putFloat(Math.max(0.0F, Math.min(1.0F, var3)));
            this.dataBuffer.putFloat(var11);
            this.dataBuffer.putFloat(0.0F);
            this.dataBuffer.putFloat(0.0F);
            this.dataBuffer.putFloat(0.0F);
            this.dataBuffer.flip();
            this.uploadAndDraw(var10);
         }
      }
   }

   private void uploadAndDraw(Minecraft var1) {
      int var2 = this.dataBuffer.remaining();
      if (this.uniformBuffer == null || this.uniformBuffer.size() < (long)var2) {
         if (this.uniformBuffer != null) {
            this.uniformBuffer.close();
         }

         this.uniformBuffer = RenderSystem.getDevice().createBuffer(() -> "client:scanlines_uniform", 136, (long)var2);
      }

      CommandEncoder var3 = RenderSystem.getDevice().createCommandEncoder();
      var3.writeToBuffer(this.uniformBuffer.slice(), this.dataBuffer);
      GpuBufferSlice var4 = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
      RenderPass var5 = var3.createRenderPass(
         () -> "client:scanlines_pass", var1.gameRenderer.mainRenderTarget().getColorTextureView(), Optional.empty(), var1.gameRenderer.mainRenderTarget().getDepthTextureView(), OptionalDouble.empty()
      );

      try {
         var5.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(PIPELINE));
         var5.setVertexBuffer(0, this.dummyVertexBuffer.slice());
         RenderSystem.bindDefaultUniforms(var5);
         var5.setUniform("DynamicTransforms", var4);
         var5.setUniform("ScanLinesData", this.uniformBuffer);
         var5.draw(6, 1, 0, 0);
      } catch (Throwable var9) {
         if (var5 != null) {
            try {
               var5.close();
            } catch (Throwable var8) {
               var9.addSuppressed(var8);
            }
         }

         throw var9;
      }

      if (var5 != null) {
         var5.close();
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
