package ru.white.module.impl.render;

import ru.white.utils.render.StagedImmediateRenderer;
import ru.white.MoluchClient;
import ru.white.manager.event_impl.EmptyEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.preview.ModulePreview;
import ru.white.module.api.preview.PreviewContext;
import ru.white.module.api.preview.PreviewSettings;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ButtonSetting;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@ModuleInfoAnnotation(
   name = "Jump Circle",
   desc = "Кружочек под тобой при прижке",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class JumpCircle extends Module implements ModulePreview {
   private final List<JumpCircle.MoluchClient> circles = new ArrayList<>();
   public ButtonSetting previewButton = PreviewSettings.button(this);
   public FloatSetting size_c = new FloatSetting(this, "Размер", 1.0F, 0.2F, 3.0F, 0.1F);
   public BoolSetting glow = new BoolSetting(this, "Свечение", true);
   private final PreviewSettings previewSettings = PreviewSettings.of(this, 3.5F, 0.0F, 2.0F);
   StagedImmediateRenderer allocator = new StagedImmediateRenderer(262144);
   private static final int QUAD_BUFFER_SIZE_BYTES = 1024;
   private static final RenderPipeline TEXTURED_QUADS_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.GUI_TEXTURED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "pipeline/world/textured_quads"))
         .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, PrimitiveTopology.QUADS)
         .withCull(false)
         .withDepthTestFunction(CompareOp.GREATER_THAN_OR_EQUAL)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   public static final Function<Identifier, RenderType> ROMB_ESP = Util.memoize(var0 -> {
      RenderSetup var1 = RenderSetup.builder(TEXTURED_QUADS_PIPELINE).withTexture("Sampler0", var0).sortOnUpload().createRenderSetup();
      return RenderType.create("wtex", var1);
   });

   @PriorityAnnotation
   public void onJump(EmptyEvent var1) {
      this.circles.add(new JumpCircle.MoluchClient(mc.player.position().add(0.0, 0.05, 0.0)));
   }

   @Override
   public PreviewSettings previewSettings() {
      return this.previewSettings;
   }

   @Override
   public void previewSpawn(PreviewContext var1) {
      this.circles.add(new JumpCircle.MoluchClient(var1.anchor().add(0.0, 0.05, 0.0)));
   }

   @Override
   public void previewStop() {
      this.circles.clear();
   }

   @PriorityAnnotation
   public void onRender(WorldRenderEvent var1) {
      if (!this.circles.isEmpty()) {
         this.circles.removeIf(var0 -> System.currentTimeMillis() - var0.time > 2500L);
         if (!this.circles.isEmpty()) {
            StagedImmediateRenderer var2 = this.allocator;
            PoseStack var3 = var1.getMatrixStack();
            int var4 = ColorUtils.fade(1);
            short var5 = 255;

            for (JumpCircle.MoluchClient var7 : this.circles) {
               if (System.currentTimeMillis() - var7.time > 800L && !var7.isBack) {
                  var7.animation.run(0.0, 0.5, EasingFunctions.SINE_OUT);
                  var7.animation2.run(2.0, 0.5, EasingFunctions.SINE_OUT);
                  var7.isBack = true;
               }

               var7.animation.update();
               var7.animation2.update();
               float var8 = (float)var7.animation2.getValue();
               double var9 = var7.vector3d.x - mc.gameRenderer.mainCamera().position().x;
               double var11 = var7.vector3d.y - mc.gameRenderer.mainCamera().position().y;
               double var13 = var7.vector3d.z - mc.gameRenderer.mainCamera().position().z;
               float var15 = this.size_c.getValue() * var8;
               var3.pushPose();
               var3.translate(var9, var11, var13);
               var3.rotate(Axis.XP.rotationDegrees(90.0F));
               Pose var16 = var3.last();
               Matrix4f var17 = var16.pose();
               Matrix3f var18 = var16.normal();
               VertexConsumer var19 = var2.getBuffer(ROMB_ESP.apply(Identifier.fromNamespaceAndPath("client", "textures/visuals/jump_new.png")));
               this.drawTexturedQuad(
                  var19,
                  var17,
                  var18,
                  -var15 / 2.0F,
                  -var15 / 2.0F,
                  var15,
                  var15,
                  new int[]{ColorUtils.fade(0), ColorUtils.fade(90), ColorUtils.fade(180), ColorUtils.fade(360)},
                  (int)((float)var5 * var7.animation.get())
               );
               var3.popPose();
               if (this.glow.getValue()) {
                  var3.pushPose();
                  var3.translate(var9, var11, var13);
                  this.drawGlowLayers(var2, var3, var15, var7.animation.get());
                  var3.popPose();
               }
            }

            var2.endBatch();
         }
      }
   }

   private void drawGlowLayers(StagedImmediateRenderer var1, PoseStack var2, float var3, float var4) {
      VertexConsumer var5 = var1.getBuffer(ROMB_ESP.apply(Identifier.fromNamespaceAndPath("client", "textures/visuals/jump_new.png")));
      byte var6 = 20;
      float var7 = var3 * 0.15F;
      float var8 = var3 * 0.25F;
      Vector3f var9 = new Vector3f(0.0F, 1.0F, 0.0F);
      var2.last().normal().transform(var9);
      var9.normalize();

      for (int var10 = 0; var10 < var6; var10++) {
         float var11 = (float)var10 / (float)var6;
         float var12 = var7 * var11;
         float var13 = var4 * (1.0F - var11) * 0.15F;
         if (!(var13 <= 0.004F)) {
            float var14 = var3 + var8 * var11;
            float var15 = var14 / 2.0F;
            int var16 = (int)(var13 * 255.0F);
            Matrix4f var17 = var2.last().pose();
            int var18 = ColorUtils.fade(0);
            int var19 = ColorUtils.fade(90);
            int var20 = ColorUtils.fade(180);
            int var21 = ColorUtils.fade(270);
            var5.addVertex(var17, -var15, var12, -var15)
               .setColor(var18 >> 16 & 0xFF, var18 >> 8 & 0xFF, var18 & 0xFF, var16)
               .setUv(0.0F, 0.0F)
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(15728880)
               .setNormal(var9.x, var9.y, var9.z);
            var5.addVertex(var17, -var15, var12, var15)
               .setColor(var19 >> 16 & 0xFF, var19 >> 8 & 0xFF, var19 & 0xFF, var16)
               .setUv(0.0F, 1.0F)
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(15728880)
               .setNormal(var9.x, var9.y, var9.z);
            var5.addVertex(var17, var15, var12, var15)
               .setColor(var20 >> 16 & 0xFF, var20 >> 8 & 0xFF, var20 & 0xFF, var16)
               .setUv(1.0F, 1.0F)
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(15728880)
               .setNormal(var9.x, var9.y, var9.z);
            var5.addVertex(var17, var15, var12, -var15)
               .setColor(var21 >> 16 & 0xFF, var21 >> 8 & 0xFF, var21 & 0xFF, var16)
               .setUv(1.0F, 0.0F)
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(15728880)
               .setNormal(var9.x, var9.y, var9.z);
         }
      }
   }

   private void drawTexturedQuad(VertexConsumer var1, Matrix4f var2, Matrix3f var3, float var4, float var5, float var6, float var7, int[] var8, int var9) {
      Vector3f var10 = new Vector3f(0.0F, 0.0F, 1.0F);
      var3.transform(var10);
      var10.normalize();
      float var13 = var4 + var6;
      float var14 = var5 + var7;
      var1.addVertex(var2, var4, var5, 0.0F)
         .setColor(ColorUtils.replAlpha(var8[0], var9))
         .setUv(0.0F, 1.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(var10.x, var10.y, var10.z);
      var1.addVertex(var2, var13, var5, 0.0F)
         .setColor(ColorUtils.replAlpha(var8[1], var9))
         .setUv(1.0F, 1.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(var10.x, var10.y, var10.z);
      var1.addVertex(var2, var13, var14, 0.0F)
         .setColor(ColorUtils.replAlpha(var8[2], var9))
         .setUv(1.0F, 0.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(var10.x, var10.y, var10.z);
      var1.addVertex(var2, var4, var14, 0.0F)
         .setColor(ColorUtils.replAlpha(var8[3], var9))
         .setUv(0.0F, 0.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(var10.x, var10.y, var10.z);
   }

   @Environment(EnvType.CLIENT)
   class MoluchClient {
      final Vec3 vector3d;
      final long time;
      final Animator animation = new Animator();
      final Animator animation2 = new Animator();
      boolean isBack;

      public MoluchClient(Vec3 var2) {
         this.vector3d = var2;
         this.time = System.currentTimeMillis();
         this.animation.run(1.0, 0.5, EasingFunctions.SINE_OUT);
         this.animation2.run(1.0, 0.5, EasingFunctions.SINE_OUT);
      }
   }
}

