package ru.white.utils.render;

import ru.white.utils.animation.AnimationState;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.nio.ByteBuffer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public class CircleProgressShader extends BatchedShaderBase {
   private static final Identifier PIPELINE_ID = Identifier.fromNamespaceAndPath("client", "pipeline/circle_progress");
   private static final Identifier VERTEX_SHADER = Identifier.fromNamespaceAndPath("client", "core/circle_progress");
   private static final Identifier FRAGMENT_SHADER = Identifier.fromNamespaceAndPath("client", "core/circle_progress");
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(PIPELINE_ID)
         .withVertexShader(VERTEX_SHADER)
         .withFragmentShader(FRAGMENT_SHADER)
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("CircleData", UniformType.UNIFORM_BUFFER)
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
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
         Minecraft var7 = Minecraft.getInstance();
         if (var7.gameRenderer.mainRenderTarget() != null) {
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
