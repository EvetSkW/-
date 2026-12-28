package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.alt.AltManager;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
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
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.math.ColorUtils;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Function;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@ModuleInfoAnnotation(
   name = "Trails",
   desc = "Красивый эффект заде игрока при движении",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class TrailsModule extends Module implements ModulePreview {
   public ButtonSetting previewButton = PreviewSettings.button(this);
   public final ModeSetting colorMode = new ModeSetting(this, "Цвет", "Клиент", "Случайный");
   public final ModeSetting rotateMode = new ModeSetting(this, "Вращение", "Движение", "Камера");
   public final FloatSetting dashLength = new FloatSetting(
      this, "Длина шлейфа", 0.75F, 0.5F, 1.5F, 0.01F
   );
   public final FloatSetting moveLerp = new FloatSetting(this, "Move Lerp", 0.2F, 0.1F, 0.5F, 0.01F);
   public final BoolSetting motionSmooth = new BoolSetting(this, "Сглаживание", false);
   public final BoolSetting dashSegs = new BoolSetting(this, "Сегменты", false);
   public final BoolSetting dashDots = new BoolSetting(this, "Точки", true);
   public final BoolSetting lighting = new BoolSetting(this, "Свечение", true);
   private final PreviewSettings previewSettings = PreviewSettings.withoutInterval(this, 4.0F, 0.0F);
   private static final double PREVIEW_ORBIT_MS = 4000.0;
   private static final int DASH_TEX_COUNT = 21;
   private static final long DASH_FRAME_TIME_MS = 80L;
   private static final int[] GROUP_SIZES = new int[]{11, 23, 32, 16, 32};
   static final List<Identifier> DASH_TEXTURES = new ArrayList<>();
   static final List<List<Identifier>> DASH_ANIM_GROUPS = new ArrayList<>();
   private static final Identifier BLOOM_TEX = Identifier.of("client", "textures/particles/glow.png");
   private static final RenderPipeline SPARK_PIPELINE;
   private static final RenderLayer SPARK_LAYER;
   private static final RenderPipeline CUBIC_PIPELINE;
   private static final Function<Identifier, RenderLayer> CUBIC_LAYER;
   private final List<TrailsModule.iiliilliliilliliilliliillilliililliililiililli> cubics = new ArrayList<>();
   private final List<TrailsModule.iiliilliliilliliilliliillilliililliililiililli> filteredCache = new ArrayList<>();
   final Random rng = new Random(1234567891L);
   private final BufferAllocator allocator = new BufferAllocator(262144);
   private final Vector3f renderRight = new Vector3f();
   private final Vector3f renderUp = new Vector3f();
   private final Quaternionf bloomRotCache = new Quaternionf();
   private float stateAnim = 0.0F;
   private float lightAnim = 0.0F;
   private double prevX;
   private double prevY;
   private double prevZ;
   private boolean prevInit = false;
   private LivingEntity previewEntity;
   private double previewPrevX;
   private double previewPrevY;
   private double previewPrevZ;
   private boolean previewPrevInit = false;

   @Override
   protected void onEnable() {
      this.cubics.clear();
      this.filteredCache.clear();
      this.stateAnim = 0.0F;
      this.prevInit = false;
   }

   @Override
   protected void onDisable() {
      this.cubics.clear();
      this.filteredCache.clear();
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      this.cubics.clear();
      this.filteredCache.clear();
      this.prevInit = false;
      this.previewPrevInit = false;
   }

   @Override
   public PreviewSettings previewSettings() {
      return this.previewSettings;
   }

   @Override
   public boolean previewNeedsDummy() {
      return true;
   }

   @Override
   public boolean previewControlsDummy() {
      return true;
   }

   @Override
   public void previewStart(PreviewContext var1) {
      this.previewEntity = var1.dummy();
      this.previewPrevInit = false;
   }

   @Override
   public void previewTick(PreviewContext var1) {
      this.previewEntity = var1.dummy();
      if (this.previewEntity != null) {
         double var2 = (double)var1.elapsedMs() / 4000.0 * Math.PI * 2.0;
         double var4 = 1.6;
         Vec3d var6 = var1.anchor();
         this.previewEntity.setPosition(var6.x + Math.cos(var2) * var4, var6.y, var6.z + Math.sin(var2) * var4);
         float var7 = (float)Math.toDegrees(var2);
         this.previewEntity.setYaw(var7);
         this.previewEntity.setBodyYaw(var7);
         this.previewEntity.setHeadYaw(var7);
      }
   }

   @Override
   public void previewSpawn(PreviewContext var1) {
   }

   @Override
   public void previewStop() {
      this.previewEntity = null;
      this.previewPrevInit = false;
      this.cubics.clear();
      this.filteredCache.clear();
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (mc.player != null) {
         this.stateAnim = this.stateAnim + (1.0F - this.stateAnim) * 0.08F;
         this.lightAnim = this.lightAnim + ((this.lighting.getValue() ? 1.0F : 0.0F) - this.lightAnim) * 0.08F;
         if (!this.prevInit) {
            this.prevX = mc.player.getX();
            this.prevY = mc.player.getY();
            this.prevZ = mc.player.getZ();
            this.prevInit = true;
         } else {
            long var2 = System.currentTimeMillis();
            int var4 = this.cubics.size();

            for (int var5 = 0; var5 < var4; var5++) {
               TrailsModule.iiliilliliilliliilliliillilliililliililiililli var6 = this.cubics.get(var5);
               var6.cachedTimePC = Math.min(1.0F, (float)(var2 - var6.startTime) / (float)var6.base.rMTime);
               if (var6.cachedTimePC >= 1.0F && var6.alphaTarget != 0.0F) {
                  var6.alphaTarget = 0.0F;
               }

               var6.alphaAnim = var6.alphaAnim + (var6.alphaTarget - var6.alphaAnim) * 0.08F;
            }

            for (int var16 = this.cubics.size() - 1; var16 >= 0; var16--) {
               TrailsModule.iiliilliliilliliilliliillilliililliililiililli var19 = this.cubics.get(var16);
               if (var19.cachedTimePC >= 1.0F && var19.alphaTarget == 0.0F && var19.alphaAnim < 0.02F) {
                  this.cubics.remove(var16);
               }
            }

            this.filteredCache.clear();
            int var17 = 0;

            for (int var20 = this.cubics.size(); var17 < var20; var17++) {
               TrailsModule.iiliilliliilliliilliliillilliililliililiililli var7 = this.cubics.get(var17);
               if (var7.alphaAnim > 0.05F) {
                  this.filteredCache.add(var7);
               }
            }

            float var18 = mc.gameRenderer.getCamera().getPitch();
            boolean var21 = this.motionSmooth.getValue();
            int var22 = this.filteredCache.size();

            for (int var8 = 0; var8 < var22; var8++) {
               TrailsModule.iiliilliliilliliilliliillilliililliililiililli var9 = this.filteredCache.get(var8);
               TrailsModule.iiliilliliilliliilliliillilliililliililiililli var10 = var21 && var8 + 1 < var22
                  ? this.filteredCache.get(var8 + 1)
                  : null;
               if (var10 != null && var10.base.entityId != var9.base.entityId) {
                  var10 = null;
               }

               var9.motionProcess(var10, var2, var18);
            }

            double var23 = this.prevX;
            double var24 = this.prevY;
            double var12 = this.prevZ;
            double var14 = this.moveLerp.getValue().doubleValue();
            this.prevX = MathHelper.lerp(var14, this.prevX, mc.player.getX());
            this.prevY = MathHelper.lerp(var14, this.prevY, mc.player.getY());
            this.prevZ = MathHelper.lerp(var14, this.prevZ, mc.player.getZ());
            this.spawnFor(mc.player, var23, var24, var12);
            this.tickPreviewTrail(var14);
         }
      }
   }

   private void tickPreviewTrail(double var1) {
      if (this.previewEntity == null || this.previewEntity.isRemoved()) {
         this.previewPrevInit = false;
      } else if (!this.previewPrevInit) {
         this.previewPrevX = this.previewEntity.getX();
         this.previewPrevY = this.previewEntity.getY();
         this.previewPrevZ = this.previewEntity.getZ();
         this.previewPrevInit = true;
      } else {
         double var3 = this.previewPrevX;
         double var5 = this.previewPrevY;
         double var7 = this.previewPrevZ;
         this.previewPrevX = MathHelper.lerp(var1, this.previewPrevX, this.previewEntity.getX());
         this.previewPrevY = MathHelper.lerp(var1, this.previewPrevY, this.previewEntity.getY());
         this.previewPrevZ = MathHelper.lerp(var1, this.previewPrevZ, this.previewEntity.getZ());
         this.spawnFor(this.previewEntity, var3, var5, var7);
      }
   }

   private void spawnFor(LivingEntity var1, double var2, double var4, double var6) {
      if (var1 != null) {
         double var8 = var1.getX() - var2;
         double var10 = var1.getY() - var4;
         double var12 = var1.getZ() - var6;
         if (!(var8 * var8 + var12 * var12 < 0.0064)) {
            double var14 = Math.sqrt(var8 * var8 + var10 * var10 + var12 * var12);
            int var16 = (int)MathHelper.clamp((float)(var14 / 0.4F), 1.0F, 16.0F);

            for (int var17 = 0; var17 < var16; var17++) {
               int var18 = (int)((float)(550 + this.rng.nextInt(300)) * this.dashLength.getValue());
               this.cubics
                  .add(
                     new TrailsModule.iiliilliliilliliilliliillilliililliililiililli(
                        new TrailsModule.MoluchClient(var1, 0.04F, (float)var17 / (float)var16, var18)
                     )
                  );
            }
         }
      }
   }

   @PriorityAnnotation
   public void onRender3D(WorldRenderEvent var1) {
      if (mc.player != null && !(this.stateAnim < 0.05F) && !this.filteredCache.isEmpty()) {
         float var2 = var1.getTickDelta();
         float var3 = this.stateAnim;
         float var4 = this.lightAnim;
         int var5 = this.filteredCache.size();
         long var6 = System.currentTimeMillis();
         MatrixStack var8 = var1.getMatrixStack();
         Vec3d var9 = mc.getEntityRenderDispatcher().camera.getCameraPos();
         double var10 = var9.x;
         double var12 = var9.y;
         double var14 = var9.z;
         Immediate var16 = VertexConsumerProvider.immediate(this.allocator);
         float var17 = mc.gameRenderer.getCamera().getYaw();
         float var18 = mc.gameRenderer.getCamera().getPitch();
         Quaternionf var19 = mc.gameRenderer.getCamera().getRotation();
         var19.transform(this.renderRight.set(1.0F, 0.0F, 0.0F));
         var19.transform(this.renderUp.set(0.0F, 1.0F, 0.0F));
         this.bloomRotCache.identity().rotateY((float)Math.toRadians((double)(-var17))).rotateX((float)Math.toRadians((double)var18));

         for (int var20 = 0; var20 < var5; var20++) {
            TrailsModule.iiliilliliilliliilliliillilliililliililiililli var21 = this.filteredCache.get(var20);
            Identifier var22 = var21.dashTexture.getCurrent(var6);
            if (var22 != null) {
               float var23 = var21.alphaAnim * var3;
               float var24 = 4.224F * var23 * 0.3F;
               int var25 = var21.color;
               var8.push();
               var8.translate(var21.getRenderX(var2) - var10, var21.getRenderY(var2) - var12, var21.getRenderZ(var2) - var14);
               this.applyBodyRotation(var8, var21.rotate, var17, var18);
               var8.scale(-0.1F, -0.1F, 0.1F);
               drawTexQuad(
                  var16.getBuffer(CUBIC_LAYER.apply(var22)),
                  var8.peek().getPositionMatrix(),
                  -var24,
                  -var24,
                  var24,
                  var24,
                  ColorUtils.multDark(ColorUtils.overCol(var25, -1, 0.4F), var23)
               );
               var8.pop();
            }
         }

         VertexConsumer var31 = var16.getBuffer(CUBIC_LAYER.apply(BLOOM_TEX));

         for (int var32 = 0; var32 < var5; var32++) {
            TrailsModule.iiliilliliilliliilliliillilliililliililiililli var33 = this.filteredCache.get(var32);
            float var34 = var33.alphaAnim * var3;
            float var35 = 4.224F * var34 * 0.3F;
            float var36 = 1.0F - var33.cachedTimePC;
            int var26 = var33.color;
            int var27 = ColorUtils.overCol(var26, -1, 0.18F);
            var8.push();
            var8.translate(var33.getRenderX(var2) - var10, var33.getRenderY(var2) - var12, var33.getRenderZ(var2) - var14);
            var8.multiply(this.bloomRotCache);
            var8.scale(-0.1F, -0.1F, 0.1F);
            Matrix4f var28 = var8.peek().getPositionMatrix();
            drawTexQuad(var31, var28, -var35 * 6.0F, -var35 * 6.0F, var35 * 6.0F, var35 * 6.0F, ColorUtils.swapAlpha(var27, 15.0F * var34));
            drawTexQuad(var31, var28, -var35 * 2.2F, -var35 * 2.2F, var35 * 2.2F, var35 * 2.2F, ColorUtils.swapAlpha(var27, 70.0F * var34));
            drawTexQuad(var31, var28, -var35 * 1.1F, -var35 * 1.1F, var35 * 1.1F, var35 * 1.1F, ColorUtils.swapAlpha(var27, 140.0F * var34));
            if (var4 > 0.0F) {
               float var29 = var34 * var4;
               float var30 = var35 * (1.0F + 8.0F * var36 * var29);
               drawTexQuad(
                  var31, var28, -var30, -var30, var30, var30, ColorUtils.swapAlpha(ColorUtils.multDark(var27, var29 / 4.0F), 95.0F * var29)
               );
            }

            var8.pop();
         }

         var16.draw();
      }
   }

   private void applyBodyRotation(MatrixStack var1, float[] var2, float var3, float var4) {
      if (this.rotateMode.is("Движение")) {
         var1.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-var2[0]));
         var1.multiply(RotationAxis.POSITIVE_X.rotationDegrees(var2[1]));
      } else {
         var1.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-var3));
         var1.multiply(RotationAxis.POSITIVE_X.rotationDegrees(var4));
      }
   }

   private static void drawSparkQuad(VertexConsumer var0, Matrix4f var1, Vector3f var2, Vector3f var3, float var4, float var5, float var6, float var7, int var8) {
      int var9 = var8 >> 16 & 0xFF;
      int var10 = var8 >> 8 & 0xFF;
      int var11 = var8 & 0xFF;
      int var12 = var8 >> 24 & 0xFF;
      float var13 = var2.x * var4;
      float var14 = var2.y * var4;
      float var15 = var2.z * var4;
      float var16 = var3.x * var4;
      float var17 = var3.y * var4;
      float var18 = var3.z * var4;
      var0.vertex(var1, var5 - var13 + var16, var6 - var14 + var17, var7 - var15 + var18).color(var9, var10, var11, var12);
      var0.vertex(var1, var5 + var13 + var16, var6 + var14 + var17, var7 + var15 + var18).color(var9, var10, var11, var12);
      var0.vertex(var1, var5 + var13 - var16, var6 + var14 - var17, var7 + var15 - var18).color(var9, var10, var11, var12);
      var0.vertex(var1, var5 - var13 - var16, var6 - var14 - var17, var7 - var15 - var18).color(var9, var10, var11, var12);
   }

   private static void drawTexQuad(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, int var6) {
      int var7 = var6 >> 16 & 0xFF;
      int var8 = var6 >> 8 & 0xFF;
      int var9 = var6 & 0xFF;
      int var10 = var6 >> 24 & 0xFF;
      var0.vertex(var1, var2, var3, 0.0F).color(var7, var8, var9, var10).texture(0.0F, 1.0F);
      var0.vertex(var1, var4, var3, 0.0F).color(var7, var8, var9, var10).texture(1.0F, 1.0F);
      var0.vertex(var1, var4, var5, 0.0F).color(var7, var8, var9, var10).texture(1.0F, 0.0F);
      var0.vertex(var1, var2, var5, 0.0F).color(var7, var8, var9, var10).texture(0.0F, 0.0F);
   }

   int getDashColor() {
      return this.colorMode.is("Случайный")
         ? Color.getHSBColor((float)this.rng.nextInt(255) / 255.0F, 1.0F, 1.0F).getRGB() | 0xFF000000
         : ColorUtils.fade(0);
   }

   static float computeMotionYaw(double var0, double var2) {
      int var4 = (int)(Math.toDegrees(Math.atan2(var2, var0)) - 90.0);
      return var4 < 0 ? (float)(var4 + 360) : (float)var4;
   }

   static {
      for (int var0 = 1; var0 <= 21; var0++) {
         DASH_TEXTURES.add(Identifier.of("client", "textures/dash_cubes/dashcubic" + var0 + ".png"));
      }

      for (int var3 = 1; var3 <= GROUP_SIZES.length; var3++) {
         ArrayList var1 = new ArrayList();

         for (int var2 = 1; var2 <= GROUP_SIZES[var3 - 1]; var2++) {
            var1.add(Identifier.of("client", "textures/dash_cubes/group_dashs/group" + var3 + "/dashcubic" + var2 + ".png"));
         }

         DASH_ANIM_GROUPS.add(var1);
      }

      SPARK_PIPELINE = RenderPipelines.register(
         RenderPipeline.builder(new Snippet[]{RenderPipelines.POSITION_COLOR_SNIPPET})
            .withLocation(Identifier.of("client", "pipeline/trails/spark"))
            .withVertexFormat(VertexFormats.POSITION_COLOR, DrawMode.QUADS)
            .withCull(false)
            .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
            .withDepthWrite(false)
            .withBlend(BlendFunction.LIGHTNING)
            .build()
      );
      SPARK_LAYER = RenderLayer.of("trails_spark", RenderSetup.builder(SPARK_PIPELINE).expectedBufferSize(16384).build());
      CUBIC_PIPELINE = RenderPipelines.register(
         RenderPipeline.builder(new Snippet[]{RenderPipelines.POSITION_TEX_COLOR_SNIPPET})
            .withLocation(Identifier.of("client", "pipeline/trails/cubic"))
            .withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, DrawMode.QUADS)
            .withCull(false)
            .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
            .withDepthWrite(false)
            .withBlend(BlendFunction.LIGHTNING)
            .build()
      );
      CUBIC_LAYER = Util.memoize(
         var0x -> RenderLayer.of(
               "trails_cubic", RenderSetup.builder(CUBIC_PIPELINE).texture("Sampler0", var0x).translucent().expectedBufferSize(1536).build()
            )
      );
   }

   @Environment(EnvType.CLIENT)
   class iiliilliliilliliilliliillilliililliililiililli {
      float alphaAnim = 0.0F;
      float alphaTarget = 1.0F;
      float cachedTimePC = 0.0F;
      final long startTime = System.currentTimeMillis();
      final TrailsModule.MoluchClient base;
      final int color;
      final float[] rotate = new float[2];
      final List<TrailsModule.AccountData> sparks = new ArrayList<>(4);
      final TrailsModule.AltManager dashTexture;

      iiliilliliilliliilliliillilliililliililiililli(TrailsModule.MoluchClient var2) {
         this.base = var2;
         this.color = TrailsModule.this.getDashColor();
         this.dashTexture = TrailsModule.this.new AltManager();
         this.recomputeRotate(MinecraftAccessor.mc.gameRenderer.getCamera().getPitch());
      }

      void recomputeRotate(float var1) {
         double var2 = Math.sqrt(this.base.motionX * this.base.motionX + this.base.motionZ * this.base.motionZ);
         if (var2 < 5.0E-4) {
            this.rotate[0] = (float)(360.0 * Math.random());
            this.rotate[1] = var1;
         } else {
            float var4 = TrailsModule.computeMotionYaw(this.base.motionX, this.base.motionZ);
            this.rotate[0] = var4 - 60.0F - (this.base.prevYaw - this.base.yaw) * 3.0F;
            float var5 = Math.abs(var4 + 26.3F - this.base.yaw) % 360.0F;
            if (var5 > 180.0F) {
               var5 = 360.0F - var5;
            }

            this.rotate[1] = !(var5 < 10.0F) && !(var5 > 160.0F) ? var1 : -90.0F;
         }
      }

      double getRenderX(float var1) {
         return this.base.prevPosX + (this.base.posX - this.base.prevPosX) * (double)var1;
      }

      double getRenderY(float var1) {
         return this.base.prevPosY + (this.base.posY - this.base.prevPosY) * (double)var1;
      }

      double getRenderZ(float var1) {
         return this.base.prevPosZ + (this.base.posZ - this.base.prevPosZ) * (double)var1;
      }

      void motionProcess(TrailsModule.iiliilliliilliliilliliillilliililliililiililli var1, long var2, float var4) {
         this.base.prevPosX = this.base.posX;
         this.base.prevPosY = this.base.posY;
         this.base.prevPosZ = this.base.posZ;
         this.base.motionX = (var1 != null ? var1.base.motionX : this.base.motionX) / 1.05;
         this.base.posX = this.base.posX + 5.0 * this.base.motionX;
         this.base.motionY = (var1 != null ? var1.base.motionY : this.base.motionY) / 1.05;
         this.base.posY = this.base.posY + 5.0 * this.base.motionY / (this.base.motionY < 0.0 ? 1.0 : 3.5);
         this.base.motionZ = (var1 != null ? var1.base.motionZ : this.base.motionZ) / 1.05;
         this.base.posZ = this.base.posZ + 5.0 * this.base.motionZ;
         this.recomputeRotate(var4);
         int var5 = this.sparks.size();

         for (int var6 = 0; var6 < var5; var6++) {
            this.sparks.get(var6).update(var2);
         }

         for (int var7 = this.sparks.size() - 1; var7 >= 0; var7--) {
            if (this.sparks.get(var7).dead) {
               this.sparks.remove(var7);
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static class AccountData {
      double posX;
      double posY;
      double posZ;
      double prevX;
      double prevY;
      double prevZ;
      boolean dead = false;
      float cachedAlphaPC = 1.0F;
      final double sinYaw;
      final double cosYaw;
      final double cosPitchOffset;
      final double speed = Math.random() / 50.0;
      final long startTime = System.currentTimeMillis();

      AccountData() {
         double var1 = Math.random() * Math.PI * 2.0;
         double var3 = Math.toRadians(-90.0 + Math.random() * 180.0 - 90.0);
         this.sinYaw = Math.sin(var1);
         this.cosYaw = Math.cos(var1);
         this.cosPitchOffset = Math.cos(var3);
      }

      void update(long var1) {
         float var3 = MathHelper.clamp((float)(var1 - this.startTime) / 1000.0F, 0.0F, 1.0F);
         this.dead = var3 >= 1.0F;
         this.cachedAlphaPC = 1.0F - var3;
         this.prevX = this.posX;
         this.prevY = this.posY;
         this.prevZ = this.posZ;
         this.posX = this.posX + this.sinYaw * this.speed;
         this.posY = this.posY + this.cosPitchOffset * this.speed;
         this.posZ = this.posZ + this.cosYaw * this.speed;
      }

      double getRenderX(float var1) {
         return this.prevX + (this.posX - this.prevX) * (double)var1;
      }

      double getRenderY(float var1) {
         return this.prevY + (this.posY - this.prevY) * (double)var1;
      }

      double getRenderZ(float var1) {
         return this.prevZ + (this.posZ - this.prevZ) * (double)var1;
      }
   }

   @Environment(EnvType.CLIENT)
   class AltManager {
      private final List<Identifier> textures;
      private final boolean animated;
      private final long spawnTime = System.currentTimeMillis();
      private final long animDur;

      AltManager() {
         boolean var2 = TrailsModule.this.rng.nextInt(100) > 40 && !TrailsModule.DASH_ANIM_GROUPS.isEmpty();
         this.animated = var2;
         if (var2) {
            this.textures = TrailsModule.DASH_ANIM_GROUPS
               .get(TrailsModule.this.rng.nextInt(TrailsModule.DASH_ANIM_GROUPS.size()));
            this.animDur = (long)(
               (float)(550 + TrailsModule.this.rng.nextInt(300)) * TrailsModule.this.dashLength.getValue()
            );
         } else {
            this.textures = TrailsModule.DASH_TEXTURES.isEmpty()
               ? List.of()
               : List.of(
                  TrailsModule.DASH_TEXTURES
                     .get(TrailsModule.this.rng.nextInt(TrailsModule.DASH_TEXTURES.size()))
               );
            this.animDur = 0L;
         }
      }

      Identifier getCurrent(long var1) {
         if (this.textures.isEmpty()) {
            return null;
         } else if (this.animated && this.textures.size() > 1 && this.animDur > 0L) {
            int var3 = (int)((var1 - this.spawnTime) / 80L % (long)this.textures.size());
            return this.textures.get(var3);
         } else {
            return this.textures.get(0);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static class MoluchClient {
      final int entityId;
      double motionX;
      double motionY;
      double motionZ;
      double posX;
      double posY;
      double posZ;
      double prevPosX;
      double prevPosY;
      double prevPosZ;
      final int rMTime;
      final float yaw;
      final float prevYaw;

      MoluchClient(LivingEntity var1, float var2, float var3, int var4) {
         this.entityId = var1.getId();
         this.rMTime = var4;
         this.yaw = var1.getYaw();
         this.prevYaw = var1.lastYaw;
         double var5 = -(var1.lastRenderX - var1.getX());
         double var7 = -(var1.lastRenderY - var1.getY());
         double var9 = -(var1.lastRenderZ - var1.getZ());
         this.motionX = var5;
         this.motionY = var7;
         this.motionZ = var9;
         float var11 = var1.getHeight();
         float var12 = var1.isSubmergedInWater() ? 2.4F : 1.0F;
         this.posX = var1.lastRenderX - var5 * (double)var3 + -0.0875 + 0.175 * Math.random();
         this.posY = var1.lastRenderY - var7 * (double)var3 + (double)(var11 / var12) / 3.0 + (double)(var11 / var12) / 4.0 * Math.random() * 2.7;
         this.posZ = var1.lastRenderZ - var9 * (double)var3 + -0.0875 + 0.175 * Math.random();
         this.prevPosX = this.posX;
         this.prevPosY = this.posY;
         this.prevPosZ = this.posZ;
         this.motionX *= (double)var2;
         this.motionY *= (double)var2;
         this.motionZ *= (double)var2;
      }
   }
}

