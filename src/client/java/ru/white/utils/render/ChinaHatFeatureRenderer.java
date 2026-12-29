package ru.white.utils.render;

import ru.white.MoluchClient;
import ru.white.module.impl.render.ChinaHatModule;
import ru.white.module.impl.render.CosmeticsModule;
import ru.white.utils.math.ColorUtils;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public class ChinaHatFeatureRenderer extends RenderLayer<AvatarRenderState, PlayerModel> {
   private static final float PI2 = (float) (Math.PI * 2);
   private static final int CIRCLE_SEGMENTS = 128;
   private static final int OUTLINE_SEGMENTS = 64;
   public static final RenderPipeline CHINA_HAT_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation("pipeline/china_hat")
         .withVertexShader("core/position_color")
         .withFragmentShader("core/position_color")
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthTestFunction(CompareOp.GREATER_THAN_OR_EQUAL)
         .withDepthWrite(true)
         .withCull(false)
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.TRIANGLE_FAN)
         .build()
   );
   public static final RenderType CHINA_HAT = RenderType.create(
      "china_hat", RenderSetup.builder(CHINA_HAT_PIPELINE).sortOnUpload().createRenderSetup()
   );
   public static final RenderPipeline CHINA_HAT_OUTLINE_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation("pipeline/china_hat_outline")
         .withVertexShader("core/position_color")
         .withFragmentShader("core/position_color")
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthTestFunction(CompareOp.GREATER_THAN_OR_EQUAL)
         .withDepthWrite(true)
         .withCull(false)
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.DEBUG_LINE_STRIP)
         .build()
   );
   public static final RenderType CHINA_HAT_OUTLINE = RenderType.create(
      "china_hat_outline", RenderSetup.builder(CHINA_HAT_OUTLINE_PIPELINE).sortOnUpload().createRenderSetup()
   );

   public ChinaHatFeatureRenderer(RenderLayerParent<AvatarRenderState, PlayerModel> var1) {
      super(var1);
   }

   public void submit(PoseStack var1, SubmitNodeCollector var2, int var3, AvatarRenderState var4, float var5, float var6) {
      Minecraft var7 = Minecraft.getInstance();
      CosmeticsModule var8 = CosmeticsModule.getInstance();
      if (var8 != null && var8.isEnabled() && (var8.hat.getValue() || var8.halo.getValue() || var8.cape.getValue() || var8.boots.getValue())) {
         if (var7.player != null) {
            boolean var9 = this.isLocalPlayer(var4, var7);
            boolean var10 = this.isFriendPlayer(var4);
            if (var9 || var10) {
               if (!var9 || !var7.options.getCameraType().isFirstPerson() || CosmeticsModule.isPreviewRendering()) {
                  if (!var9
                     || !CosmeticsModule.isViewerRendering()
                     || CosmeticsModule.isViewerPartAccessories()) {
                     SubmitNodeCollector var11 = var2;
                     if (var8.hat.getValue() || var8.halo.getValue()) {
                        var1.pushPose();
                        ((PlayerModel)this.getParentModel()).head.translateAndRotate(var1);
                        var1.rotate(Axis.ZP.rotationDegrees(180.0F));
                        var1.rotate(Axis.YP.rotationDegrees(90.0F));
                        var1.translate(0.0F, 0.5F, 0.0F);
                        if (var8.hat.getValue()) {
                           this.renderFlatHat(var1, var11, var8);
                        }

                        if (var8.halo.getValue()) {
                           this.renderHalo(var1, var11, var8);
                        }

                        var1.popPose();
                     }

                     if (var8.cape.getValue()) {
                        var1.pushPose();
                        ((PlayerModel)this.getParentModel()).body.translateAndRotate(var1);
                        var1.translate(0.0F, 0.05F, 0.18F);
                        this.renderCape(var1, var11, var8);
                        var1.popPose();
                     }

                     if (var8.boots.getValue()) {
                        var1.pushPose();
                        ((PlayerModel)this.getParentModel()).leftLeg.translateAndRotate(var1);
                        this.renderBoot(var1, var11, var8);
                        var1.popPose();
                        var1.pushPose();
                        ((PlayerModel)this.getParentModel()).rightLeg.translateAndRotate(var1);
                        this.renderBoot(var1, var11, var8);
                        var1.popPose();
                     }

                  }
               }
            }
         }
      }
   }

   private boolean isFriendPlayer(AvatarRenderState var1) {
      try {
         Minecraft var2 = Minecraft.getInstance();
         if (var2.level == null) {
            return false;
         }

         if (var2.level.getEntity(var1.id) instanceof Player var4) {
            return MoluchClient.get().friendManager().isFriend(var4.getName().getString());
         }
      } catch (Exception var5) {
      }

      return false;
   }

   private boolean isLocalPlayer(AvatarRenderState var1, Minecraft var2) {
      try {
         if (var1.id == var2.player.getId()) {
            return true;
         }
      } catch (Exception var5) {
      }

      try {
         if (var1.scoreText != null && var2.player.getName() != null) {
            return var1.scoreText.getString().equals(var2.player.getName().getString());
         }
      } catch (Exception var4) {
      }

      return false;
   }

   private void renderFlatHat(PoseStack var1, SubmitNodeCollector var2, CosmeticsModule var3) {
      var2.submitCustomGeometry(var1, CHINA_HAT, (pose, var4) -> {
      Matrix4f var5 = pose.pose();
      float var6 = 0.55F * var3.hatSize.getValue();
      float var7 = 0.31F * var3.hatSize.getValue();
      short var8 = 200;
      float var9 = 5.0F;
      int var10 = var3.color.getValue();
      var10 = ColorUtils.replAlpha(var10, var8);
      var4.addVertex(var5, 0.0F, var7, 0.0F).setColor(var10);

      for (int var11 = 0; var11 <= 128; var11++) {
         int var12 = var3.color.getValue();
         var12 = ColorUtils.replAlpha(var12, var8);
         float var13 = (float)var11 * (float) (Math.PI * 2) / 128.0F;
         float var14 = -Mth.sin((double)var13) * var6;
         float var15 = Mth.cos((double)var13) * var6;
         var4.addVertex(var5, var14, 0.0F, var15).setColor(var12);
      }

      for (int var17 = 128; var17 >= 0; var17--) {
         int var19 = var3.color.getValue();
         var19 = ColorUtils.replAlpha(var19, var8);
         float var21 = (float)var17 * (float) (Math.PI * 2) / 128.0F;
         float var22 = -Mth.sin((double)var21) * var6;
         float var23 = Mth.cos((double)var21) * var6;
         var4.addVertex(var5, var22, 0.0F, var23).setColor(var19);
      }

      var4.addVertex(var5, 0.0F, var7, 0.0F).setColor(var10);
      });
   }

   private void renderOutline(PoseStack var1, SubmitNodeCollector var2, CosmeticsModule var3) {
      var2.submitCustomGeometry(var1, CHINA_HAT_OUTLINE, (pose, var4) -> {
      Matrix4f var5 = pose.pose();
      float var6 = 0.55F * var3.hatSize.getValue();
      float var7 = 5.0F;
      short var8 = 255;

      for (int var9 = 0; var9 <= 64; var9++) {
         int var10 = var3.color.getValue();
         var10 = ColorUtils.replAlpha(var10, var8);
         float var11 = (float)var9 * (float) (Math.PI * 2) / 64.0F;
         float var12 = -Mth.sin((double)var11) * var6;
         float var13 = Mth.cos((double)var11) * var6;
         var4.addVertex(var5, var12, 0.0F, var13).setColor(var10);
      }
      });
   }

   private void renderHalo(PoseStack var1, SubmitNodeCollector var2, CosmeticsModule var3) {
      var1.translate(0.0F, 0.38F, 0.0F);
      var2.submitCustomGeometry(var1, CHINA_HAT_OUTLINE, (pose, var4) -> {
         Matrix4f var5 = pose.pose();
         float var6 = 0.38F * var3.hatSize.getValue();
         int var7 = ColorUtils.replAlpha(var3.color.getValue(), 240);
         for (int var8 = 0; var8 <= 64; var8++) {
            float var9 = (float)var8 * (float) (Math.PI * 2) / 64.0F;
            var4.addVertex(var5, -Mth.sin((double)var9) * var6, 0.0F, Mth.cos((double)var9) * var6).setColor(var7);
         }
      });
   }

   private void renderCape(PoseStack var1, SubmitNodeCollector var2, CosmeticsModule var3) {
      var2.submitCustomGeometry(var1, CHINA_HAT, (pose, var4) -> {
      Matrix4f var5 = pose.pose();
      float var6 = 0.34F;
      float var7 = 0.72F;
      int var8 = ColorUtils.replAlpha(var3.color.getValue(), 175);
      var4.addVertex(var5, -var6, 0.0F, 0.0F).setColor(var8);
      var4.addVertex(var5, var6, 0.0F, 0.0F).setColor(var8);
      var4.addVertex(var5, var6 * 0.82F, var7, 0.03F).setColor(var8);
      var4.addVertex(var5, -var6 * 0.82F, var7, 0.03F).setColor(var8);
      });
   }

   private void renderBoot(PoseStack var1, SubmitNodeCollector var2, CosmeticsModule var3) {
      var2.submitCustomGeometry(var1, CHINA_HAT, (pose, var4) -> {
      Matrix4f var5 = pose.pose();
      float var6 = 0.18F;
      float var7 = 0.16F;
      int var8 = ColorUtils.replAlpha(var3.color.getValue(), 220);
      var4.addVertex(var5, -var6, 0.0F, -0.11F).setColor(var8);
      var4.addVertex(var5, var6, 0.0F, -0.11F).setColor(var8);
      var4.addVertex(var5, var6, var7, -0.11F).setColor(var8);
      var4.addVertex(var5, -var6, var7, -0.11F).setColor(var8);
      });
   }

   private int getGradientColor(int var1, int var2, ChinaHatModule var3, float var4) {
      long var5 = System.currentTimeMillis();
      float var7 = (float)var5 / (1000.0F / var4) % (float)var2;
      return ColorUtils.fade((int)((float)var1 * (360.0F / (float)var2) + var7 * (360.0F / (float)var2)));
   }
}

