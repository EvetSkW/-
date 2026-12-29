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
public class OutlineShader extends BatchedShaderBase {
   private static final Identifier PIPELINE_ID = Identifier.fromNamespaceAndPath("client", "pipeline/outline");
   private static final Identifier VERTEX_SHADER = Identifier.fromNamespaceAndPath("client", "core/outline");
   private static final Identifier FRAGMENT_SHADER = Identifier.fromNamespaceAndPath("client", "core/outline");
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(PIPELINE_ID)
         .withVertexShader(VERTEX_SHADER)
         .withFragmentShader(FRAGMENT_SHADER)
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("OutlineData", UniformType.UNIFORM_BUFFER)
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final int MAX_OUTLINES = 64;
   private static final int OUTLINE_SIZE = 208;
   private static final int UNIFORM_RING = 32;

   public OutlineShader() {
      super("outline", PIPELINE, "OutlineData", 64, 208, 32);
   }

   @Override
   public int batchLayer() {
      return 1;
   }

   public void drawOutline(float var1, float var2, float var3, float var4, int[] var5, float[] var6, float[] var7, float var8) {
      Minecraft var9 = Minecraft.getInstance();
      if (var9.gameRenderer.mainRenderTarget() != null) {
         ByteBuffer var10 = this.beginItem();
         var10.putFloat(var1);
         var10.putFloat(var2);
         var10.putFloat(var3);
         var10.putFloat(var4);
         var10.putFloat(var7[0]);
         var10.putFloat(var7[1]);
         var10.putFloat(var7[2]);
         var10.putFloat(var7[3]);

         for (int var11 = 0; var11 < 8; var11++) {
            int var12 = var11 < var5.length ? var5[var11] : var5[var5.length - 1];
            float var13 = (float)(var12 >> 24 & 0xFF) / 255.0F * AnimationState.alpha();
            float var14 = (float)(var12 >> 16 & 0xFF) / 255.0F;
            float var15 = (float)(var12 >> 8 & 0xFF) / 255.0F;
            float var16 = (float)(var12 & 0xFF) / 255.0F;
            var10.putFloat(var14);
            var10.putFloat(var15);
            var10.putFloat(var16);
            var10.putFloat(var13);
         }

         for (int var17 = 0; var17 < 8; var17++) {
            float var18 = var17 < var6.length ? var6[var17] : var6[var6.length - 1];
            var10.putFloat(var18);
         }

         var10.putFloat(var8);
         var10.putFloat(0.0F);
         var10.putFloat(0.0F);
         var10.putFloat(0.0F);
         this.endItem();
      }
   }
}
