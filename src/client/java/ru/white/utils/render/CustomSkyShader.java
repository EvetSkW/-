package ru.white.utils.render;

import ru.white.module.impl.render.ShaderSkyModule;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import java.awt.Color;
import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

@Environment(EnvType.CLIENT)
public class CustomSkyShader {
   private static final Identifier SHADER_PIPELINE_ID = Identifier.of("client", "pipeline/shader_sky");
   private static final Identifier BLUR_PIPELINE_ID = Identifier.of("client", "pipeline/shader_sky_blur");
   private static final Identifier VERTEX_SHADER = Identifier.of("client", "core/shader_sky");
   private static final Identifier FULLSCREEN_VERTEX_SHADER = Identifier.of("client", "core/shader_sky_fullscreen");
   private static final Identifier SHADER_FRAGMENT = Identifier.of("client", "core/shader_sky");
   private static final Identifier BLUR_FRAGMENT = Identifier.of("client", "core/shader_sky_blur");
   private static final RenderPipeline SHADER_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET})
         .withLocation(SHADER_PIPELINE_ID)
         .withVertexShader(VERTEX_SHADER)
         .withFragmentShader(SHADER_FRAGMENT)
         .withVertexFormat(VertexFormats.POSITION, DrawMode.TRIANGLES)
         .withUniform("ShaderSkyData", UniformType.UNIFORM_BUFFER)
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final RenderPipeline BLUR_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET})
         .withLocation(BLUR_PIPELINE_ID)
         .withVertexShader(FULLSCREEN_VERTEX_SHADER)
         .withFragmentShader(BLUR_FRAGMENT)
         .withVertexFormat(VertexFormats.EMPTY, DrawMode.TRIANGLES)
         .withUniform("ShaderSkyData", UniformType.UNIFORM_BUFFER)
         .withSampler("Sampler0")
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   private static final Vector3f MODEL_OFFSET = new Vector3f(0.0F, 0.0F, 0.0F);
   private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   private static final int BUFFER_SIZE = 96;
   private static CustomSkyShader instance;
   private final MinecraftClient client;
   private final KawaseBlurPipeline blurPipeline = new KawaseBlurPipeline();
   private GpuBuffer uniformBuffer;
   private GpuBuffer dummyVertexBuffer;
   private GpuBuffer celestialVertexBuffer;
   private ByteBuffer dataBuffer;
   private boolean initialized = false;
   private boolean enabled = false;
   private long startTime = System.currentTimeMillis();

   public CustomSkyShader() {
      this.client = MinecraftClient.getInstance();
      instance = this;
   }

   public static CustomSkyShader getInstance() {
      if (instance == null) {
         instance = new CustomSkyShader();
      }

      return instance;
   }

   public void setEnabled(boolean var1) {
      this.enabled = var1;
      if (var1) {
         this.ensureInitialized();
         this.startTime = System.currentTimeMillis();
      }
   }

   private void ensureInitialized() {
      if (!this.initialized) {
         this.dataBuffer = MemoryUtil.memAlloc(96);
         ByteBuffer var1 = MemoryUtil.memAlloc(4);
         var1.putInt(0);
         var1.flip();
         this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "client:shader_sky_dummy_vertex", 32, var1);
         MemoryUtil.memFree(var1);
         this.uniformBuffer = RenderSystem.getDevice().createBuffer(() -> "client:shader_sky_uniform", 136, 96L);
         ByteBuffer var2 = createCelestialQuad();
         this.celestialVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "client:shader_sky_celestial_vertex", 32, var2);
         MemoryUtil.memFree(var2);
         this.initialized = true;
      }
   }

   public void renderSky() {
      ShaderSkyModule var1 = ShaderSkyModule.getInstance();
      if (this.enabled && var1 != null && var1.isEnabled()) {
         if (var1.mode.is("Blur")) {
            Framebuffer var2 = this.client.getFramebuffer();
            if (var2 != null && var2.getColorAttachmentView() != null) {
               this.ensureInitialized();
               this.renderBlur(var2, var1);
            }
         }
      }
   }

   public void renderCelestialShader() {
      ShaderSkyModule var1 = ShaderSkyModule.getInstance();
      if (this.enabled && var1 != null && var1.isEnabled() && !var1.mode.is("Blur")) {
         Framebuffer var2 = this.client.getFramebuffer();
         if (var2 != null && var2.getColorAttachmentView() != null) {
            this.ensureInitialized();
            this.writeUniforms(var2.textureWidth, var2.textureHeight, var1);
            this.drawSkybox(var2);
         }
      }
   }

   private void renderBlur(Framebuffer var1, ShaderSkyModule var2) {
      if (var1.getColorAttachment() != null && var1.getColorAttachmentView() != null) {
         GpuTextureView var3 = this.blurPipeline.blur(var1.getColorAttachment(), var1.getColorAttachmentView(), var1.textureWidth, var1.textureHeight, 3, 3.0F);
         if (var3 != null) {
            this.writeUniforms(var1.textureWidth, var1.textureHeight, var2);
            this.drawFullscreen(var1, BLUR_PIPELINE, var3);
         }
      }
   }

   private void writeUniforms(int var1, int var2, ShaderSkyModule var3) {
      float var4 = getShaderAlpha(var3);
      Color var5 = new Color(ShaderSkyModule.geteColor1(), true);
      Color var6 = new Color(ShaderSkyModule.geteColor2(), true);
      Color var7 = Color.WHITE;
      this.dataBuffer.clear();
      this.dataBuffer.putFloat((float)var1);
      this.dataBuffer.putFloat((float)var2);
      this.dataBuffer.putFloat((float)(System.currentTimeMillis() - this.startTime) / 1000.0F);
      this.dataBuffer.putFloat(var4);
      putColor(this.dataBuffer, var5, var4);
      putColor(this.dataBuffer, var6, var4);
      putColor(this.dataBuffer, var7, var4);
      this.dataBuffer.putFloat((float)getModeId(var3.mode.getValue()));
      this.dataBuffer.putFloat(var3.speed.getValue());
      this.dataBuffer.putFloat(var3.scale.getValue());
      this.dataBuffer.putFloat(var3.intensity.getValue());
      this.dataBuffer.putFloat(var3.stars.getValue());
      this.dataBuffer.putFloat(var3.vanillaSky.getValue() ? 1.0F : 0.0F);
      this.dataBuffer.putFloat(0.0F);
      this.dataBuffer.putFloat(0.0F);
      this.dataBuffer.flip();
      RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.uniformBuffer.slice(), this.dataBuffer);
   }

   private void drawSkybox(Framebuffer var1) {
      CommandEncoder var2 = RenderSystem.getDevice().createCommandEncoder();
      GpuBufferSlice var3 = RenderSystem.getDynamicUniforms().write(RenderSystem.getModelViewMatrix(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
      RenderPass var4 = var2.createRenderPass(
         () -> "client:shader_sky_pass", var1.getColorAttachmentView(), OptionalInt.empty(), var1.getDepthAttachmentView(), OptionalDouble.empty()
      );

      try {
         var4.setPipeline(SHADER_PIPELINE);
         var4.setVertexBuffer(0, this.celestialVertexBuffer);
         RenderSystem.bindDefaultUniforms(var4);
         var4.setUniform("DynamicTransforms", var3);
         var4.setUniform("ShaderSkyData", this.uniformBuffer);
         var4.draw(0, 36);
      } catch (Throwable var8) {
         if (var4 != null) {
            try {
               var4.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }
         }

         throw var8;
      }

      if (var4 != null) {
         var4.close();
      }
   }

   private static void putColor(ByteBuffer var0, Color var1, float var2) {
      var0.putFloat((float)var1.getRed() / 255.0F);
      var0.putFloat((float)var1.getGreen() / 255.0F);
      var0.putFloat((float)var1.getBlue() / 255.0F);
      var0.putFloat((float)var1.getAlpha() / 255.0F * var2);
   }

   private static int getModeId(String var0) {
      return switch (var0) {
         case "Night" -> 1;
         case "Snow" -> 2;
         case "Sky" -> 3;
         case "Star" -> 4;
         case "Glow" -> 5;
         default -> 0;
      };
   }

   private static float getShaderAlpha(ShaderSkyModule var0) {
      if (var0.mode.is("Blur")) {
         return var0.intensity.getValue();
      } else {
         return var0.vanillaSky.getValue() ? 0.78F : 1.0F;
      }
   }

   private void drawFullscreen(Framebuffer var1, RenderPipeline var2, GpuTextureView var3) {
      CommandEncoder var4 = RenderSystem.getDevice().createCommandEncoder();
      GpuBufferSlice var5 = RenderSystem.getDynamicUniforms().write(RenderSystem.getModelViewMatrix(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
      RenderPass var6 = var4.createRenderPass(
         () -> "client:shader_sky_pass", var1.getColorAttachmentView(), OptionalInt.empty(), var1.getDepthAttachmentView(), OptionalDouble.empty()
      );

      try {
         var6.setPipeline(var2);
         var6.setVertexBuffer(0, this.dummyVertexBuffer);
         if (var3 != null) {
            GpuSampler var7 = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
            var6.bindTexture("Sampler0", var3, var7);
         }

         RenderSystem.bindDefaultUniforms(var6);
         var6.setUniform("DynamicTransforms", var5);
         var6.setUniform("ShaderSkyData", this.uniformBuffer);
         var6.draw(0, 6);
      } catch (Throwable var10) {
         if (var6 != null) {
            try {
               var6.close();
            } catch (Throwable var9) {
               var10.addSuppressed(var9);
            }
         }

         throw var10;
      }

      if (var6 != null) {
         var6.close();
      }
   }

   private static ByteBuffer createCelestialQuad() {
      float var0 = 96.0F;
      float[] var1 = new float[]{
         -var0,
         -var0,
         -var0,
         var0,
         -var0,
         -var0,
         var0,
         var0,
         -var0,
         -var0,
         -var0,
         -var0,
         var0,
         var0,
         -var0,
         -var0,
         var0,
         -var0,
         var0,
         -var0,
         var0,
         -var0,
         -var0,
         var0,
         -var0,
         var0,
         var0,
         var0,
         -var0,
         var0,
         -var0,
         var0,
         var0,
         var0,
         var0,
         var0,
         -var0,
         -var0,
         var0,
         -var0,
         -var0,
         -var0,
         -var0,
         var0,
         -var0,
         -var0,
         -var0,
         var0,
         -var0,
         var0,
         -var0,
         -var0,
         var0,
         var0,
         var0,
         -var0,
         -var0,
         var0,
         -var0,
         var0,
         var0,
         var0,
         var0,
         var0,
         -var0,
         -var0,
         var0,
         var0,
         var0,
         var0,
         var0,
         -var0,
         -var0,
         var0,
         -var0,
         var0,
         var0,
         -var0,
         var0,
         var0,
         var0,
         -var0,
         var0,
         -var0,
         var0,
         var0,
         var0,
         -var0,
         var0,
         var0,
         -var0,
         -var0,
         var0,
         var0,
         -var0,
         var0,
         var0,
         -var0,
         -var0,
         -var0,
         -var0,
         var0,
         var0,
         -var0,
         -var0,
         -var0,
         -var0,
         -var0
      };
      ByteBuffer var2 = MemoryUtil.memAlloc(var1.length * 4);

      for (float var6 : var1) {
         var2.putFloat(var6);
      }

      var2.flip();
      return var2;
   }

   public void invalidate() {
      this.enabled = false;
      this.close();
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

      if (this.celestialVertexBuffer != null) {
         this.celestialVertexBuffer.close();
         this.celestialVertexBuffer = null;
      }

      if (this.dataBuffer != null) {
         MemoryUtil.memFree(this.dataBuffer);
         this.dataBuffer = null;
      }

      this.blurPipeline.close();
      this.initialized = false;
   }
}
