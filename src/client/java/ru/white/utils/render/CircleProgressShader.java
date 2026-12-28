package ru.white.utils.render;

import ru.white.utils.animation.AnimationState;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import java.nio.ByteBuffer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public class CircleProgressShader extends BatchedShaderBase {
   private static final Identifier PIPELINE_ID = Identifier.of("client", "pipeline/circle_progress");
   private static final Identifier VERTEX_SHADER = Identifier.of("client", "core/circle_progress");
   private static final Identifier FRAGMENT_SHADER = Identifier.of("client", "core/circle_progress");
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET})
         .withLocation(PIPELINE_ID)
         .withVertexShader(VERTEX_SHADER)
         .withFragmentShader(FRAGMENT_SHADER)
         .withVertexFormat(VertexFormats.EMPTY, DrawMode.TRIANGLES)
         .withUniform("CircleData", UniformType.UNIFORM_BUFFER)
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final int MAX_CIRCLES = 64;
   private static final int CIRCLE_SIZE = 64;
   private static final int UNIFORM_RING = 32;

   public CircleProgressShader() {
      super("circle_progress", PIPELINE, "CircleData", 64, 64, 32);
   }

   @Override
   public int batchLayer() {
      return 0;
   }

   public void draw(float var1, float var2, float var3, float var4, float var5, int var6) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F)) {
         MinecraftClient var7 = MinecraftClient.getInstance();
         if (var7.getFramebuffer() != null) {
            ByteBuffer var8 = this.beginItem();
            float var9 = var4 * 0.75F + 1.0F;
            float var10 = (var3 + var9) * 2.0F;
            float var11 = var1 - var10 / 2.0F;
            float var12 = var2 - var10 / 2.0F;
            var8.putFloat(var11);
            var8.putFloat(var12);
            var8.putFloat(var10);
            var8.putFloat(var10);
            var8.putFloat(var3 + var9);
            var8.putFloat(var3);
            var8.putFloat(var4);
            var8.putFloat(Math.max(0.0F, Math.min(1.0F, var5)));
            var8.putFloat((float)(var6 >> 16 & 0xFF) / 255.0F);
            var8.putFloat((float)(var6 >> 8 & 0xFF) / 255.0F);
            var8.putFloat((float)(var6 & 0xFF) / 255.0F);
            var8.putFloat((float)(var6 >> 24 & 0xFF) / 255.0F * AnimationState.alpha());
            var8.putFloat(0.0F);
            var8.putFloat(0.0F);
            var8.putFloat(0.0F);
            var8.putFloat(0.0F);
            this.endItem();
         }
      }
   }
}
