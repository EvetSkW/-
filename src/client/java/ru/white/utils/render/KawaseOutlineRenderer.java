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

@Environment(EnvType.CLIENT)
public class KawaseOutlineRenderer {
   private static final int MIP_LEVELS = 3;
   private static final Identifier DOWN_PIPELINE_ID = Identifier.fromNamespaceAndPath("client", "pipeline/glass_outline_down");
   private static final Identifier DOWN_VSH = Identifier.fromNamespaceAndPath("client", "core/glass_outline");
   private static final Identifier DOWN_FSH = Identifier.fromNamespaceAndPath("client", "core/glass_outline_down");
   private static final Identifier UP_PIPELINE_ID = Identifier.fromNamespaceAndPath("client", "pipeline/glass_outline_up");
   private static final Identifier UP_VSH = Identifier.fromNamespaceAndPath("client", "core/glass_outline");
   private static final Identifier UP_FSH = Identifier.fromNamespaceAndPath("client", "core/glass_outline_up");
   private static final Identifier COMBINE_PIPELINE_ID = Identifier.fromNamespaceAndPath("client", "pipeline/glass_outline_combine");
   private static final Identifier COMBINE_VSH = Identifier.fromNamespaceAndPath("client", "core/glass_outline");
   private static final Identifier COMBINE_FSH = Identifier.fromNamespaceAndPath("client", "core/glass_outline_combine");
   private static final RenderPipeline DOWN_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(DOWN_PIPELINE_ID)
         .withVertexShader(DOWN_VSH)
         .withFragmentShader(DOWN_FSH)
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("KawaseOutlineData", UniformType.UNIFORM_BUFFER)
         .withSampler("Sampler0")
         .withBlend(BlendFunction.LIGHTNING)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final RenderPipeline UP_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(UP_PIPELINE_ID)
         .withVertexShader(UP_VSH)
         .withFragmentShader(UP_FSH)
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("KawaseOutlineData", UniformType.UNIFORM_BUFFER)
         .withSampler("Sampler0")
         .withBlend(BlendFunction.LIGHTNING)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final RenderPipeline COMBINE_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(COMBINE_PIPELINE_ID)
         .withVertexShader(COMBINE_VSH)
         .withFragmentShader(COMBINE_FSH)
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("OutlineData", UniformType.UNIFORM_BUFFER)
         .withSampler("maskTexture")
         .withSampler("glowTexture")
         .withSampler("sceneTexture")
         .withBlend(BlendFunction.LIGHTNING)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   private static final Vector3f MODEL_OFFSET = new Vector3f(0.0F, 0.0F, 0.0F);
   private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   private final GpuTexture[] mipTextures = new GpuTexture[3];
   private final GpuTextureView[] mipViews = new GpuTextureView[3];
   private final int[] mipWidths = new int[3];
   private final int[] mipHeights = new int[3];
   private static final int MAX_FRIEND_RECTS = 8;
   private GpuBuffer kawaseBuffer;
   private GpuBuffer combineBuffer;
   private GpuBuffer dummyVertexBuffer;
   private ByteBuffer kawaseData;
   private ByteBuffer combineData;
   private boolean initialized = false;
   private int lastWidth = 0;
   private int lastHeight = 0;
   private boolean shimmerEnabled = true;
   private float shimmerWidth = 0.04F;
   private float shimmerPeriodSec = 5.0F;
   private final float[] friendRects = new float[32];
   private int friendCount = 0;

   public void setShimmerEnabled(boolean var1) {
      this.shimmerEnabled = var1;
   }

   public void setShimmerWidth(float var1) {
      this.shimmerWidth = Math.max(0.005F, var1);
   }

   public void setShimmerPeriodSec(float var1) {
      this.shimmerPeriodSec = Math.max(0.5F, var1);
   }

   public void setFriendRects(float[] var1, int var2) {
      this.friendCount = Math.min(var2, 8);
      System.arraycopy(var1, 0, this.friendRects, 0, this.friendCount * 4);
   }

