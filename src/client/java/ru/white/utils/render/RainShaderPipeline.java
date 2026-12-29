package ru.white.utils.render;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

@Environment(EnvType.CLIENT)
public final class RainShaderPipeline {
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("mytheria", "pipeline/shader_rain_fullscreen"))
         .withVertexShader(Identifier.fromNamespaceAndPath("mytheria", "core/shader_rain_fullscreen"))
         .withFragmentShader(Identifier.fromNamespaceAndPath("mytheria", "core/shader_rain_fullscreen"))
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("RainData", UniformType.UNIFORM_BUFFER)
         .withSampler("SceneSampler")
         .withColorWrite(true)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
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

   public static void render(Minecraft var0, float var1) {
      if (var0.gameRenderer.mainRenderTarget() != null && var0.gameRenderer.mainRenderTarget().getColorTexture() != null) {
         int var2 = var0.gameRenderer.mainRenderTarget().width;
         int var3 = var0.gameRenderer.mainRenderTarget().height;
         if (var2 > 0 && var3 > 0) {
            ensure(var2, var3);
            CommandEncoder var4 = RenderSystem.getDevice().createCommandEncoder();
            var4.copyTextureToTexture(var0.gameRenderer.mainRenderTarget().getColorTexture(), scene, 0, 0, 0, 0, 0, var2, var3);
            data.clear().putFloat((float)(System.currentTimeMillis() % 1000000L) / 1000.0F).putFloat(var1).putFloat((float)var2).putFloat((float)var3).flip();
            var4.writeToBuffer(uniformBuffer.slice(0L, 16L), data);
            GpuBufferSlice var5 = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR, OFFSET, TEX);
            GpuSampler var6 = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
            RenderPass var7 = var4.createRenderPass(() -> "mytheria:shader_rain", var0.gameRenderer.mainRenderTarget().getColorTextureView(), Optional.empty());

            try {
               var7.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(PIPELINE));
               var7.setVertexBuffer(0, vertexBuffer.slice());
               var7.setUniform("SceneSampler", sceneView, var6);
               RenderSystem.bindDefaultUniforms(var7);
               var7.setUniform("DynamicTransforms", var5);
               var7.setUniform("RainData", uniformBuffer);
               var7.draw(3, 1, 0, 0);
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

         scene = RenderSystem.getDevice().createTexture(() -> "mytheria:rain_scene", 5, GpuFormat.RGBA8_UNORM, var0, var1, 1, 1);
         sceneView = RenderSystem.getDevice().createTextureView(scene);
         width = var0;
         height = var1;
      }
   }
}
