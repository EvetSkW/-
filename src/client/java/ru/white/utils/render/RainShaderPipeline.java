package ru.white.utils.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import java.nio.ByteBuffer;
import java.util.OptionalInt;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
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
public final class RainShaderPipeline {
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET})
         .withLocation(Identifier.of("mytheria", "pipeline/shader_rain_fullscreen"))
         .withVertexShader(Identifier.of("mytheria", "core/shader_rain_fullscreen"))
         .withFragmentShader(Identifier.of("mytheria", "core/shader_rain_fullscreen"))
         .withVertexFormat(VertexFormats.EMPTY, DrawMode.TRIANGLES)
         .withUniform("RainData", UniformType.UNIFORM_BUFFER)
         .withSampler("SceneSampler")
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final Vector4f COLOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   private static final Vector3f OFFSET = new Vector3f();
   private static final Matrix4f TEX = new Matrix4f();
   private static GpuBuffer vertexBuffer;
   private static GpuBuffer uniformBuffer;
   private static GpuTexture scene;
   private static GpuTextureView sceneView;
   private static ByteBuffer data;
   private static int width;
   private static int height;

   private RainShaderPipeline() {
   }

   public static void render(MinecraftClient var0, float var1) {
      if (var0.getFramebuffer() != null && var0.getFramebuffer().getColorAttachment() != null) {
         int var2 = var0.getFramebuffer().textureWidth;
         int var3 = var0.getFramebuffer().textureHeight;
         if (var2 > 0 && var3 > 0) {
            ensure(var2, var3);
            CommandEncoder var4 = RenderSystem.getDevice().createCommandEncoder();
            var4.copyTextureToTexture(var0.getFramebuffer().getColorAttachment(), scene, 0, 0, 0, 0, 0, var2, var3);
            data.clear().putFloat((float)(System.currentTimeMillis() % 1000000L) / 1000.0F).putFloat(var1).putFloat((float)var2).putFloat((float)var3).flip();
            var4.writeToBuffer(uniformBuffer.slice(0L, 16L), data);
            GpuBufferSlice var5 = RenderSystem.getDynamicUniforms().write(RenderSystem.getModelViewMatrix(), COLOR, OFFSET, TEX);
            GpuSampler var6 = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
            RenderPass var7 = var4.createRenderPass(() -> "mytheria:shader_rain", var0.getFramebuffer().getColorAttachmentView(), OptionalInt.empty());

            try {
               var7.setPipeline(PIPELINE);
               var7.setVertexBuffer(0, vertexBuffer);
               var7.bindTexture("SceneSampler", sceneView, var6);
               RenderSystem.bindDefaultUniforms(var7);
               var7.setUniform("DynamicTransforms", var5);
               var7.setUniform("RainData", uniformBuffer);
               var7.draw(0, 3);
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
      }
   }

   private static void ensure(int var0, int var1) {
      if (vertexBuffer == null) {
         ByteBuffer var2 = MemoryUtil.memAlloc(4);
         var2.putInt(0).flip();
         vertexBuffer = RenderSystem.getDevice().createBuffer(() -> "mytheria:rain_dummy", 32, var2);
         MemoryUtil.memFree(var2);
         uniformBuffer = RenderSystem.getDevice().createBuffer(() -> "mytheria:rain_uniform", 136, 16L);
         data = MemoryUtil.memAlloc(16);
      }

      if (scene == null || width != var0 || height != var1) {
         if (sceneView != null) {
            sceneView.close();
         }

         if (scene != null) {
            scene.close();
         }

         scene = RenderSystem.getDevice().createTexture(() -> "mytheria:rain_scene", 5, TextureFormat.RGBA8, var0, var1, 1, 1);
         sceneView = RenderSystem.getDevice().createTextureView(scene);
         width = var0;
         height = var1;
      }
   }
}