   private void ensureInitialized() {
      if (!this.initialized) {
         this.kawaseData = MemoryUtil.memAlloc(16);
         this.combineData = MemoryUtil.memAlloc(208);
         ByteBuffer var1 = MemoryUtil.memAlloc(4);
         var1.putInt(0);
         var1.flip();
         this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "minecraft:glass_outline_dummy_vertex", 32, var1);
         MemoryUtil.memFree(var1);
         this.kawaseBuffer = RenderSystem.getDevice().createBuffer(() -> "minecraft:glass_outline_kawase_ubo", 136, 16L);
         this.combineBuffer = RenderSystem.getDevice().createBuffer(() -> "minecraft:glass_outline_combine_ubo", 136, 208L);
         this.initialized = true;
      }
   }

   private void ensureMips(int var1, int var2) {
      if (var1 != this.lastWidth || var2 != this.lastHeight || this.mipTextures[0] == null) {
         this.cleanupMips();
         int var3 = var1;
         int var4 = var2;

         for (int var5 = 0; var5 < 3; var5++) {
            var3 = Math.max(1, var3 / 2);
            var4 = Math.max(1, var4 / 2);
            this.mipWidths[var5] = var3;
            this.mipHeights[var5] = var4;
            int var8 = var5;
            this.mipTextures[var5] = RenderSystem.getDevice()
               .createTexture(() -> "minecraft:glass_outline_mip_" + var8, 12, GpuFormat.RGBA8_UNORM, var3, var4, 1, 1);
            this.mipViews[var5] = RenderSystem.getDevice().createTextureView(this.mipTextures[var5]);
         }

         this.lastWidth = var1;
         this.lastHeight = var2;
      }
   }

   private void cleanupMips() {
      for (int var1 = 0; var1 < 3; var1++) {
         if (this.mipViews[var1] != null) {
            this.mipViews[var1].close();
            this.mipViews[var1] = null;
         }

         if (this.mipTextures[var1] != null) {
            this.mipTextures[var1].close();
            this.mipTextures[var1] = null;
         }
      }
   }

   private void writeKawaseUbo(CommandEncoder var1, float var2, float var3, float var4) {
      this.kawaseData.clear();
      this.kawaseData.putFloat(var2);
      this.kawaseData.putFloat(var3);
      this.kawaseData.putFloat(var4);
      this.kawaseData.putFloat(0.0F);
      this.kawaseData.flip();
      var1.writeToBuffer(this.kawaseBuffer.slice(), this.kawaseData);
   }

   private void writeCombineUbo(CommandEncoder var1, int var2, int var3, int var4, int var5, int var6, int var7, float var8, boolean var9, float var10) {
      this.combineData.clear();
      this.putColor(var4);
      this.putColor(var5);
      this.combineData.putFloat(1.0F / (float)var2);
      this.combineData.putFloat(1.0F / (float)var3);
      this.combineData.putFloat((float)var6);
      this.combineData.putFloat((float)this.friendCount);
      this.combineData.putFloat((float)var7);
      this.combineData.putFloat(0.0F);
      this.combineData.putFloat(var8);
      this.combineData.putFloat(this.shimmerEnabled ? 1.0F : 0.0F);
      this.combineData.putFloat(this.shimmerWidth);
      this.combineData.putFloat(var9 ? 1.0F : 0.0F);
      this.combineData.putFloat(var10);
      this.combineData.putFloat(0.0F);

      for (int var11 = 0; var11 < 8; var11++) {
         int var12 = var11 * 4;
         if (var11 < this.friendCount) {
            this.combineData.putFloat(this.friendRects[var12]);
            this.combineData.putFloat(this.friendRects[var12 + 1]);
            this.combineData.putFloat(this.friendRects[var12 + 2]);
            this.combineData.putFloat(this.friendRects[var12 + 3]);
         } else {
            this.combineData.putFloat(0.0F);
            this.combineData.putFloat(0.0F);
            this.combineData.putFloat(0.0F);
            this.combineData.putFloat(0.0F);
         }
      }

      this.combineData.flip();
      var1.writeToBuffer(this.combineBuffer.slice(), this.combineData);
   }

   private void putColor(int var1) {
      this.combineData.putFloat((float)(var1 >> 16 & 0xFF) / 255.0F);
      this.combineData.putFloat((float)(var1 >> 8 & 0xFF) / 255.0F);
      this.combineData.putFloat((float)(var1 & 0xFF) / 255.0F);
      this.combineData.putFloat((float)(var1 >> 24 & 0xFF) / 255.0F);
   }

   public void renderOutline(GpuTextureView var1, GpuTextureView var2, int var3, int var4, float var5, int var6, int var7, int var8, int var9) {
      this.renderOutline(var1, var2, var3, var4, var5, var6, var7, var8, var9, var1, false);
   }

   public void renderOutline(
      GpuTextureView var1, GpuTextureView var2, int var3, int var4, float var5, int var6, int var7, int var8, int var9, GpuTextureView var10, boolean var11
   ) {
      this.ensureInitialized();
      this.ensureMips(var3, var4);
      CommandEncoder var12 = RenderSystem.getDevice().createCommandEncoder();
      GpuSampler var13 = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
      GpuTextureView var14 = var1;
      int var15 = var3;
      int var16 = var4;

      for (int var17 = 0; var17 < 3; var17++) {
         this.writeKawaseUbo(var12, 0.5F / (float)var15, 0.5F / (float)var16, 1.0F);
         GpuBufferSlice var18 = RenderSystem.getDynamicUniforms()
            .writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
         GpuTextureView var19 = var14;
         final int fi2 = var17;
         RenderPass var21 = var12.createRenderPass(() -> "minecraft:glass_outline_down_" + fi2, this.mipViews[fi2], Optional.of(new org.joml.Vector4f(0.0F, 0.0F, 0.0F, 0.0F)));

         try {
            var21.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(DOWN_PIPELINE));
            var21.setVertexBuffer(0, this.dummyVertexBuffer.slice());
            var21.setUniform("Sampler0", var19, var13);
            RenderSystem.bindDefaultUniforms(var21);
            var21.setUniform("DynamicTransforms", var18);
            var21.setUniform("KawaseOutlineData", this.kawaseBuffer);
            var21.draw(6, 1, 0, 0);
         } catch (Throwable var30) {
            if (var21 != null) {
               try {
                  var21.close();
               } catch (Throwable var27) {
                  var30.addSuppressed(var27);
               }
            }

            throw var30;
         }

         if (var21 != null) {
            var21.close();
         }

         var14 = this.mipViews[var17];
         var15 = this.mipWidths[var17];
         var16 = this.mipHeights[var17];
      }

      for (int var31 = 2; var31 > 0; var31--) {
         float var33 = Math.max(0.5F, var5 / 4.0F);
         float var34 = Math.min(var33, 4.0F);
         this.writeKawaseUbo(var12, 0.5F / (float)this.mipWidths[var31], 0.5F / (float)this.mipHeights[var31], var34);
         GpuBufferSlice var20 = RenderSystem.getDynamicUniforms()
            .writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
         int var37 = var31;
         RenderPass var22 = var12.createRenderPass(() -> "minecraft:glass_outline_up_" + (var37 - 1), this.mipViews[var37 - 1], Optional.of(new org.joml.Vector4f(0.0F, 0.0F, 0.0F, 0.0F)));

         try {
            var22.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(UP_PIPELINE));
            var22.setVertexBuffer(0, this.dummyVertexBuffer.slice());
            var22.setUniform("Sampler0", this.mipViews[var37], var13);
            RenderSystem.bindDefaultUniforms(var22);
            var22.setUniform("DynamicTransforms", var20);
            var22.setUniform("KawaseOutlineData", this.kawaseBuffer);
            var22.draw(6, 1, 0, 0);
         } catch (Throwable var29) {
            if (var22 != null) {
               try {
                  var22.close();
               } catch (Throwable var26) {
                  var29.addSuppressed(var26);
               }
            }

            throw var29;
         }

         if (var22 != null) {
            var22.close();
         }
      }

      long var32 = (long)(this.shimmerPeriodSec * 1000.0F);
      float var35 = (float)(System.currentTimeMillis() % var32) / (float)var32;
      float var36 = Math.max(8.0F, var5 + (float)var6 + 6.0F);
      this.writeCombineUbo(var12, var3, var4, var8, var9, var6, var7, var35, var11, var36);
      GpuBufferSlice var38 = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
      RenderPass var39 = var12.createRenderPass(() -> "minecraft:glass_outline_combine", var2, Optional.empty());

      try {
         var39.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(COMBINE_PIPELINE));
         var39.setVertexBuffer(0, this.dummyVertexBuffer.slice());
         var39.setUniform("maskTexture", var1, var13);
         var39.setUniform("glowTexture", this.mipViews[0], var13);
         var39.setUniform("sceneTexture", var10, var13);
         RenderSystem.bindDefaultUniforms(var39);
         var39.setUniform("DynamicTransforms", var38);
         var39.setUniform("OutlineData", this.combineBuffer);
         var39.draw(6, 1, 0, 0);
      } catch (Throwable var28) {
         if (var39 != null) {
            try {
               var39.close();
            } catch (Throwable var25) {
               var28.addSuppressed(var25);
            }
         }

         throw var28;
      }

      if (var39 != null) {
         var39.close();
      }
   }

   public void close() {
      this.cleanupMips();
      if (this.kawaseBuffer != null) {
         this.kawaseBuffer.close();
         this.kawaseBuffer = null;
      }

      if (this.combineBuffer != null) {
         this.combineBuffer.close();
         this.combineBuffer = null;
      }

      if (this.dummyVertexBuffer != null) {
         this.dummyVertexBuffer.close();
         this.dummyVertexBuffer = null;
      }

      if (this.kawaseData != null) {
         MemoryUtil.memFree(this.kawaseData);
         this.kawaseData = null;
      }

      if (this.combineData != null) {
         MemoryUtil.memFree(this.combineData);
         this.combineData = null;
      }

      this.initialized = false;
      this.lastWidth = 0;
      this.lastHeight = 0;
   }
}
