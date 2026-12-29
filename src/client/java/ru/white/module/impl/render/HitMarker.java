package ru.white.module.impl.render;

import ru.white.utils.render.StagedImmediateRenderer;
import ru.white.MoluchClient;
import ru.white.manager.event_impl.AttackTargetEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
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
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

@ModuleInfoAnnotation(
   name = "HitMarker",
   desc = "Показывает маркер в точке удара",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public final class HitMarker extends Module {
   private static HitMarker instance;
   private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("client", "textures/cross/cross.png");
   private static final int MAX_MARKERS = 32;
   public final FloatSetting size = new FloatSetting(this, "Размер", 0.5F, 0.1F, 2.0F, 0.05F);
   public final FloatSetting appearTime = new FloatSetting(
      this, "Время появления", 100.0F, 50.0F, 500.0F, 10.0F
   );
   public final FloatSetting holdTime = new FloatSetting(
      this, "Время показа", 300.0F, 100.0F, 1000.0F, 50.0F
   );
   public final FloatSetting fadeTime = new FloatSetting(
      this, "Время исчезновения", 200.0F, 50.0F, 500.0F, 10.0F
   );
   public final BoolSetting glow = new BoolSetting(this, "Свечение", true);
   public final BoolSetting scaleAnimation = new BoolSetting(this, "Анимация масштаба", true);
   private static final RenderPipeline MARKER_ADD_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "pipeline/hit_marker_add"))
         .withVertexShader("core/position_tex_color")
         .withFragmentShader("core/position_tex_color")
         .withSampler("Sampler0")
         .withBlend(BlendFunction.LIGHTNING)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, PrimitiveTopology.QUADS)
         .build()
   );
   private static final RenderPipeline MARKER_BLEND_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "pipeline/hit_marker_blend"))
         .withVertexShader("core/position_tex_color")
         .withFragmentShader("core/position_tex_color")
         .withSampler("Sampler0")
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false)
         .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, PrimitiveTopology.QUADS)
         .build()
   );
   private static final Function<Boolean, RenderType> MARKER_LAYER = Util.memoize(
      var0 -> RenderType.create(
            var0 ? "hit_marker_add" : "hit_marker_blend",
            RenderSetup.builder(var0 ? MARKER_ADD_PIPELINE : MARKER_BLEND_PIPELINE)
               .withTexture("Sampler0", TEXTURE)
               .sortOnUpload()

               .createRenderSetup()
         )
   );
   private final StagedImmediateRenderer allocator = new StagedImmediateRenderer(32768);
   private final List<HitMarker.MoluchClient> markers = new ArrayList<>();

   public HitMarker() {
      instance = this;
   }

   public static HitMarker getInstance() {
      return instance;
   }

   @Override
   protected void onEnable() {
      this.markers.clear();
   }

   @Override
   protected void onDisable() {
      this.markers.clear();
   }

   @PriorityAnnotation
   public void onAttack(AttackTargetEvent var1) {
      if (this.isEnabled() && mc.player != null && mc.level != null) {
         Entity var2 = var1.getTarget();
         if (var2 != null && var2.isAlive()) {
            Vec3 var3 = mc.player.getEyePosition(1.0F);
            Vec3 var4 = mc.player.getViewVector(1.0F);
            Vec3 var5 = var2.getBoundingBox().getCenter();
            double var6 = Math.max(var3.distanceTo(var5) + 1.0, 6.0);
            Vec3 var8 = var3.add(var4.scale(var6));
            Vec3 var9 = var2.getBoundingBox().clip(var3, var8).orElseGet(() -> var3.add(var4.scale(var3.distanceTo(var5))));
            this.markers
               .add(
                  new HitMarker.MoluchClient(
                     var9,
                     System.currentTimeMillis(),
                     this.appearTime.getValue().longValue(),
                     this.holdTime.getValue().longValue(),
                     this.fadeTime.getValue().longValue()
                  )
               );

            while (this.markers.size() > 32) {
               this.markers.remove(0);
            }
         }
      }
   }

   @PriorityAnnotation
   public void onRender3D(WorldRenderEvent var1) {
      if (this.isEnabled() && mc.player != null && mc.level != null && !this.markers.isEmpty()) {
         long var2 = System.currentTimeMillis();
         this.markers.removeIf(var2x -> var2 - var2x.start >= var2x.appear + var2x.hold + var2x.fade);
         if (!this.markers.isEmpty()) {
            int var4 = ColorUtils.getClientColor1(1);
            int var5 = var4 >> 16 & 0xFF;
            int var6 = var4 >> 8 & 0xFF;
            int var7 = var4 & 0xFF;
            PoseStack var8 = var1.getMatrixStack();
            Vec3 var9 = mc.gameRenderer.mainCamera().position();
            float var10 = this.size.getValue();
            boolean var11 = this.glow.getValue();
            this.allocator.clear();
            StagedImmediateRenderer var12 = this.allocator;
            VertexConsumer var13 = var12.getBuffer(MARKER_LAYER.apply(var11));

            for (HitMarker.MoluchClient var15 : this.markers) {
               long var16 = var2 - var15.start;
               float var18 = phaseAlpha(var16, var15);
               if (!(var18 <= 0.01F)) {
                  var8.pushPose();
                  var8.translate(
                     var15.point.x - var9.x, var15.point.y - var9.y, var15.point.z - var9.z
                  );
                  var8.rotate(Axis.YP.rotationDegrees(-mc.gameRenderer.mainCamera().yRot()));
                  var8.rotate(Axis.XP.rotationDegrees(mc.gameRenderer.mainCamera().xRot()));
                  float var19 = var10;
                  if (this.scaleAnimation.getValue()) {
                     var19 = var10 * phaseScale(var16, var15);
                  }

                  var8.scale(var19, var19, 1.0F);
                  quad(var13, var8.last().pose(), var5, var6, var7, (int)(var18 * 255.0F));
                  var8.popPose();
               }
            }

            var12.endBatch();
         }
      }
   }

   private static float phaseAlpha(long var0, HitMarker.MoluchClient var2) {
      if (var0 < var2.appear) {
         float var6 = (float)var0 / (float)var2.appear;
         return 1.0F - (float)Math.pow(1.0 - (double)var6, 3.0);
      } else if (var0 < var2.appear + var2.hold) {
         return 1.0F;
      } else {
         long var3 = var0 - var2.appear - var2.hold;
         float var5 = Math.min(1.0F, (float)var3 / (float)var2.fade);
         return 1.0F - var5 * var5 * var5;
      }
   }

   private static float phaseScale(long var0, HitMarker.MoluchClient var2) {
      if (var0 < var2.appear) {
         float var6 = (float)var0 / (float)var2.appear;
         return 0.5F + 0.5F * (1.0F + 2.70158F * (float)Math.pow((double)var6 - 1.0, 3.0) + 1.70158F * (float)Math.pow((double)var6 - 1.0, 2.0));
      } else if (var0 < var2.appear + var2.hold) {
         return 1.0F;
      } else {
         long var3 = var0 - var2.appear - var2.hold;
         float var5 = Math.min(1.0F, (float)var3 / (float)var2.fade);
         return 1.0F - 0.3F * var5 * var5 * var5;
      }
   }

   private static void quad(VertexConsumer var0, Matrix4f var1, int var2, int var3, int var4, int var5) {
      var0.addVertex(var1, -0.5F, -0.5F, 0.0F).setColor(var2, var3, var4, var5).setUv(0.0F, 1.0F);
      var0.addVertex(var1, 0.5F, -0.5F, 0.0F).setColor(var2, var3, var4, var5).setUv(1.0F, 1.0F);
      var0.addVertex(var1, 0.5F, 0.5F, 0.0F).setColor(var2, var3, var4, var5).setUv(1.0F, 0.0F);
      var0.addVertex(var1, -0.5F, 0.5F, 0.0F).setColor(var2, var3, var4, var5).setUv(0.0F, 0.0F);
   }

   @Environment(EnvType.CLIENT)
   static final class MoluchClient {
      final Vec3 point;
      final long start;
      final long appear;
      final long hold;
      final long fade;

      MoluchClient(Vec3 var1, long var2, long var4, long var6, long var8) {
         this.point = var1;
         this.start = var2;
         this.appear = var4;
         this.hold = var6;
         this.fade = var8;
      }
   }
}

