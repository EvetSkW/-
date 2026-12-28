package ru.white.module.impl.render;

import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ColorSetting;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.render.GlassBlurCompositor;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import java.util.Collections;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import org.joml.Matrix4f;

@ModuleInfoAnnotation(
   name = "Glass Block",
   category = ModuleCategory.RENDER,
   desc = "Делает наведенный блок стеклянным"
)
@Environment(EnvType.CLIENT)
public class GlassBlock extends Module {
   private static GlassBlock instance;
   public BoolSetting enableBlur = new BoolSetting(this, "Блюр", true);
   public FloatSetting blurRadius = new FloatSetting(this, "Сила размытия", 2.5F, 1.0F, 5.0F, 0.1F)
      .setVisible(() -> this.enableBlur.getValue());
   public FloatSetting blurIterations = new FloatSetting(this, "Качество", 3.0F, 1.0F, 5.0F, 1.0F)
      .setVisible(() -> this.enableBlur.getValue());
   public FloatSetting saturation = new FloatSetting(this, "Насыщенность", 0.0F, 0.0F, 2.0F, 0.1F)
      .setVisible(() -> this.enableBlur.getValue());
   public BoolSetting enableTint = new BoolSetting(this, "Оттенок", false);
   public FloatSetting tintIntensity = new FloatSetting(this, "Сила оттенка", 0.2F, 0.0F, 0.5F, 0.01F)
      .setVisible(() -> this.enableBlur.getValue() && this.enableTint.getValue());
   public ColorSetting tintColor = new ColorSetting(this, "Цвет оттенка", -16711681).setVisible(() -> this.enableTint.getValue());
   public BoolSetting enableEdgeGlow = new BoolSetting(this, "Свечение краёв", true);
   public FloatSetting edgeGlowIntensity = new FloatSetting(
         this, "Сила свечения", 0.2F, 0.0F, 1.0F, 0.01F
      )
      .setVisible(() -> this.enableEdgeGlow.getValue());
   public BoolSetting shimmer = new BoolSetting(this, "Шиммер", true)
      .setVisible(() -> this.enableEdgeGlow.getValue());
   public FloatSetting shimmerWidth = new FloatSetting(
         this, "Ширина шиммера", 0.04F, 0.01F, 0.15F, 0.01F
      )
      .setVisible(() -> this.enableEdgeGlow.getValue() && this.shimmer.getValue());
   public FloatSetting shimmerPeriod = new FloatSetting(
         this, "Период шиммера", 5.0F, 1.0F, 15.0F, 0.5F
      )
      .setVisible(() -> this.enableEdgeGlow.getValue() && this.shimmer.getValue());
   public FloatSetting moveSpeed = new FloatSetting(
      this, "Скорость перемещения", 0.18F, 0.05F, 0.6F, 0.01F
   );
   private final BufferAllocator allocator = new BufferAllocator(16384);
   private final Animator moveAnimation = new Animator();
   private final Animator alphaAnimation = new Animator();
   private BlockPos targetPos;
   private BlockPos lastTargetPos;
   private Vec3d fromOrigin = Vec3d.ZERO;
   private Vec3d toOrigin = Vec3d.ZERO;
   private List<Box> targetBoxes = Collections.emptyList();
   private static final RenderPipeline MASK_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.POSITION_COLOR_SNIPPET})
         .withLocation(Identifier.of("client", "glass_block_mask"))
         .withVertexFormat(VertexFormats.POSITION_COLOR, DrawMode.QUADS)
         .withCull(false)
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withDepthWrite(false)
         .withBlend(BlendFunction.TRANSLUCENT)
         .build()
   );
   private static final RenderLayer MASK_LAYER = RenderLayer.of(
      "glass_block_mask", RenderSetup.builder(MASK_PIPELINE).expectedBufferSize(4096).build()
   );

   public GlassBlock() {
      instance = this;
   }

   public static GlassBlock getInstance() {
      return instance;
   }

   @Override
   protected void onEnable() {
      this.targetPos = null;
      this.lastTargetPos = null;
      this.fromOrigin = Vec3d.ZERO;
      this.toOrigin = Vec3d.ZERO;
      this.moveAnimation.set(1.0);
      this.alphaAnimation.set(0.0);
      GlassBlurCompositor var1 = GlassBlurCompositor.getInstance();
      var1.invalidate();
      var1.setEnabled(true);
      this.updateRendererSettings();
   }

   @Override
   protected void onDisable() {
      GlassBlurCompositor.getInstance().setEnabled(false);
      this.targetPos = null;
      this.lastTargetPos = null;
      this.targetBoxes = Collections.emptyList();
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      if (this.isEnabled()) {
         this.targetPos = null;
         this.lastTargetPos = null;
         this.targetBoxes = Collections.emptyList();
         GlassBlurCompositor var2 = GlassBlurCompositor.getInstance();
         var2.invalidate();
         var2.setEnabled(true);
         this.updateRendererSettings();
      }
   }

   @PriorityAnnotation
   public void onRender3D(WorldRenderEvent var1) {
      if (this.isEnabled() && mc.world != null && mc.player != null) {
         this.updateTarget();
         this.moveAnimation.update();
         this.alphaAnimation.update();
         if (!(this.alphaAnimation.get() <= 0.01F) && !this.targetBoxes.isEmpty()) {
            GlassBlurCompositor var2 = GlassBlurCompositor.getInstance();
            this.updateRendererSettings();
            if (var2.captureSceneBeforeBlock()) {
               this.renderMask(var1, this.getAnimatedOrigin(), this.alphaAnimation.get());
               var2.captureSceneAfterBlock();
               var2.renderGlassEffect();
            }
         }
      }
   }

   private void updateTarget() {
      BlockPos var1 = this.getLookedBlock();
      if (var1 != null) {
         BlockState var2 = mc.world.getBlockState(var1);
         VoxelShape var3 = var2.getOutlineShape(mc.world, var1);
         if (var3.isEmpty()) {
            var3 = var2.getCollisionShape(mc.world, var1);
         }

         List var4 = var3.isEmpty() ? Collections.singletonList(new Box(0.0, 0.0, 0.0, 1.0, 1.0, 1.0)) : var3.getBoundingBoxes();
         this.targetBoxes = var4;
      }

      if (var1 == null) {
         this.targetPos = null;
         this.alphaAnimation.run(0.0, (double)this.moveSpeed.getValue().floatValue(), EasingFunctions.QUAD_OUT, true);
      } else {
         if (!var1.equals(this.targetPos)) {
            this.fromOrigin = this.lastTargetPos == null ? Vec3d.of(var1) : this.getAnimatedOrigin();
            this.toOrigin = Vec3d.of(var1);
            this.targetPos = var1;
            this.lastTargetPos = var1;
            this.moveAnimation.set(0.0);
            this.moveAnimation.run(1.0, (double)this.moveSpeed.getValue().floatValue(), EasingFunctions.QUAD_OUT);
         }

         this.alphaAnimation.run(1.0, (double)(this.moveSpeed.getValue() * 0.75F), EasingFunctions.QUAD_OUT, true);
      }
   }

   private BlockPos getLookedBlock() {
      HitResult var1 = mc.crosshairTarget;
      if (var1 instanceof BlockHitResult var2 && var1.getType() == Type.BLOCK) {
         BlockPos var3 = var2.getBlockPos();
         if (mc.world != null && !mc.world.getBlockState(var3).isAir()) {
            return var3;
         }

         return null;
      }

      return null;
   }

   private Vec3d getAnimatedOrigin() {
      float var1 = this.moveAnimation.get();
      return new Vec3d(
         this.fromOrigin.x + (this.toOrigin.x - this.fromOrigin.x) * (double)var1,
         this.fromOrigin.y + (this.toOrigin.y - this.fromOrigin.y) * (double)var1,
         this.fromOrigin.z + (this.toOrigin.z - this.fromOrigin.z) * (double)var1
      );
   }

   private void renderMask(WorldRenderEvent var1, Vec3d var2, float var3) {
      Immediate var4 = VertexConsumerProvider.immediate(this.allocator);
      VertexConsumer var5 = var4.getBuffer(MASK_LAYER);
      Matrix4f var6 = var1.getMatrixStack().peek().getPositionMatrix();
      Vec3d var7 = mc.gameRenderer.getCamera().getCameraPos();
      int var8 = (int)(255.0F * var3) << 24 | 16777215;

      for (Box var10 : this.targetBoxes) {
         double var11 = var2.x + var10.minX - var7.x;
         double var13 = var2.y + var10.minY - var7.y;
         double var15 = var2.z + var10.minZ - var7.z;
         double var17 = var2.x + var10.maxX - var7.x;
         double var19 = var2.y + var10.maxY - var7.y;
         double var21 = var2.z + var10.maxZ - var7.z;
         drawBox(var5, var6, var11, var13, var15, var17, var19, var21, var8);
      }

      var4.draw();
   }

   private void updateRendererSettings() {
      GlassBlurCompositor var1 = GlassBlurCompositor.getInstance();
      var1.setBlurEnabled(this.enableBlur.getValue());
      var1.setBlurRadius(this.blurRadius.getValue());
      var1.setBlurIterations(this.blurIterations.getValue().intValue());
      var1.setSaturation(this.saturation.getValue());
      var1.setReflect(true);
      if (this.enableBlur.getValue() && this.enableTint.getValue()) {
         var1.setTintColor(this.tintColor.getValue());
         var1.setTintIntensity(this.tintIntensity.getValue());
      } else {
         var1.setTintColor(0);
         var1.setTintIntensity(0.0F);
      }

      var1.setOutlineEnabled(this.enableEdgeGlow.getValue());
      if (this.enableEdgeGlow.getValue()) {
         float var2 = this.edgeGlowIntensity.getValue() * 20.0F;
         var1.setOutlineGlowStrength(var2);
         int var3 = this.enableTint.getValue() ? this.tintColor.getValue() : -1;
         var1.setOutlineColor(var3);
         var1.setShimmerEnabled(this.shimmer.getValue());
         var1.setShimmerWidth(this.shimmerWidth.getValue());
         var1.setShimmerPeriodSec(this.shimmerPeriod.getValue());
      }
   }

   private static void drawBox(VertexConsumer var0, Matrix4f var1, double var2, double var4, double var6, double var8, double var10, double var12, int var14) {
      float var15 = (float)var2;
      float var16 = (float)var8;
      float var17 = (float)var4;
      float var18 = (float)var10;
      float var19 = (float)var6;
      float var20 = (float)var12;
      var0.vertex(var1, var15, var17, var19).color(var14);
      var0.vertex(var1, var16, var17, var19).color(var14);
      var0.vertex(var1, var16, var17, var20).color(var14);
      var0.vertex(var1, var15, var17, var20).color(var14);
      var0.vertex(var1, var15, var18, var19).color(var14);
      var0.vertex(var1, var15, var18, var20).color(var14);
      var0.vertex(var1, var16, var18, var20).color(var14);
      var0.vertex(var1, var16, var18, var19).color(var14);
      var0.vertex(var1, var15, var17, var20).color(var14);
      var0.vertex(var1, var16, var17, var20).color(var14);
      var0.vertex(var1, var16, var18, var20).color(var14);
      var0.vertex(var1, var15, var18, var20).color(var14);
      var0.vertex(var1, var16, var17, var19).color(var14);
      var0.vertex(var1, var15, var17, var19).color(var14);
      var0.vertex(var1, var15, var18, var19).color(var14);
      var0.vertex(var1, var16, var18, var19).color(var14);
      var0.vertex(var1, var15, var17, var19).color(var14);
      var0.vertex(var1, var15, var17, var20).color(var14);
      var0.vertex(var1, var15, var18, var20).color(var14);
      var0.vertex(var1, var15, var18, var19).color(var14);
      var0.vertex(var1, var16, var17, var20).color(var14);
      var0.vertex(var1, var16, var17, var19).color(var14);
      var0.vertex(var1, var16, var18, var19).color(var14);
      var0.vertex(var1, var16, var18, var20).color(var14);
   }

      public BoolSetting getEnableBlur() {
      return this.enableBlur;
   }

      public FloatSetting getBlurRadius() {
      return this.blurRadius;
   }

      public FloatSetting getBlurIterations() {
      return this.blurIterations;
   }

      public FloatSetting getSaturation() {
      return this.saturation;
   }

      public BoolSetting getEnableTint() {
      return this.enableTint;
   }

      public FloatSetting getTintIntensity() {
      return this.tintIntensity;
   }

      public ColorSetting getTintColor() {
      return this.tintColor;
   }

      public BoolSetting getEnableEdgeGlow() {
      return this.enableEdgeGlow;
   }

      public FloatSetting getEdgeGlowIntensity() {
      return this.edgeGlowIntensity;
   }

      public BoolSetting getShimmer() {
      return this.shimmer;
   }

      public FloatSetting getShimmerWidth() {
      return this.shimmerWidth;
   }

      public FloatSetting getShimmerPeriod() {
      return this.shimmerPeriod;
   }

      public FloatSetting getMoveSpeed() {
      return this.moveSpeed;
   }

      public BufferAllocator getAllocator() {
      return this.allocator;
   }

      public Animator getMoveAnimation() {
      return this.moveAnimation;
   }

      public Animator getAlphaAnimation() {
      return this.alphaAnimation;
   }

      public BlockPos getTargetPos() {
      return this.targetPos;
   }

      public BlockPos getLastTargetPos() {
      return this.lastTargetPos;
   }

      public Vec3d getFromOrigin() {
      return this.fromOrigin;
   }

      public Vec3d getToOrigin() {
      return this.toOrigin;
   }

      public List<Box> getTargetBoxes() {
      return this.targetBoxes;
   }
}
