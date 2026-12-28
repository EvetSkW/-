package ru.white.utils.render;

import ru.white.MoluchClient;
import ru.white.module.impl.render.ChinaHatModule;
import ru.white.module.impl.render.CosmeticsModule;
import ru.white.utils.math.ColorUtils;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public class ChinaHatFeatureRenderer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
   private static final float PI2 = (float) (Math.PI * 2);
   private static final int CIRCLE_SEGMENTS = 128;
   private static final int OUTLINE_SEGMENTS = 64;
   public static final RenderPipeline CHINA_HAT_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET})
         .withLocation("pipeline/china_hat")
         .withVertexShader("core/position_color")
         .withFragmentShader("core/position_color")
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
         .withDepthWrite(true)
         .withCull(false)
         .withVertexFormat(VertexFormats.POSITION_COLOR, DrawMode.TRIANGLE_FAN)
         .build()
   );
   public static final RenderLayer CHINA_HAT = RenderLayer.of(
      "china_hat", RenderSetup.builder(CHINA_HAT_PIPELINE).translucent().expectedBufferSize(8192).build()
   );
   public static final RenderPipeline CHINA_HAT_OUTLINE_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET})
         .withLocation("pipeline/china_hat_outline")
         .withVertexShader("core/position_color")
         .withFragmentShader("core/position_color")
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
         .withDepthWrite(true)
         .withCull(false)
         .withVertexFormat(VertexFormats.POSITION_COLOR, DrawMode.DEBUG_LINE_STRIP)
         .build()
   );
   public static final RenderLayer CHINA_HAT_OUTLINE = RenderLayer.of(
      "china_hat_outline", RenderSetup.builder(CHINA_HAT_OUTLINE_PIPELINE).translucent().expectedBufferSize(4096).build()
   );

   public ChinaHatFeatureRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> var1) {
      super(var1);
   }

   public void render(MatrixStack var1, OrderedRenderCommandQueue var2, int var3, PlayerEntityRenderState var4, float var5, float var6) {
      MinecraftClient var7 = MinecraftClient.getInstance();
      CosmeticsModule var8 = CosmeticsModule.getInstance();
      if (var8 != null && var8.isEnabled() && (var8.hat.getValue() || var8.halo.getValue() || var8.cape.getValue() || var8.boots.getValue())) {
         if (var7.player != null) {
            boolean var9 = this.isLocalPlayer(var4, var7);
            boolean var10 = this.isFriendPlayer(var4);
            if (var9 || var10) {
               if (!var9 || !var7.options.getPerspective().isFirstPerson() || CosmeticsModule.isPreviewRendering()) {
                  if (!var9
                     || !CosmeticsModule.isViewerRendering()
                     || CosmeticsModule.isViewerPartAccessories()) {
                     Immediate var11 = var7.getBufferBuilders().getEntityVertexConsumers();
                     if (var8.hat.getValue() || var8.halo.getValue()) {
                        var1.push();
                        ((PlayerEntityModel)this.getContextModel()).head.applyTransform(var1);
                        var1.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180.0F));
                        var1.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0F));
                        var1.translate(0.0F, 0.5F, 0.0F);
                        if (var8.hat.getValue()) {
                           this.renderFlatHat(var1, var11, var8);
                        }

                        if (var8.halo.getValue()) {
                           this.renderHalo(var1, var11, var8);
                        }

                        var1.pop();
                     }

                     if (var8.cape.getValue()) {
                        var1.push();
                        ((PlayerEntityModel)this.getContextModel()).body.applyTransform(var1);
                        var1.translate(0.0F, 0.05F, 0.18F);
                        this.renderCape(var1, var11, var8);
                        var1.pop();
                     }

                     if (var8.boots.getValue()) {
                        var1.push();
                        ((PlayerEntityModel)this.getContextModel()).leftLeg.applyTransform(var1);
                        this.renderBoot(var1, var11, var8);
                        var1.pop();
                        var1.push();
                        ((PlayerEntityModel)this.getContextModel()).rightLeg.applyTransform(var1);
                        this.renderBoot(var1, var11, var8);
                        var1.pop();
                     }

                     var11.draw();
                  }
               }
            }
         }
      }
   }

   private boolean isFriendPlayer(PlayerEntityRenderState var1) {
      try {
         MinecraftClient var2 = MinecraftClient.getInstance();
         if (var2.world == null) {
            return false;
         }

         if (var2.world.getEntityById(var1.id) instanceof PlayerEntity var4) {
            return MoluchClient.get().friendManager().isFriend(var4.getName().getString());
         }
      } catch (Exception var5) {
      }

      return false;
   }

   private boolean isLocalPlayer(PlayerEntityRenderState var1, MinecraftClient var2) {
      try {
         if (var1.id == var2.player.getId()) {
            return true;
         }
      } catch (Exception var5) {
      }

      try {
         if (var1.playerName != null && var2.player.getName() != null) {
            return var1.playerName.getString().equals(var2.player.getName().getString());
         }
      } catch (Exception var4) {
      }

      return false;
   }

   private void renderFlatHat(MatrixStack var1, VertexConsumerProvider var2, CosmeticsModule var3) {
      VertexConsumer var4 = var2.getBuffer(CHINA_HAT);
      Matrix4f var5 = var1.peek().getPositionMatrix();
      float var6 = 0.55F * var3.hatSize.getValue();
      float var7 = 0.31F * var3.hatSize.getValue();
      short var8 = 200;
      float var9 = 5.0F;
      int var10 = var3.color.getValue();
      var10 = ColorUtils.replAlpha(var10, var8);
      var4.vertex(var5, 0.0F, var7, 0.0F).color(var10);

      for (int var11 = 0; var11 <= 128; var11++) {
         int var12 = var3.color.getValue();
         var12 = ColorUtils.replAlpha(var12, var8);
         float var13 = (float)var11 * (float) (Math.PI * 2) / 128.0F;
         float var14 = -MathHelper.sin((double)var13) * var6;
         float var15 = MathHelper.cos((double)var13) * var6;
         var4.vertex(var5, var14, 0.0F, var15).color(var12);
      }

      for (int var17 = 128; var17 >= 0; var17--) {
         int var19 = var3.color.getValue();
         var19 = ColorUtils.replAlpha(var19, var8);
         float var21 = (float)var17 * (float) (Math.PI * 2) / 128.0F;
         float var22 = -MathHelper.sin((double)var21) * var6;
         float var23 = MathHelper.cos((double)var21) * var6;
         var4.vertex(var5, var22, 0.0F, var23).color(var19);
      }

      var4.vertex(var5, 0.0F, var7, 0.0F).color(var10);
   }

   private void renderOutline(MatrixStack var1, VertexConsumerProvider var2, CosmeticsModule var3) {
      VertexConsumer var4 = var2.getBuffer(CHINA_HAT_OUTLINE);
      Matrix4f var5 = var1.peek().getPositionMatrix();
      float var6 = 0.55F * var3.hatSize.getValue();
      float var7 = 5.0F;
      short var8 = 255;

      for (int var9 = 0; var9 <= 64; var9++) {
         int var10 = var3.color.getValue();
         var10 = ColorUtils.replAlpha(var10, var8);
         float var11 = (float)var9 * (float) (Math.PI * 2) / 64.0F;
         float var12 = -MathHelper.sin((double)var11) * var6;
         float var13 = MathHelper.cos((double)var11) * var6;
         var4.vertex(var5, var12, 0.0F, var13).color(var10);
      }
   }

   private void renderHalo(MatrixStack var1, VertexConsumerProvider var2, CosmeticsModule var3) {
      VertexConsumer var4 = var2.getBuffer(CHINA_HAT_OUTLINE);
      Matrix4f var5 = var1.peek().getPositionMatrix();
      float var6 = 0.38F * var3.hatSize.getValue();
      int var7 = ColorUtils.replAlpha(var3.color.getValue(), 240);
      var1.translate(0.0F, 0.38F, 0.0F);
      var5 = var1.peek().getPositionMatrix();

      for (int var8 = 0; var8 <= 64; var8++) {
         float var9 = (float)var8 * (float) (Math.PI * 2) / 64.0F;
         var4.vertex(var5, -MathHelper.sin((double)var9) * var6, 0.0F, MathHelper.cos((double)var9) * var6).color(var7);
      }
   }

   private void renderCape(MatrixStack var1, VertexConsumerProvider var2, CosmeticsModule var3) {
      VertexConsumer var4 = var2.getBuffer(CHINA_HAT);
      Matrix4f var5 = var1.peek().getPositionMatrix();
      float var6 = 0.34F;
      float var7 = 0.72F;
      int var8 = ColorUtils.replAlpha(var3.color.getValue(), 175);
      var4.vertex(var5, -var6, 0.0F, 0.0F).color(var8);
      var4.vertex(var5, var6, 0.0F, 0.0F).color(var8);
      var4.vertex(var5, var6 * 0.82F, var7, 0.03F).color(var8);
      var4.vertex(var5, -var6 * 0.82F, var7, 0.03F).color(var8);
   }

   private void renderBoot(MatrixStack var1, VertexConsumerProvider var2, CosmeticsModule var3) {
      VertexConsumer var4 = var2.getBuffer(CHINA_HAT);
      Matrix4f var5 = var1.peek().getPositionMatrix();
      float var6 = 0.18F;
      float var7 = 0.16F;
      int var8 = ColorUtils.replAlpha(var3.color.getValue(), 220);
      var4.vertex(var5, -var6, 0.0F, -0.11F).color(var8);
      var4.vertex(var5, var6, 0.0F, -0.11F).color(var8);
      var4.vertex(var5, var6, var7, -0.11F).color(var8);
      var4.vertex(var5, -var6, var7, -0.11F).color(var8);
   }

   private int getGradientColor(int var1, int var2, ChinaHatModule var3, float var4) {
      long var5 = System.currentTimeMillis();
      float var7 = (float)var5 / (1000.0F / var4) % (float)var2;
      return ColorUtils.fade((int)((float)var1 * (360.0F / (float)var2) + var7 * (360.0F / (float)var2)));
   }
}

