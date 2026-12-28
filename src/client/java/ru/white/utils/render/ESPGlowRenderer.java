package ru.white.utils.render;

import ru.white.MoluchClient;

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
public class ESPGlowRenderer {
   private static final int MAX_MIPS = 5;
   private static final int UBO_SIZE = 128;
   private static final Identifier VSH = Identifier.fromNamespaceAndPath("client", "core/shader_esp_glow");
   private static final RenderPipeline DOWN_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "pipeline/shader_esp_down"))
         .withVertexShader(VSH)
         .withFragmentShader(Identifier.fromNamespaceAndPath("client", "core/shader_esp_down"))
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("EspKawaseData", UniformType.UNIFORM_BUFFER)
         .withSampler("Sampler0")
         .withBlend(BlendFunction.LIGHTNING)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final RenderPipeline UP_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "pipeline/shader_esp_up"))
         .withVertexShader(VSH)
         .withFragmentShader(Identifier.fromNamespaceAndPath("client", "core/shader_esp_up"))
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("EspKawaseData", UniformType.UNIFORM_BUFFER)
         .withSampler("Sampler0")
         .withBlend(BlendFunction.LIGHTNING)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final RenderPipeline COMBINE_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "pipeline/shader_esp_combine"))
         .withVertexShader(VSH)
         .withFragmentShader(Identifier.fromNamespaceAndPath("client", "core/shader_esp_combine"))
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("EspData", UniformType.UNIFORM_BUFFER)
         .withSampler("maskTexture")
         .withSampler("glowTexture")
         .withBlend(BlendFunction.LIGHTNING)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   private static final Vector3f MODEL_OFFSET = new Vector3f(0.0F, 0.0F, 0.0F);
   private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   private final GpuTexture[] mipTextures = new GpuTexture[5];
   private final GpuTextureView[] mipViews = new GpuTextureView[5];
   private final int[] mipWidths = new int[5];
   private final int[] mipHeights = new int[5];
   private GpuBuffer kawaseBuffer;
   private GpuBuffer espBuffer;
   private GpuBuffer dummyVertexBuffer;
   private ByteBuffer kawaseData;
   private ByteBuffer espData;
   private boolean initialized = false;
   private int lastWidth = 0;
   private int lastHeight = 0;

   private void ensureInitialized() {
      if (!this.initialized) {
         this.kawaseData = MemoryUtil.memAlloc(16);
         this.espData = MemoryUtil.memAlloc(128);
         ByteBuffer var1 = MemoryUtil.memAlloc(4);
         var1.putInt(0);
         var1.flip();
         this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "minecraft:shader_esp_dummy_vertex", 32, var1);
         MemoryUtil.memFree(var1);
         this.kawaseBuffer = RenderSystem.getDevice().createBuffer(() -> "minecraft:shader_esp_kawase_ubo", 136, 16L);
         this.espBuffer = RenderSystem.getDevice().createBuffer(() -> "minecraft:shader_esp_ubo", 136, 128L);
         this.initialized = true;
      }
   }

   private void ensureMips(int var1, int var2) {
      if (var1 != this.lastWidth || var2 != this.lastHeight || this.mipTextures[0] == null) {
         this.cleanupMips();
         int var3 = var1;
         int var4 = var2;

         for (int var5 = 0; var5 < 5; var5++) {
            var3 = Math.max(1, var3 / 2);
            var4 = Math.max(1, var4 / 2);
            this.mipWidths[var5] = var3;
            this.mipHeights[var5] = var4;
            int var8 = var5;
            this.mipTextures[var5] = RenderSystem.getDevice()
               .createTexture(() -> "minecraft:shader_esp_mip_" + var8, 12, GpuFormat.RGBA8_UNORM, var3, var4, 1, 1);
            this.mipViews[var5] = RenderSystem.getDevice().createTextureView(this.mipTextures[var5]);
         }

         this.lastWidth = var1;
         this.lastHeight = var2;
      }
   }

   private void cleanupMips() {
      for (int var1 = 0; var1 < 5; var1++) {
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

   private void writeEspUbo(CommandEncoder var1, int var2, int var3, ESPGlowRenderer.MoluchClient var4, float var5) {
      this.espData.clear();
      this.putRgb(var4.color);
      this.espData.putFloat(clamp(var4.opacity, 0.0F, 1.0F));
      this.putRgb(var4.friendColor);
      this.espData.putFloat(var4.friendEnabled ? 1.0F : 0.0F);
      this.espData.putFloat(1.0F / (float)var2);
      this.espData.putFloat(1.0F / (float)var3);
      this.espData.putFloat((float)Math.max(0, Math.min(5, var4.outlineWidth)));
      this.espData.putFloat((float)var4.outlineMode);
      this.espData.putFloat(Math.max(0.0F, var4.glowStrength));
      this.espData.putFloat(Math.max(0.05F, var4.glowFalloff));
      this.espData.putFloat(Math.max(0.0F, var4.fillOpacity));
      this.espData.putFloat(Math.max(0.0F, var4.innerGlow));
      this.espData.putFloat(Math.max(0.0F, var4.outlineStrength));
      this.espData.putFloat(clamp(var4.outlineWhite, 0.0F, 1.0F));
      this.espData.putFloat(var4.glowEnabled ? 1.0F : 0.0F);
      this.espData.putFloat(var4.fillEnabled ? 1.0F : 0.0F);
      this.espData.putFloat(phase(var4.shimmerPeriodSec));
      this.espData.putFloat(var4.shimmerEnabled ? 1.0F : 0.0F);
      this.espData.putFloat(Math.max(0.005F, var4.shimmerWidth));
      this.espData.putFloat(Math.max(0.0F, var4.shimmerBrightness));
      this.espData.putFloat(var4.pulseEnabled ? clamp(var4.pulseAmount, 0.0F, 1.0F) : 0.0F);
      this.espData.putFloat(phase(1.0F / Math.max(0.05F, var4.pulseSpeed)));
      this.espData.putFloat(Math.max(0.0F, var4.saturation));
      this.espData.putFloat(var4.outlineEnabled ? 1.0F : 0.0F);
      this.espData.putFloat(var5);
      this.espData.putFloat(0.0F);
      this.espData.putFloat(0.0F);
      this.espData.putFloat(0.0F);
      this.espData.flip();
      var1.writeToBuffer(this.espBuffer.slice(), this.espData);
   }

   private void putRgb(int var1) {
      this.espData.putFloat((float)(var1 >> 16 & 0xFF) / 255.0F);
      this.espData.putFloat((float)(var1 >> 8 & 0xFF) / 255.0F);
      this.espData.putFloat((float)(var1 & 0xFF) / 255.0F);
   }

   private static float clamp(float var0, float var1, float var2) {
      return var0 < var1 ? var1 : Math.min(var0, var2);
   }

   private static float phase(float var0) {
      long var1 = Math.max(1L, (long)(var0 * 1000.0F));
      return (float)(System.currentTimeMillis() % var1) / (float)var1;
   }

   public void render(
      GpuTexture var1, GpuTextureView var2, GpuTextureView var3, int var4, int var5, ESPGlowRenderer.MoluchClient var6
   ) {
      this.ensureInitialized();
      this.ensureMips(var4, var5);
      float var7 = clamp(var6.glowRadius, 0.0F, 1.0F);
      int var8 = Math.max(1, Math.min(5, 1 + Math.round(var7 * 4.0F)));
      float var9 = 0.5F + var7 * 3.5F;
      float var10 = 1.0F / (float)var8;
      CommandEncoder var11 = RenderSystem.getDevice().createCommandEncoder();
      GpuSampler var12 = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
      GpuTextureView var13 = var2;
      int var14 = var4;
      int var15 = var5;

      for (int var16 = 0; var16 < var8; var16++) {
         this.writeKawaseUbo(var11, 0.5F / (float)var14, 0.5F / (float)var15, 1.0F);
         GpuBufferSlice var17 = RenderSystem.getDynamicUniforms()
            .writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
         GpuTextureView var18 = var13;
         final int fi3 = var16;
         RenderPass var20 = var11.createRenderPass(() -> "minecraft:shader_esp_down_" + fi3, this.mipViews[fi3], Optional.of(new org.joml.Vector4f(0.0F, 0.0F, 0.0F, 0.0F)));

         try {
            var20.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(DOWN_PIPELINE));
            var20.setVertexBuffer(0, this.dummyVertexBuffer.slice());
            var20.setUniform("Sampler0", var18, var12);
            RenderSystem.bindDefaultUniforms(var20);
            var20.setUniform("DynamicTransforms", var17);
            var20.setUniform("EspKawaseData", this.kawaseBuffer);
            var20.draw(6, 1, 0, 0);
         } catch (Throwable var28) {
            if (var20 != null) {
               try {
                  var20.close();
               } catch (Throwable var25) {
                  var28.addSuppressed(var25);
               }
            }

            throw var28;
         }

         if (var20 != null) {
            var20.close();
         }

         var13 = this.mipViews[var16];
         var14 = this.mipWidths[var16];
         var15 = this.mipHeights[var16];
      }

      for (int var29 = var8 - 1; var29 > 0; var29--) {
         this.writeKawaseUbo(var11, 0.5F / (float)this.mipWidths[var29], 0.5F / (float)this.mipHeights[var29], var9);
         GpuBufferSlice var31 = RenderSystem.getDynamicUniforms()
            .writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
         int var33 = var29;
         RenderPass var19 = var11.createRenderPass(() -> "minecraft:shader_esp_up_" + (var33 - 1), this.mipViews[var33 - 1], Optional.of(new org.joml.Vector4f(0.0F, 0.0F, 0.0F, 0.0F)));

         try {
            var19.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(UP_PIPELINE));
            var19.setVertexBuffer(0, this.dummyVertexBuffer.slice());
            var19.setUniform("Sampler0", this.mipViews[var33], var12);
            RenderSystem.bindDefaultUniforms(var19);
            var19.setUniform("DynamicTransforms", var31);
            var19.setUniform("EspKawaseData", this.kawaseBuffer);
            var19.draw(6, 1, 0, 0);
         } catch (Throwable var27) {
            if (var19 != null) {
               try {
                  var19.close();
               } catch (Throwable var24) {
                  var27.addSuppressed(var24);
               }
            }

            throw var27;
         }

         if (var19 != null) {
            var19.close();
         }
      }

      this.writeEspUbo(var11, var4, var5, var6, var10);
      GpuBufferSlice var30 = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
      RenderPass var32 = var11.createRenderPass(() -> "minecraft:shader_esp_combine", var3, Optional.empty());

      try {
         var32.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(COMBINE_PIPELINE));
         var32.setVertexBuffer(0, this.dummyVertexBuffer.slice());
         var32.setUniform("maskTexture", var2, var12);
         var32.setUniform("glowTexture", this.mipViews[0], var12);
         RenderSystem.bindDefaultUniforms(var32);
         var32.setUniform("DynamicTransforms", var30);
         var32.setUniform("EspData", this.espBuffer);
         var32.draw(6, 1, 0, 0);
      } catch (Throwable var26) {
         if (var32 != null) {
            try {
               var32.close();
            } catch (Throwable var23) {
               var26.addSuppressed(var23);
            }
         }

         throw var26;
      }

      if (var32 != null) {
         var32.close();
      }

      var11.clearColorTexture(var1, new org.joml.Vector4f(0.0F, 0.0F, 0.0F, 0.0F));
   }

   public void close() {
      this.cleanupMips();
      if (this.kawaseBuffer != null) {
         this.kawaseBuffer.close();
         this.kawaseBuffer = null;
      }

      if (this.espBuffer != null) {
         this.espBuffer.close();
         this.espBuffer = null;
      }

      if (this.dummyVertexBuffer != null) {
         this.dummyVertexBuffer.close();
         this.dummyVertexBuffer = null;
      }

      if (this.kawaseData != null) {
         MemoryUtil.memFree(this.kawaseData);
         this.kawaseData = null;
      }

      if (this.espData != null) {
         MemoryUtil.memFree(this.espData);
         this.espData = null;
      }

      this.initialized = false;
      this.lastWidth = 0;
      this.lastHeight = 0;
   }

   @Environment(EnvType.CLIENT)
public final static class MoluchClient {
      public int color = -16711681;
      public int friendColor = -11141291;
      public boolean friendEnabled = true;
      public float opacity = 1.0F;
      public float saturation = 1.0F;
      public boolean glowEnabled = true;
      public float glowRadius = 0.5F;
      public float glowStrength = 1.4F;
      public float glowFalloff = 1.2F;
      public boolean fillEnabled = true;
      public float fillOpacity = 0.35F;
      public float innerGlow = 0.5F;
      public boolean outlineEnabled = true;
      public int outlineWidth = 2;
      public int outlineMode = 0;
      public float outlineStrength = 1.5F;
      public float outlineWhite = 0.5F;
      public boolean pulseEnabled = false;
      public float pulseSpeed = 1.0F;
      public float pulseAmount = 0.3F;
      public boolean shimmerEnabled = true;
      public float shimmerWidth = 0.04F;
      public float shimmerPeriodSec = 5.0F;
      public float shimmerBrightness = 0.8F;
   }
}
