package ru.white.utils.render;

import ru.white.MoluchClient;
import ru.white.utils.animation.AnimationState;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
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
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryUtil;

@Environment(EnvType.CLIENT)
public class GpuBlurPipeline implements RenderBatchManager.MoluchClient {
   private static final Identifier PIPELINE_ID = Identifier.fromNamespaceAndPath("client", "pipeline/blur");
   private static final Identifier VERTEX_SHADER = Identifier.fromNamespaceAndPath("client", "core/blur");
   private static final Identifier FRAGMENT_SHADER = Identifier.fromNamespaceAndPath("client", "core/blur");
   private static final float FIXED_GUI_SCALE = 2.0F;
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(PIPELINE_ID)
         .withVertexShader(VERTEX_SHADER)
         .withFragmentShader(FRAGMENT_SHADER)
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("BlurData", UniformType.UNIFORM_BUFFER)
         .withSampler("Sampler0")
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final int BUFFER_SIZE = 128;
   private static final int UNIFORM_RING = 64;
   private GpuBuffer[] uniformBuffers;
   private int uniformRingIndex = 0;
   private GpuBuffer dummyVertexBuffer;
   private ByteBuffer dataBuffer;
   private boolean initialized = false;
   private final ArrayList<GpuBuffer> pendingDraws = new ArrayList<>();

   private int getFixedScaledWidth() {
      Minecraft var1 = Minecraft.getInstance();
      return var1 != null && var1.getWindow() != null ? (int)Math.ceil((double)var1.getWindow().getWidth() / 2.0) : 960;
   }

   private int getFixedScaledHeight() {
      Minecraft var1 = Minecraft.getInstance();
      return var1 != null && var1.getWindow() != null ? (int)Math.ceil((double)var1.getWindow().getHeight() / 2.0) : 540;
   }

   private void ensureInitialized() {
      if (!this.initialized) {
         this.dataBuffer = MemoryUtil.memAlloc(128);
         ByteBuffer var1 = MemoryUtil.memAlloc(4);
         var1.putInt(0);
         var1.flip();
         this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "client:blur_vertex", 32, var1);
         MemoryUtil.memFree(var1);
         this.uniformBuffers = new GpuBuffer[64];
         this.initialized = true;
      }
   }

   private GpuBuffer nextUniformBuffer() {
      GpuBuffer var1 = this.uniformBuffers[this.uniformRingIndex];
      if (var1 == null) {
         int var2 = this.uniformRingIndex;
         var1 = RenderSystem.getDevice().createBuffer(() -> "client:blur_uniform_" + var2, 136, 128L);
         this.uniformBuffers[this.uniformRingIndex] = var1;
      }

      this.uniformRingIndex = (this.uniformRingIndex + 1) % 64;
      return var1;
   }

   public void drawBlur(float var1, float var2, float var3, float var4, float var5, float[] var6, int var7) {
      this.drawBlur(var1, var2, var3, var4, var5, var6, var7, 0.0F, 0.0F, 0.0F, 0.0F);
   }

   public void drawGlassBlur(
      float var1, float var2, float var3, float var4, float var5, float[] var6, int var7, float var8, float var9, float var10, float var11
   ) {
      this.drawBlur(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11);
   }

   private void drawBlur(float var1, float var2, float var3, float var4, float var5, float[] var6, int var7, float var8, float var9, float var10, float var11) {
      ScreenBlur.markUsed();
      if (ScreenBlur.isReady()) {
         Minecraft var12 = Minecraft.getInstance();
         if (var12.gameRenderer.mainRenderTarget() != null) {
            this.ensureInitialized();
            int var13 = ScreenBlur.getCachedWidth();
            int var14 = ScreenBlur.getCachedHeight();
            int var15 = this.getFixedScaledWidth();
            int var16 = this.getFixedScaledHeight();
            this.prepareUniformData(var1, var2, var3, var4, (float)var15, (float)var16, var13, var14, 2.0F, var5, var6, var7, var8, var9, var10, var11);
            GpuBuffer var17 = this.nextUniformBuffer();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(var17.slice(0L, (long)this.dataBuffer.remaining()), this.dataBuffer);
            this.pendingDraws.add(var17);
            if (RenderBatchManager.isEnabled()) {
               RenderBatchManager.register(this);
               if (this.pendingDraws.size() >= 64) {
                  RenderBatchManager.drawImmediate(this);
               }
            } else {
               RenderBatchManager.flushPending();
               RenderBatchManager.drawImmediate(this);
            }
         }
      }
   }

   @Override
   public int batchLayer() {
      return -1;
   }

   @Override
   public void uploadBatch(CommandEncoder var1) {
   }

   @Override
   public void drawBatch(RenderPass var1) {
      if (!this.pendingDraws.isEmpty()) {
         if (!ScreenBlur.isReady()) {
            this.pendingDraws.clear();
         } else {
            GpuSampler var2 = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
            var1.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(PIPELINE));
            var1.setVertexBuffer(0, this.dummyVertexBuffer.slice());
            var1.setUniform("Sampler0", ScreenBlur.getBlurredView(), var2);

            for (GpuBuffer var4 : this.pendingDraws) {
               var1.setUniform("BlurData", var4);
               var1.draw(6, 1, 0, 0);
            }

            this.pendingDraws.clear();
         }
      }
   }

   @Override
   public void discardBatch() {
      this.pendingDraws.clear();
   }

   public void flush() {
      if (!this.pendingDraws.isEmpty()) {
         RenderBatchManager.drawImmediate(this);
      }
   }

   private void prepareUniformData(
      float var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      int var7,
      int var8,
      float var9,
      float var10,
      float[] var11,
      int var12,
      float var13,
      float var14,
      float var15,
      float var16
   ) {
      this.dataBuffer.clear();
      this.dataBuffer.putFloat(var1);
      this.dataBuffer.putFloat(var2);
      this.dataBuffer.putFloat(var3);
      this.dataBuffer.putFloat(var4);
      this.dataBuffer.putFloat(var5);
      this.dataBuffer.putFloat(var6);
      this.dataBuffer.putFloat(var9);
      this.dataBuffer.putFloat(var10);
      this.dataBuffer.putFloat((float)var7);
      this.dataBuffer.putFloat((float)var8);
      this.dataBuffer.putFloat(0.0F);
      this.dataBuffer.putFloat(0.0F);
      this.dataBuffer.putFloat(var11[0]);
      this.dataBuffer.putFloat(var11[1]);
      this.dataBuffer.putFloat(var11[2]);
      this.dataBuffer.putFloat(var11[3]);
      float var17 = (float)(var12 >> 24 & 0xFF) / 255.0F * AnimationState.alpha();
      float var18 = (float)(var12 >> 16 & 0xFF) / 255.0F;
      float var19 = (float)(var12 >> 8 & 0xFF) / 255.0F;
      float var20 = (float)(var12 & 0xFF) / 255.0F;
      this.dataBuffer.putFloat(var18);
      this.dataBuffer.putFloat(var19);
      this.dataBuffer.putFloat(var20);
      this.dataBuffer.putFloat(var17);
      this.dataBuffer.putFloat(Math.max(0.0F, var13));
      this.dataBuffer.putFloat(Math.max(0.0F, var14));
      this.dataBuffer.putFloat(Math.max(0.0F, var15));
      this.dataBuffer.putFloat(Math.max(0.0F, var16));
      this.dataBuffer.flip();
   }

   public void close() {
      this.pendingDraws.clear();
      if (this.uniformBuffers != null) {
         for (GpuBuffer var4 : this.uniformBuffers) {
            if (var4 != null) {
               var4.close();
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

