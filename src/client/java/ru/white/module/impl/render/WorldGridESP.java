package ru.white.module.impl.render;

import ru.white.utils.render.StagedImmediateRenderer;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ColorSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.util.function.Function;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@ModuleInfoAnnotation(
   name = "World Cubes",
   desc = "Сетка по миру со свечением",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class WorldGridESP extends Module {
   public ModeSetting typeColor = new ModeSetting(this, "Режим цвета", "Тема", "Свой");
   public ColorSetting tintColor = new ColorSetting(this, "Цвет", -16711681).setVisible(() -> this.typeColor.is("Свой"));
   public FloatSetting range = new FloatSetting(this, "Радиус (ячейки)", 4.0F, 1.0F, 30.0F, 1.0F);
   public FloatSetting vRange = new FloatSetting(this, "Высота (ячейки)", 2.0F, 1.0F, 20.0F, 1.0F);
   public FloatSetting lineAlphaS = new FloatSetting(
      this, "Прозрачность линий", 0.22F, 0.04F, 1.0F, 0.02F
   );
   public BoolSetting showGlow = new BoolSetting(this, "Свечение в углах", true);
   public FloatSetting glowSize = new FloatSetting(this, "Размер свечения", 0.08F, 0.02F, 1.0F, 0.02F)
      .setVisible(() -> this.showGlow.getValue());
   public FloatSetting glowBright = new FloatSetting(this, "Яркость свечения", 1.8F, 0.5F, 4.0F, 0.1F)
      .setVisible(() -> this.showGlow.getValue());
   private final Animator shiftAnim = new Animator();
   private int currOx;
   private int currOy;
   private int currOz;
   private int prevOx;
   private int prevOy;
   private int prevOz;
   private boolean firstFrame = true;
   private static final int CELL = 12;
   private final StagedImmediateRenderer allocator = new StagedImmediateRenderer(262144);
   public static final RenderPipeline ROMB_ESP_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation("pipeline/wtex")
         .withVertexShader("core/position_tex_color")
         .withFragmentShader("core/position_tex_color")
         .withSampler("Sampler0")
         .withBlend(BlendFunction.LIGHTNING)
         .withDepthTestFunction(CompareOp.GREATER_THAN_OR_EQUAL)
         .withCull(false)
         .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, PrimitiveTopology.QUADS)
         .build()
   );
   public static final Function<Identifier, RenderType> ROMB_ESP = Util.memoize(var0 -> {
      RenderSetup var1 = RenderSetup.builder(ROMB_ESP_PIPELINE).withTexture("Sampler0", var0).sortOnUpload().createRenderSetup();
      return RenderType.create("wtex", var1);
   });
   private static final RenderPipeline LINE_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "world_cubes_grid"))
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.DEBUG_LINES)
         .withCull(false)
         .withDepthTestFunction(CompareOp.GREATER_THAN_OR_EQUAL)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final RenderType LINE_LAYER = RenderType.create(
      "world_cubes_lines", RenderSetup.builder(LINE_PIPELINE).createRenderSetup()
   );

   public int getColor() {
      return this.typeColor.is("Тема") ? ColorUtils.getClientColor1(1) : this.tintColor.getValue();
   }

   @Override
   protected void onEnable() {
      this.firstFrame = true;
   }

   @PriorityAnnotation
   public void onRender3D(WorldRenderEvent var1) {
      if (mc.player != null && mc.level != null) {
         int var2 = snapDown(mc.player.getX());
         int var3 = snapDown(mc.player.getY());
         int var4 = snapDown(mc.player.getZ());
         if (this.firstFrame) {
            this.currOx = var2;
            this.currOy = var3;
            this.currOz = var4;
            this.prevOx = var2;
            this.prevOy = var3;
            this.prevOz = var4;
            this.shiftAnim.set(1.0);
            this.firstFrame = false;
         } else if (var2 != this.currOx || var3 != this.currOy || var4 != this.currOz) {
            this.prevOx = this.currOx;
            this.prevOy = this.currOy;
            this.prevOz = this.currOz;
            this.currOx = var2;
            this.currOy = var3;
            this.currOz = var4;
            this.shiftAnim.set(0.0);
            this.shiftAnim.run(1.0, 0.25, EasingFunctions.QUAD_OUT);
         }

         this.shiftAnim.update();
         float var5 = this.shiftAnim.get();
         int var6 = this.getColor();
         int var7 = var6 >> 16 & 0xFF;
         int var8 = var6 >> 8 & 0xFF;
         int var9 = var6 & 0xFF;
         float var10 = this.lineAlphaS.getValue() * 255.0F;
         int var11 = this.range.getValue().intValue();
         int var12 = this.vRange.getValue().intValue();
         Vec3 var13 = mc.gameRenderer.mainCamera().position();
         PoseStack var14 = var1.getMatrixStack();
         Matrix4f var15 = var14.last().pose();
         StagedImmediateRenderer var16 = this.allocator;
         VertexConsumer var17 = var16.getBuffer(LINE_LAYER);
         if (var5 < 0.999F) {
            int var18 = (int)(var10 * (1.0F - var5));
            this.drawLines(var17, var15, var13, this.prevOx, this.prevOy, this.prevOz, var7, var8, var9, var18, var11, var12);
         }

         int var22 = (int)(var10 * var5);
         this.drawLines(var17, var15, var13, this.currOx, this.currOy, this.currOz, var7, var8, var9, var22, var11, var12);
         if (this.showGlow.getValue()) {
            float var19 = this.glowSize.getValue();
            float var20 = this.glowBright.getValue();
            int var21 = Math.min(255, (int)(15.0F * var5 * var20));
            this.drawGlows(
               var16,
               ROMB_ESP.apply(CustomParticles.iiliilliliilliliilliliillilliililliililiililli.BLOOM.texture()),
               var15,
               var13,
               this.currOx,
               this.currOy,
               this.currOz,
               var7,
               var8,
               var9,
               var21,
               var19 * 2.0F,
               var11,
               var12
            );
            var21 = Math.min(255, (int)(255.0F * var5 * var20));
            this.drawGlows(
               var16,
               ROMB_ESP.apply(CustomParticles.iiliilliliilliliilliliillilliililliililiililli.CIRCLE.texture()),
               var15,
               var13,
               this.currOx,
               this.currOy,
               this.currOz,
               var7,
               var8,
               var9,
               var21,
               var19,
               var11,
               var12
            );
         }

         var16.endBatch();
      }
   }

   private void drawLines(
      VertexConsumer var1, Matrix4f var2, Vec3 var3, int var4, int var5, int var6, int var7, int var8, int var9, int var10, int var11, int var12
   ) {
      if (var10 > 0) {
         int var13 = var4 - var11 * 12;
         int var14 = var4 + var11 * 12;
         int var15 = var6 - var11 * 12;
         int var16 = var6 + var11 * 12;
         int var17 = var5 - (var12 - 1) * 12;
         int var18 = var5 + var12 * 12;

         for (int var19 = var13; var19 <= var14; var19 += 12) {
            for (int var20 = var15; var20 <= var16; var20 += 12) {
               float var21 = (float)((double)var19 - var3.x);
               float var22 = (float)((double)var20 - var3.z);
               var1.addVertex(var2, var21, (float)((double)var17 - var3.y), var22).setColor(var7, var8, var9, var10);
               var1.addVertex(var2, var21, (float)((double)var18 - var3.y), var22).setColor(var7, var8, var9, var10);
            }
         }

         for (int var23 = var17; var23 <= var18; var23 += 12) {
            float var25 = (float)((double)var23 - var3.y);

            for (int var27 = var15; var27 <= var16; var27 += 12) {
               float var29 = (float)((double)var27 - var3.z);
               var1.addVertex(var2, (float)((double)var13 - var3.x), var25, var29).setColor(var7, var8, var9, var10);
               var1.addVertex(var2, (float)((double)var14 - var3.x), var25, var29).setColor(var7, var8, var9, var10);
            }
         }

         for (int var24 = var17; var24 <= var18; var24 += 12) {
            float var26 = (float)((double)var24 - var3.y);

            for (int var28 = var13; var28 <= var14; var28 += 12) {
               float var30 = (float)((double)var28 - var3.x);
               var1.addVertex(var2, var30, var26, (float)((double)var15 - var3.z)).setColor(var7, var8, var9, var10);
               var1.addVertex(var2, var30, var26, (float)((double)var16 - var3.z)).setColor(var7, var8, var9, var10);
            }
         }
      }
   }

   private void drawGlows(
      StagedImmediateRenderer var1,
      RenderType var2,
      Matrix4f var3,
      Vec3 var4,
      int var5,
      int var6,
      int var7,
      int var8,
      int var9,
      int var10,
      int var11,
      float var12,
      int var13,
      int var14
   ) {
      if (var11 > 0) {
         int var15 = var5 - var13 * 12;
         int var16 = var5 + var13 * 12;
         int var17 = var7 - var13 * 12;
         int var18 = var7 + var13 * 12;
         int var19 = var6 - (var14 - 1) * 12;
         int var20 = var6 + var14 * 12;
         Camera var21 = mc.gameRenderer.mainCamera();
         Quaternionf var22 = var21.rotation();
         Vector3f var23 = new Vector3f(-var12, -var12, 0.0F).rotate(var22);
         Vector3f var24 = new Vector3f(var12, -var12, 0.0F).rotate(var22);
         Vector3f var25 = new Vector3f(var12, var12, 0.0F).rotate(var22);
         Vector3f var26 = new Vector3f(-var12, var12, 0.0F).rotate(var22);
         float var27 = (float)Math.toRadians((double)var21.yRot());
         float var28 = (float)Math.toRadians((double)var21.xRot());
         float var29 = (float)Math.cos((double)var28);
         float var30 = (float)(-Math.sin((double)var27) * (double)var29);
         float var31 = (float)(-Math.sin((double)var28));
         float var32 = (float)(Math.cos((double)var27) * (double)var29);
         VertexConsumer var33 = var1.getBuffer(var2);

         for (int var34 = var15; var34 <= var16; var34 += 12) {
            for (int var35 = var19; var35 <= var20; var35 += 12) {
               for (int var36 = var17; var36 <= var18; var36 += 12) {
                  float var37 = (float)((double)var34 - var4.x);
                  float var38 = (float)((double)var35 - var4.y);
                  float var39 = (float)((double)var36 - var4.z);
                  if (!(var37 * var30 + var38 * var31 + var39 * var32 < -var12 * 2.0F)) {
                     var33.addVertex(var3, var37 + var23.x, var38 + var23.y, var39 + var23.z)
                        .setColor(var8, var9, var10, var11)
                        .setUv(0.0F, 1.0F)
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(15728880)
                        .setNormal(0.0F, 0.0F, 1.0F);
                     var33.addVertex(var3, var37 + var24.x, var38 + var24.y, var39 + var24.z)
                        .setColor(var8, var9, var10, var11)
                        .setUv(1.0F, 1.0F)
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(15728880)
                        .setNormal(0.0F, 0.0F, 1.0F);
                     var33.addVertex(var3, var37 + var25.x, var38 + var25.y, var39 + var25.z)
                        .setColor(var8, var9, var10, var11)
                        .setUv(1.0F, 0.0F)
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(15728880)
                        .setNormal(0.0F, 0.0F, 1.0F);
                     var33.addVertex(var3, var37 + var26.x, var38 + var26.y, var39 + var26.z)
                        .setColor(var8, var9, var10, var11)
                        .setUv(0.0F, 0.0F)
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(15728880)
                        .setNormal(0.0F, 0.0F, 1.0F);
                  }
               }
            }
         }
      }
   }

   private static int snapDown(double var0) {
      return (int)Math.floor(var0 / 12.0) * 12;
   }
}
