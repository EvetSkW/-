package ru.white.module.impl.render;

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

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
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
   BufferAllocator allocator = new BufferAllocator(262144);
   private static final int QUAD_BUFFER_SIZE_BYTES = 1024;
   private static final RenderPipeline TEXTURED_QUADS_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.POSITION_TEX_COLOR_SNIPPET})
         .withLocation(Identifier.of("client", "pipeline/world/textured_quads"))
         .withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, DrawMode.QUADS)
         .withCull(false)
         .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   public static final Function<Identifier, RenderLayer> ROMB_ESP = Util.memoize(var0 -> {
      RenderSetup var1 = RenderSetup.builder(TEXTURED_QUADS_PIPELINE).texture("Sampler0", var0).translucent().expectedBufferSize(1536).build();
      return RenderLayer.of("wtex", var1);
   });

   @PriorityAnnotation
   public void onJump(EmptyEvent var1) {
      this.circles.add(new JumpCircle.MoluchClient(mc.player.getEntityPos().add(0.0, 0.05, 0.0)));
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
            Immediate var2 = VertexConsumerProvider.immediate(this.allocator);
            MatrixStack var3 = var1.getMatrixStack();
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
               double var9 = var7.vector3d.x - mc.gameRenderer.getCamera().getCameraPos().x;
               double var11 = var7.vector3d.y - mc.gameRenderer.getCamera().getCameraPos().y;
               double var13 = var7.vector3d.z - mc.gameRenderer.getCamera().getCameraPos().z;
               float var15 = this.size_c.getValue() * var8;
               var3.push();
               var3.translate(var9, var11, var13);
               var3.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
               Entry var16 = var3.peek();
               Matrix4f var17 = var16.getPositionMatrix();
               Matrix3f var18 = var16.getNormalMatrix();
               VertexConsumer var19 = var2.getBuffer(ROMB_ESP.apply(Identifier.of("client", "textures/visuals/jump_new.png")));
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
               var3.pop();
               if (this.glow.getValue()) {
                  var3.push();
                  var3.translate(var9, var11, var13);
                  this.drawGlowLayers(var2, var3, var15, var7.animation.get());
                  var3.pop();
               }
            }

            var2.draw();
         }
      }
   }

   private void drawGlowLayers(Immediate var1, MatrixStack var2, float var3, float var4) {
      VertexConsumer var5 = var1.getBuffer(ROMB_ESP.apply(Identifier.of("client", "textures/visuals/jump_new.png")));
      byte var6 = 20;
      float var7 = var3 * 0.15F;
      float var8 = var3 * 0.25F;
      Vector3f var9 = new Vector3f(0.0F, 1.0F, 0.0F);
      var2.peek().getNormalMatrix().transform(var9);
      var9.normalize();

      for (int var10 = 0; var10 < var6; var10++) {
         float var11 = (float)var10 / (float)var6;
         float var12 = var7 * var11;
         float var13 = var4 * (1.0F - var11) * 0.15F;
         if (!(var13 <= 0.004F)) {
            float var14 = var3 + var8 * var11;
            float var15 = var14 / 2.0F;
            int var16 = (int)(var13 * 255.0F);
            Matrix4f var17 = var2.peek().getPositionMatrix();
            int var18 = ColorUtils.fade(0);
            int var19 = ColorUtils.fade(90);
            int var20 = ColorUtils.fade(180);
            int var21 = ColorUtils.fade(270);
            var5.vertex(var17, -var15, var12, -var15)
               .color(var18 >> 16 & 0xFF, var18 >> 8 & 0xFF, var18 & 0xFF, var16)
               .texture(0.0F, 0.0F)
               .overlay(OverlayTexture.DEFAULT_UV)
               .light(15728880)
               .normal(var9.x, var9.y, var9.z);
            var5.vertex(var17, -var15, var12, var15)
               .color(var19 >> 16 & 0xFF, var19 >> 8 & 0xFF, var19 & 0xFF, var16)
               .texture(0.0F, 1.0F)
               .overlay(OverlayTexture.DEFAULT_UV)
               .light(15728880)
               .normal(var9.x, var9.y, var9.z);
            var5.vertex(var17, var15, var12, var15)
               .color(var20 >> 16 & 0xFF, var20 >> 8 & 0xFF, var20 & 0xFF, var16)
               .texture(1.0F, 1.0F)
               .overlay(OverlayTexture.DEFAULT_UV)
               .light(15728880)
               .normal(var9.x, var9.y, var9.z);
            var5.vertex(var17, var15, var12, -var15)
               .color(var21 >> 16 & 0xFF, var21 >> 8 & 0xFF, var21 & 0xFF, var16)
               .texture(1.0F, 0.0F)
               .overlay(OverlayTexture.DEFAULT_UV)
               .light(15728880)
               .normal(var9.x, var9.y, var9.z);
         }
      }
   }

   private void drawTexturedQuad(VertexConsumer var1, Matrix4f var2, Matrix3f var3, float var4, float var5, float var6, float var7, int[] var8, int var9) {
      Vector3f var10 = new Vector3f(0.0F, 0.0F, 1.0F);
      var3.transform(var10);
      var10.normalize();
      float var13 = var4 + var6;
      float var14 = var5 + var7;
      var1.vertex(var2, var4, var5, 0.0F)
         .color(ColorUtils.replAlpha(var8[0], var9))
         .texture(0.0F, 1.0F)
         .overlay(OverlayTexture.DEFAULT_UV)
         .light(15728880)
         .normal(var10.x, var10.y, var10.z);
      var1.vertex(var2, var13, var5, 0.0F)
         .color(ColorUtils.replAlpha(var8[1], var9))
         .texture(1.0F, 1.0F)
         .overlay(OverlayTexture.DEFAULT_UV)
         .light(15728880)
         .normal(var10.x, var10.y, var10.z);
      var1.vertex(var2, var13, var14, 0.0F)
         .color(ColorUtils.replAlpha(var8[2], var9))
         .texture(1.0F, 0.0F)
         .overlay(OverlayTexture.DEFAULT_UV)
         .light(15728880)
         .normal(var10.x, var10.y, var10.z);
      var1.vertex(var2, var4, var14, 0.0F)
         .color(ColorUtils.replAlpha(var8[3], var9))
         .texture(0.0F, 0.0F)
         .overlay(OverlayTexture.DEFAULT_UV)
         .light(15728880)
         .normal(var10.x, var10.y, var10.z);
   }

   @Environment(EnvType.CLIENT)
   class MoluchClient {
      final Vec3d vector3d;
      final long time;
      final Animator animation = new Animator();
      final Animator animation2 = new Animator();
      boolean isBack;

      public MoluchClient(Vec3d var2) {
         this.vector3d = var2;
         this.time = System.currentTimeMillis();
         this.animation.run(1.0, 0.5, EasingFunctions.SINE_OUT);
         this.animation2.run(1.0, 0.5, EasingFunctions.SINE_OUT);
      }
   }
}

