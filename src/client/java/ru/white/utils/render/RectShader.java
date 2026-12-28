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
public class RectShader extends BatchedShaderBase {
   private static final Identifier PIPELINE_ID = Identifier.fromNamespaceAndPath("client", "pipeline/rect");
   private static final Identifier VERTEX_SHADER = Identifier.fromNamespaceAndPath("client", "core/rect");
   private static final Identifier FRAGMENT_SHADER = Identifier.fromNamespaceAndPath("client", "core/rect");
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(PIPELINE_ID)
         .withVertexShader(VERTEX_SHADER)
         .withFragmentShader(FRAGMENT_SHADER)
         .withVertexFormat(null, PrimitiveTopology.TRIANGLES)
         .withUniform("RectData", UniformType.UNIFORM_BUFFER)
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .build()
   );
   private static final int MAX_RECTS = 64;
   private static final int RECT_SIZE = 224;
   private static final int UNIFORM_RING = 32;
   private final int[] colors9 = new int[9];

   public RectShader() {
      super("rect", PIPELINE, "RectData", 64, 224, 32);
   }

   @Override
   public int batchLayer() {
      return 0;
   }

   public void drawRect(float var1, float var2, float var3, float var4, int[] var5, float[] var6) {
      this.drawRect(var1, var2, var3, var4, var5, var6, 0.0F);
   }

   public void drawRect(float var1, float var2, float var3, float var4, int[] var5, float[] var6, float var7) {
      Minecraft var8 = Minecraft.getInstance();
      if (var8.gameRenderer.mainRenderTarget() != null) {
         this.convertTo9Colors(var5);
         this.appendRect(var1, var2, var3, var4, var1, var2, var3, var4, var7, var6, 0.0F, 0.0F, 1.0F, 0);
         this.endItem();
      }
   }

   public void drawGlow(float var1, float var2, float var3, float var4, int var5, float[] var6, float var7, float var8) {
      this.drawGlow(var1, var2, var3, var4, var5, var6, var7, var8, 1.0F);
   }

   public void drawGlow(float var1, float var2, float var3, float var4, int var5, float[] var6, float var7, float var8, float var9) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F) && !(var7 <= 0.0F) && !(var8 <= 0.0F)) {
         Minecraft var10 = Minecraft.getInstance();
         if (var10.gameRenderer.mainRenderTarget() != null) {
            for (int var11 = 0; var11 < 9; var11++) {
               this.colors9[var11] = var5;
            }

            float var12 = Math.max(0.5F, var7);
            this.appendRect(var1 - var12, var2 - var12, var3 + var12 * 2.0F, var4 + var12 * 2.0F, var1, var2, var3, var4, 0.0F, var6, var7, var8, var9, var5);
            this.endItem();
         }
      }
   }

   private void convertTo9Colors(int[] var1) {
      if (var1.length == 1) {
         for (int var2 = 0; var2 < 9; var2++) {
            this.colors9[var2] = var1[0];
         }
      } else if (var1.length == 4) {
         this.colors9[0] = var1[0];
         this.colors9[1] = this.blendColors(var1[0], var1[1]);
         this.colors9[2] = var1[1];
         this.colors9[3] = this.blendColors(var1[0], var1[3]);
         this.colors9[4] = this.blendColors(var1[0], var1[1], var1[2], var1[3]);
         this.colors9[5] = this.blendColors(var1[1], var1[2]);
         this.colors9[6] = var1[3];
         this.colors9[7] = this.blendColors(var1[3], var1[2]);
         this.colors9[8] = var1[2];
      } else if (var1.length >= 9) {
         System.arraycopy(var1, 0, this.colors9, 0, 9);
      } else {
         for (int var3 = 0; var3 < 9; var3++) {
            this.colors9[var3] = var1[var3 % var1.length];
         }
      }
   }

   private int blendColors(int... var1) {
      int var2 = 0;
      int var3 = 0;
      int var4 = 0;
      int var5 = 0;

      for (int var9 : var1) {
         var5 += var9 >> 24 & 0xFF;
         var2 += var9 >> 16 & 0xFF;
         var3 += var9 >> 8 & 0xFF;
         var4 += var9 & 0xFF;
      }

      int var10 = var1.length;
      return var5 / var10 << 24 | var2 / var10 << 16 | var3 / var10 << 8 | var4 / var10;
   }

   private void appendRect(
      float var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float[] var10,
      float var11,
      float var12,
      float var13,
      int var14
   ) {
      ByteBuffer var15 = this.beginItem();
      var15.putFloat(var1);
      var15.putFloat(var2);
      var15.putFloat(var3);
      var15.putFloat(var4);
      var15.putFloat(var10[0]);
      var15.putFloat(var10[1]);
      var15.putFloat(var10[2]);
      var15.putFloat(var10[3]);

      for (int var16 = 0; var16 < 9; var16++) {
         int var17 = this.colors9[var16];
         float var18 = (float)(var17 >> 24 & 0xFF) / 255.0F * AnimationState.alpha();
         float var19 = (float)(var17 >> 16 & 0xFF) / 255.0F;
         float var20 = (float)(var17 >> 8 & 0xFF) / 255.0F;
         float var21 = (float)(var17 & 0xFF) / 255.0F;
         var15.putFloat(var19);
         var15.putFloat(var20);
         var15.putFloat(var21);
         var15.putFloat(var18);
      }

      var15.putFloat(var5);
      var15.putFloat(var6);
      var15.putFloat(var7);
      var15.putFloat(var8);
      var15.putFloat(var11);
      var15.putFloat(var12);
      var15.putFloat(Math.max(0.05F, var13));
      var15.putFloat(var9);
      var15.putFloat((float)(var14 >> 16 & 0xFF) / 255.0F);
      var15.putFloat((float)(var14 >> 8 & 0xFF) / 255.0F);
      var15.putFloat((float)(var14 & 0xFF) / 255.0F);
      var15.putFloat((float)(var14 >> 24 & 0xFF) / 255.0F * AnimationState.alpha());
   }
}
