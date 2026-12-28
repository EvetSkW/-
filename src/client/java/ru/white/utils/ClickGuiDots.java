package ru.white.utils;

import ru.white.utils.render.RenderBatchManager;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

@Environment(EnvType.CLIENT)
public class ClickGuiDots {
   private static final Identifier PIPELINE_ID = Identifier.of("client", "pipeline/clickgui_dots");
   private static final Identifier VERTEX_SHADER = Identifier.of("client", "core/clickgui_dots");
   private static final Identifier FRAGMENT_SHADER = Identifier.of("client", "core/clickgui_dots");
   private static final Vector3f MODEL_OFFSET = new Vector3f(0.0F, 0.0F, 0.0F);
   private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   private static final float FIXED_GUI_SCALE = 2.0F;
   private static final int BUFFER_SIZE = 80;
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET})
         .withLocation(PIPELINE_ID)
         .withVertexShader(VERTEX_SHADER)
         .withFragmentShader(FRAGMENT_SHADER)
         .withVertexFormat(VertexFormats.EMPTY, DrawMode.TRIANGLES)
         .withUniform("ClickGuiDotsData", UniformType.UNIFORM_BUFFER)
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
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
         this.dataBuffer = MemoryUtil.memAlloc(80);
         ByteBuffer var1 = MemoryUtil.memAlloc(4);
         var1.putInt(0);
         var1.flip();
         this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "client:clickgui_dots_dummy_vertex", 32, var1);
         MemoryUtil.memFree(var1);
         this.initialized = true;
      }
   }

   public void draw(float var1, float var2, float var3, int var4, int var5) {
      if (!(var3 <= 0.01F)) {
         MinecraftClient var6 = MinecraftClient.getInstance();
         if (var6.getFramebuffer() != null) {
            this.ensureInitialized();
            RenderBatchManager.flushPending();
            int var7 = var6.getWindow().getFramebufferWidth();
            int var8 = var6.getWindow().getFramebufferHeight();
            float var9 = (float)var7 / 2.0F;
            float var10 = (float)var8 / 2.0F;
            this.dataBuffer.clear();
            this.dataBuffer.putFloat(0.0F);
            this.dataBuffer.putFloat(0.0F);
            this.dataBuffer.putFloat(var9);
            this.dataBuffer.putFloat(var10);
            this.dataBuffer.putFloat(var9);
            this.dataBuffer.putFloat(var10);
            this.dataBuffer.putFloat(2.0F);
            this.dataBuffer.putFloat(var3);
            this.dataBuffer.putFloat(var1);
            this.dataBuffer.putFloat(var2);
            this.dataBuffer.putFloat((float)(System.currentTimeMillis() % 100000L) / 1000.0F);
            this.dataBuffer.putFloat(0.0F);
            this.putColor(var4, var3);
            this.putColor(var5, var3);
            this.dataBuffer.flip();
            this.uploadAndDraw(var6);
         }
      }
   }

   private void putColor(int var1, float var2) {
      this.dataBuffer.putFloat((float)(var1 >> 16 & 0xFF) / 255.0F);
      this.dataBuffer.putFloat((float)(var1 >> 8 & 0xFF) / 255.0F);
      this.dataBuffer.putFloat((float)(var1 & 0xFF) / 255.0F);
      this.dataBuffer.putFloat((float)(var1 >> 24 & 0xFF) / 255.0F * var2);
   }

   private void uploadAndDraw(MinecraftClient var1) {
      int var2 = this.dataBuffer.remaining();
      if (this.uniformBuffer == null || this.uniformBuffer.size() < (long)var2) {
         if (this.uniformBuffer != null) {
            this.uniformBuffer.close();
         }

         this.uniformBuffer = RenderSystem.getDevice().createBuffer(() -> "client:clickgui_dots_uniform", 136, (long)var2);
      }

      CommandEncoder var3 = RenderSystem.getDevice().createCommandEncoder();
      var3.writeToBuffer(this.uniformBuffer.slice(), this.dataBuffer);
      GpuBufferSlice var4 = RenderSystem.getDynamicUniforms().write(RenderSystem.getModelViewMatrix(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
      RenderPass var5 = var3.createRenderPass(
         () -> "client:clickgui_dots_pass", var1.getFramebuffer().getColorAttachmentView(), OptionalInt.empty(), var1.getFramebuffer().getDepthAttachmentView(), OptionalDouble.empty()
      );

      try {
         var5.setPipeline(PIPELINE);
         var5.setVertexBuffer(0, this.dummyVertexBuffer);
         RenderSystem.bindDefaultUniforms(var5);
         var5.setUniform("DynamicTransforms", var4);
         var5.setUniform("ClickGuiDotsData", this.uniformBuffer);
         var5.draw(0, 6);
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
