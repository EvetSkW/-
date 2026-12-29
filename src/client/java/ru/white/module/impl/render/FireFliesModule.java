package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ColorSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.math.ColorUtils;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import ru.white.utils.render.StagedImmediateRenderer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@ModuleInfoAnnotation(
   name = "Fire Flies",
   desc = "Светлячки вокруг игрока",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class FireFliesModule extends Module {
   private final StagedImmediateRenderer buffer = new StagedImmediateRenderer(262144);
   private static final long MAX_PART_ALIVE_TIME = 5500L;
   private static final RenderPipeline FLY_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("mytheria", "pipeline/fireflies"))
         .withVertexShader("core/position_tex_color")
         .withFragmentShader("core/position_tex_color")
         .withSampler("Sampler0")
         .withBlend(BlendFunction.LIGHTNING)
         .withDepthTestFunction(CompareOp.GREATER_THAN_OR_EQUAL)
         .withDepthWrite(false)
         .withCull(false)
         .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, PrimitiveTopology.QUADS)
         .build()
   );
   private static final RenderPipeline TRAIL_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("mytheria", "pipeline/fireflies_trail"))
         .withVertexShader("core/position_color")
         .withFragmentShader("core/position_color")
         .withBlend(BlendFunction.LIGHTNING)
         .withDepthTestFunction(CompareOp.GREATER_THAN_OR_EQUAL)
         .withDepthWrite(false)
         .withCull(false)
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.QUADS)
         .build()
   );
   private static final RenderPipeline SPARK_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("mytheria", "pipeline/fireflies_spark"))
         .withVertexShader("core/position_color")
         .withFragmentShader("core/position_color")
         .withBlend(BlendFunction.LIGHTNING)
         .withDepthTestFunction(CompareOp.GREATER_THAN_OR_EQUAL)
         .withDepthWrite(false)
         .withCull(false)
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.QUADS)
         .build()
   );
   private static final Identifier FIRE_PART_TEX = Identifier.fromNamespaceAndPath("client", "textures/particles/circle.png");
   private static final Identifier BLOOM_TEX = Identifier.fromNamespaceAndPath("client", "textures/particles/glow.png");
   private static final RenderType FLY_LAYER = RenderType.create(
      "mytheria_fireflies", RenderSetup.builder(FLY_PIPELINE).withTexture("Sampler0", FIRE_PART_TEX).sortOnUpload().createRenderSetup()
   );
   private static final RenderType BLOOM_LAYER = RenderType.create(
      "mytheria_fireflies_bloom", RenderSetup.builder(FLY_PIPELINE).withTexture("Sampler0", BLOOM_TEX).sortOnUpload().createRenderSetup()
   );
   private static final RenderType TRAIL_LAYER = RenderType.create(
      "mytheria_fireflies_trail", RenderSetup.builder(TRAIL_PIPELINE).sortOnUpload().createRenderSetup()
   );
   private static final RenderType SPARK_LAYER = RenderType.create(
      "mytheria_fireflies_spark", RenderSetup.builder(SPARK_PIPELINE).sortOnUpload().createRenderSetup()
   );
   public ModeSetting colorMode = new ModeSetting(this, "Цвет", "Европа", "Свой", "Тема");
   public ColorSetting pickColor = new ColorSetting(this, "Свой цвет", ColorUtils.getColor(255, 70, 0, 255))
      .setVisible(() -> this.colorMode.is("Свой"));
   public BoolSetting darkImprint = new BoolSetting(this, "Тёмный след", false);
   public BoolSetting lighting = new BoolSetting(this, "Свечение", false);
   public FloatSetting spawnDelay = new FloatSetting(this, "Задержка спавна", 3.0F, 1.0F, 10.0F, 1.0F);
   private final List<FireFliesModule.MoluchClient> fireParts = new ArrayList<>();
   private static final Identifier SPARK_GLOW_TEX = Identifier.fromNamespaceAndPath("client", "textures/particles/glow.png");
   private static final RenderType SPARK_GLOW_LAYER = RenderType.create(
      "mytheria_fireflies_spark_glow",
      RenderSetup.builder(FLY_PIPELINE).withTexture("Sampler0", SPARK_GLOW_TEX).sortOnUpload().createRenderSetup()
   );

   @Override
   protected void onDisable() {
      super.onDisable();
      this.fireParts.clear();
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      this.fireParts.clear();
   }

   private int getPartColor() {
      if (this.colorMode.is("Европа")) {
         return Color.getHSBColor((float)Math.random(), 1.0F, 1.0F).getRGB();
      } else {
         return this.colorMode.is("Тема") ? ColorUtils.client() : this.pickColor.getValue();
      }
   }

   static float getRandom(double var0, double var2) {
      return (float)ThreadLocalRandom.current().nextDouble(var0, Math.max(var2, var0 + 1.0E-6));
   }

   private Vec3 generateVecForPart(double var1, double var3) {
      Vec3 var5 = this.randomAround(var1, var3);

      for (int var6 = 0; var6 < 30; var6++) {
         double var7 = var5.x - mc.player.getX();
         double var9 = var5.z - mc.player.getZ();
         if (this.posBlock(var5.x, var5.y, var5.z) || Math.sqrt(var7 * var7 + var9 * var9) < var1 / 3.0) {
            var5 = this.randomAround(var1, var3);
         }
      }

      return var5;
   }

   private Vec3 randomAround(double var1, double var3) {
      return mc.player.position().add((double)getRandom(-var1, var1), (double)getRandom(-var3 / 3.0, var3), (double)getRandom(-var1, var1));
   }

   private boolean posBlock(double var1, double var3, double var5) {
      BlockState var7 = mc.level.getBlockState(BlockPos.containing(var1, var3, var5));
      return !var7.isAir() && var7.getFluidState().isEmpty() && !var7.canBeReplaced();
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (mc.player != null && mc.level != null) {
         if (mc.player.tickCount == 1) {
            this.fireParts.forEach(FireFliesModule.MoluchClient::setToRemove);
         }

         this.fireParts.forEach(FireFliesModule.MoluchClient::updatePart);
         this.fireParts.removeIf(FireFliesModule.MoluchClient::isToRemove);
         if (mc.player.tickCount % (this.spawnDelay.getValue().intValue() + 1) == 0) {
            int var2 = this.getPartColor();
            this.fireParts
               .add(new FireFliesModule.MoluchClient(this.generateVecForPart(10.0, 4.0), 5500.0F, var2));
            this.fireParts
               .add(new FireFliesModule.MoluchClient(this.generateVecForPart(6.0, 5.0), 5500.0F, var2));
         }
      }
   }

   @PriorityAnnotation
   public void onRender(WorldRenderEvent var1) {
      if (mc.player != null && mc.level != null && !this.fireParts.isEmpty()) {
         float var2 = var1.getTickDelta();
         Vec3 var3 = mc.gameRenderer.mainCamera().position();
         Quaternionf var4 = mc.gameRenderer.mainCamera().rotation();
         Vector3f var5 = var4.transform(new Vector3f(1.0F, 0.0F, 0.0F));
         Vector3f var6 = var4.transform(new Vector3f(0.0F, 1.0F, 0.0F));
         Vector3f var7 = var4.transform(new Vector3f(0.0F, 0.0F, -1.0F));
         PoseStack var8 = var1.getMatrixStack();
         Matrix4f var9 = var8.last().pose();
         StagedImmediateRenderer var10 = this.buffer;
         VertexConsumer var11 = var10.getBuffer(TRAIL_LAYER);

         for (FireFliesModule.MoluchClient var13 : this.fireParts) {
            if (!this.isBehindCamera(var13, var3, var7)) {
               this.drawTrail(var11, var9, var13, var3);
            }
         }

         var10.endBatch(TRAIL_LAYER);
         if (this.lighting.getValue()) {
            VertexConsumer var17 = var10.getBuffer(SPARK_GLOW_LAYER);

            for (FireFliesModule.MoluchClient var14 : this.fireParts) {
               if (!this.isBehindCamera(var14, var3, var7)) {
                  this.drawSparkGlow(var17, var9, var14, var3, var5, var6, var2);
               }
            }

            var10.endBatch(SPARK_GLOW_LAYER);
         }

         VertexConsumer var18 = var10.getBuffer(SPARK_LAYER);

         for (FireFliesModule.MoluchClient var22 : this.fireParts) {
            if (!this.isBehindCamera(var22, var3, var7)) {
               this.drawSparks(var18, var9, var22, var3, var5, var6, var2);
            }
         }

         var10.endBatch(SPARK_LAYER);
         VertexConsumer var21 = var10.getBuffer(FLY_LAYER);

         for (FireFliesModule.MoluchClient var15 : this.fireParts) {
            if (!this.isBehindCamera(var15, var3, var7)) {
               this.drawBody(var21, var9, var15, var3, var5, var6, var2, false);
            }
         }

         var10.endBatch(FLY_LAYER);
         if (this.lighting.getValue()) {
            VertexConsumer var24 = var10.getBuffer(BLOOM_LAYER);

            for (FireFliesModule.MoluchClient var16 : this.fireParts) {
               if (!this.isBehindCamera(var16, var3, var7)) {
                  this.drawBody(var24, var9, var16, var3, var5, var6, var2, true);
               }
            }

            var10.endBatch(BLOOM_LAYER);
         }
      }
   }

   private boolean isBehindCamera(FireFliesModule.MoluchClient var1, Vec3 var2, Vector3f var3) {
      float var4 = (float)(var1.pos.x - var2.x);
      float var5 = (float)(var1.pos.y - var2.y);
      float var6 = (float)(var1.pos.z - var2.z);
      return var4 * var3.x + var5 * var3.y + var6 * var3.z < -2.0F;
   }

   private void drawSparkGlow(
      VertexConsumer var1,
      Matrix4f var2,
      FireFliesModule.MoluchClient var3,
      Vec3 var4,
      Vector3f var5,
      Vector3f var6,
      float var7
   ) {
      if (!var3.sparkParts.isEmpty()) {
         double var8 = mc.player.distanceToSqr(var3.pos.x, var3.pos.y + 1.6, var3.pos.z);
         float var10 = 0.035F + 0.02F * Mth.clamp(1.0F - ((float)Math.sqrt(var8) - 3.0F) / 10.0F, 0.0F, 1.0F);

         for (FireFliesModule.iiliilliliilliliilliliillilliililliililiililli var12 : var3.sparkParts) {
            float var13 = (float)var12.timePC();
            int var14 = setAlphaF(var3.color, alphaOf(var3.color) * (1.0F - var13) * 0.3F);
            Vec3 var15 = new Vec3(var12.getRenderPosX(var7), var12.getRenderPosY(var7), var12.getRenderPosZ(var7));
            this.quad(var1, var2, var15, var4, var5, var6, var10 * (1.4F - var13), var14);
         }
      }
   }

   private void drawBody(
      VertexConsumer var1,
      Matrix4f var2,
      FireFliesModule.MoluchClient var3,
      Vec3 var4,
      Vector3f var5,
      Vector3f var6,
      float var7,
      boolean var8
   ) {
      float var9 = var3.getAlphaPC();
      if (!(var9 <= 0.004F)) {
         int var10 = setAlphaF(var3.color, alphaOf(var3.color) * var9);
         float var11 = brightnessOf(var10);
         int var12 = lerpToWhiteKeepAlpha(var10, alphaOf(var10) / 255.0F * var11 * 0.3F);
         Vec3 var13 = var3.getRenderPosVec(var7);
         float var14 = 0.04F * var9;
         if (var8) {
            var12 = setAlphaF(var12, alphaOf(var12) * 0.3F);
            var14 *= 5.0F;
         }

         this.quad(var1, var2, var13, var4, var5, var6, var14, var12);
      }
   }

   private void drawTrail(VertexConsumer var1, Matrix4f var2, FireFliesModule.MoluchClient var3, Vec3 var4) {
      if (var3.trailParts.size() >= 2) {
         int var5 = setAlphaF(var3.color, alphaOf(var3.color) * var3.getAlphaPC());
         if (this.darkImprint.getValue()) {
            var5 = darken(var5, 0.3F);
         }

         double var6 = mc.player.distanceToSqr(var3.pos.x, var3.pos.y + 1.6, var3.pos.z);
         float var8 = Mth.clamp(1.0F - ((float)Math.sqrt(var6) - 3.0F) / 20.0F, 0.0F, 1.0F);
         float var9 = 0.012F * var8 + 1.0E-4F;
         int var10 = var3.trailParts.size();

         for (int var11 = 0; var11 < var10 - 1; var11++) {
            FireFliesModule.AccountData var12 = var3.trailParts.get(var11);
            FireFliesModule.AccountData var13 = var3.trailParts.get(var11 + 1);
            float var14 = (float)var11 / (float)var10;
            float var15 = (float)(var11 + 1) / (float)var10;
            int var16 = this.trailColor(var5, var3.getAlphaPC(), var14);
            int var17 = this.trailColor(var5, var3.getAlphaPC(), var15);
            this.emitRibbonSegment(var1, var2, var12, var13, var4, var9, var16, var17);
         }
      }
   }

   private int trailColor(int var1, float var2, float var3) {
      float var4 = easeInOutQuadWave(var3);
      int var5 = setAlphaF(var1, alphaOf(var1) * var2 * var4);
      return lerpToWhiteKeepAlpha(var5, alphaOf(var5) / 255.0F * brightnessOf(var5) * 0.25F * var3);
   }

   private void emitRibbonSegment(
      VertexConsumer var1,
      Matrix4f var2,
      FireFliesModule.AccountData var3,
      FireFliesModule.AccountData var4,
      Vec3 var5,
      float var6,
      int var7,
      int var8
   ) {
      float var9 = (float)(var3.x - var5.x);
      float var10 = (float)(var3.y - var5.y);
      float var11 = (float)(var3.z - var5.z);
      float var12 = (float)(var4.x - var5.x);
      float var13 = (float)(var4.y - var5.y);
      float var14 = (float)(var4.z - var5.z);
      float var15 = var12 - var9;
      float var16 = var13 - var10;
      float var17 = var14 - var11;
      float var18 = var10 * var17 - var11 * var16;
      float var19 = var11 * var15 - var9 * var17;
      float var20 = var9 * var16 - var10 * var15;
      float var21 = (float)Math.sqrt((double)(var18 * var18 + var19 * var19 + var20 * var20));
      if (!(var21 < 1.0E-6F)) {
         var18 = var18 / var21 * var6;
         var19 = var19 / var21 * var6;
         var20 = var20 / var21 * var6;
         this.vertex(var1, var2, var9 - var18, var10 - var19, var11 - var20, var7);
         this.vertex(var1, var2, var9 + var18, var10 + var19, var11 + var20, var7);
         this.vertex(var1, var2, var12 + var18, var13 + var19, var14 + var20, var8);
         this.vertex(var1, var2, var12 - var18, var13 - var19, var14 - var20, var8);
      }
   }

   private void drawSparks(
      VertexConsumer var1,
      Matrix4f var2,
      FireFliesModule.MoluchClient var3,
      Vec3 var4,
      Vector3f var5,
      Vector3f var6,
      float var7
   ) {
      if (var3.sparkParts.size() >= 2) {
         double var8 = mc.player.distanceToSqr(var3.pos.x, var3.pos.y + 1.6, var3.pos.z);
         float var10 = 0.25F + 5.0F * Mth.clamp(1.0F - ((float)Math.sqrt(var8) - 3.0F) / 10.0F, 0.0F, 1.0F);
         float var11 = var10 * 0.0012F;
         float var12 = var3.getAlphaPC();

         for (FireFliesModule.iiliilliliilliliilliliillilliililliililiililli var14 : var3.sparkParts) {
            float var15 = (float)var14.timePC();
            int var16 = lerpKeepNone(-1, var3.color, var15);
            var16 = setAlphaF(var16, alphaOf(var3.color) * var12 * (1.0F - var15 * var15 * var15));
            Vec3 var17 = new Vec3(var14.getRenderPosX(var7), var14.getRenderPosY(var7), var14.getRenderPosZ(var7));
            this.quadNoTex(var1, var2, var17, var4, var5, var6, var11, var16);
         }
      }
   }

   private void quadNoTex(VertexConsumer var1, Matrix4f var2, Vec3 var3, Vec3 var4, Vector3f var5, Vector3f var6, float var7, int var8) {
      float var9 = (float)(var3.x - var4.x);
      float var10 = (float)(var3.y - var4.y);
      float var11 = (float)(var3.z - var4.z);
      float var12 = var5.x * var7;
      float var13 = var5.y * var7;
      float var14 = var5.z * var7;
      float var15 = var6.x * var7;
      float var16 = var6.y * var7;
      float var17 = var6.z * var7;
      this.vertex(var1, var2, var9 - var12 - var15, var10 - var13 - var16, var11 - var14 - var17, var8);
      this.vertex(var1, var2, var9 - var12 + var15, var10 - var13 + var16, var11 - var14 + var17, var8);
      this.vertex(var1, var2, var9 + var12 + var15, var10 + var13 + var16, var11 + var14 + var17, var8);
      this.vertex(var1, var2, var9 + var12 - var15, var10 + var13 - var16, var11 + var14 - var17, var8);
   }

   private void quad(VertexConsumer var1, Matrix4f var2, Vec3 var3, Vec3 var4, Vector3f var5, Vector3f var6, float var7, int var8) {
      float var9 = (float)(var3.x - var4.x);
      float var10 = (float)(var3.y - var4.y);
      float var11 = (float)(var3.z - var4.z);
      float var12 = var5.x * var7;
      float var13 = var5.y * var7;
      float var14 = var5.z * var7;
      float var15 = var6.x * var7;
      float var16 = var6.y * var7;
      float var17 = var6.z * var7;
      float var18 = (float)(var8 >> 16 & 0xFF) / 255.0F;
      float var19 = (float)(var8 >> 8 & 0xFF) / 255.0F;
      float var20 = (float)(var8 & 0xFF) / 255.0F;
      float var21 = (float)(var8 >>> 24 & 0xFF) / 255.0F;
      var1.addVertex(var2, var9 - var12 - var15, var10 - var13 - var16, var11 - var14 - var17)
         .setUv(0.0F, 0.0F)
         .setColor(var18, var19, var20, var21);
      var1.addVertex(var2, var9 - var12 + var15, var10 - var13 + var16, var11 - var14 + var17)
         .setUv(0.0F, 1.0F)
         .setColor(var18, var19, var20, var21);
      var1.addVertex(var2, var9 + var12 + var15, var10 + var13 + var16, var11 + var14 + var17)
         .setUv(1.0F, 1.0F)
         .setColor(var18, var19, var20, var21);
      var1.addVertex(var2, var9 + var12 - var15, var10 + var13 - var16, var11 + var14 - var17)
         .setUv(1.0F, 0.0F)
         .setColor(var18, var19, var20, var21);
   }

   private void vertex(VertexConsumer var1, Matrix4f var2, float var3, float var4, float var5, int var6) {
      var1.addVertex(var2, var3, var4, var5)
         .setColor(
            (float)(var6 >> 16 & 0xFF) / 255.0F, (float)(var6 >> 8 & 0xFF) / 255.0F, (float)(var6 & 0xFF) / 255.0F, (float)(var6 >>> 24 & 0xFF) / 255.0F
         );
   }

   private static float alphaOf(int var0) {
      return (float)(var0 >>> 24 & 0xFF);
   }

   private static int setAlphaF(int var0, float var1) {
      int var2 = Mth.clamp(Math.round(var1), 0, 255);
      return var0 & 16777215 | var2 << 24;
   }

   private static float brightnessOf(int var0) {
      float[] var1 = Color.RGBtoHSB(var0 >> 16 & 0xFF, var0 >> 8 & 0xFF, var0 & 0xFF, null);
      return var1[2];
   }

   private static int darken(int var0, float var1) {
      int var2 = (int)((float)(var0 >> 16 & 0xFF) * var1);
      int var3 = (int)((float)(var0 >> 8 & 0xFF) * var1);
      int var4 = (int)((float)(var0 & 0xFF) * var1);
      return var0 & 0xFF000000 | var2 << 16 | var3 << 8 | var4;
   }

   private static int lerpKeepNone(int var0, int var1, float var2) {
      var2 = Mth.clamp(var2, 0.0F, 1.0F);
      int var3 = Mth.lerpInt(var2, var0 >> 16 & 0xFF, var1 >> 16 & 0xFF);
      int var4 = Mth.lerpInt(var2, var0 >> 8 & 0xFF, var1 >> 8 & 0xFF);
      int var5 = Mth.lerpInt(var2, var0 & 0xFF, var1 & 0xFF);
      int var6 = Mth.lerpInt(var2, var0 >>> 24 & 0xFF, var1 >>> 24 & 0xFF);
      return var6 << 24 | var3 << 16 | var4 << 8 | var5;
   }

   private static int lerpToWhiteKeepAlpha(int var0, float var1) {
      int var2 = var0 >>> 24 & 0xFF;
      int var3 = lerpKeepNone(var0, -1, Mth.clamp(var1, 0.0F, 1.0F));
      return var3 & 16777215 | var2 << 24;
   }

   private static float easeInOutQuadWave(float var0) {
      float var1 = 2.0F * var0 - 1.0F;
      return 1.0F - var1 * var1;
   }

   @Environment(EnvType.CLIENT)
   static class iiliilliliilliliilliliillilliililliililiililli {
      double posX;
      double posY;
      double posZ;
      double prevPosX;
      double prevPosY;
      double prevPosZ;
      double speed = Math.random() / 50.0;
      final float radianYaw = (float)Math.random() * 360.0F;
      final float radianPitch = -45.0F + (float)Math.random() * 90.0F;
      final long startTime = System.currentTimeMillis();
      final int maxTime;

      iiliilliliilliliilliliillilliililliililiililli(FireFliesModule.MoluchClient var1, int var2) {
         this.maxTime = var2;
         this.posX = var1.pos.x;
         this.posY = var1.pos.y;
         this.posZ = var1.pos.z;
         this.prevPosX = this.posX;
         this.prevPosY = this.posY;
         this.prevPosZ = this.posZ;
      }

      double timePC() {
         return (double)Mth.clamp((float)(System.currentTimeMillis() - this.startTime) / (float)this.maxTime, 0.0F, 1.0F);
      }

      boolean toRemove() {
         return this.timePC() >= 1.0;
      }

      void motionSparkProcess() {
         float var1 = (float)Math.toRadians((double)this.radianYaw);
         this.prevPosX = this.posX;
         this.prevPosY = this.posY;
         this.prevPosZ = this.posZ;
         this.posX = this.posX + (double)Mth.sin((double)var1) * this.speed;
         this.posY = this.posY + (double)Mth.cos((double)((float)Math.toRadians((double)(this.radianPitch - 90.0F)))) * this.speed;
         this.posZ = this.posZ + (double)Mth.cos((double)var1) * this.speed;
         this.speed /= 1.2;
      }

      double getRenderPosX(float var1) {
         return this.prevPosX + (this.posX - this.prevPosX) * (double)var1;
      }

      double getRenderPosY(float var1) {
         return this.prevPosY + (this.posY - this.prevPosY) * (double)var1;
      }

      double getRenderPosZ(float var1) {
         return this.prevPosZ + (this.posZ - this.prevPosZ) * (double)var1;
      }
   }

   @Environment(EnvType.CLIENT)
   static class AccountData {
      final double x;
      final double y;
      final double z;
      final long startTime = System.currentTimeMillis();
      final int maxTime;

      AccountData(FireFliesModule.MoluchClient var1, int var2) {
         this.maxTime = var2;
         this.x = var1.pos.x;
         this.y = var1.pos.y;
         this.z = var1.pos.z;
      }

      boolean toRemove() {
         return System.currentTimeMillis() - this.startTime >= (long)this.maxTime;
      }
   }

   @Environment(EnvType.CLIENT)
   class MoluchClient {
      final List<FireFliesModule.AccountData> trailParts = new ArrayList<>();
      final List<FireFliesModule.iiliilliliilliliilliliillilliililliililiililli> sparkParts = new ArrayList<>();
      Vec3 prevPos;
      Vec3 pos;
      float alphaAnim = 0.0F;
      float alphaTarget = 1.0F;
      int msChangeSideRate = this.getMsChangeSideRate();
      final int color;
      float moveYawSet = FireFliesModule.getRandom(0.0, 360.0);
      float speed = FireFliesModule.getRandom(0.08, 0.175);
      float yMotion = FireFliesModule.getRandom(-0.075, 0.1);
      float moveYaw = this.moveYawSet;
      final float maxAlive;
      final long startTime = System.currentTimeMillis();
      long rateTimer = this.startTime;
      boolean toRemove;

      MoluchClient(Vec3 var2, float var3, int var4) {
         this.color = var4;
         this.pos = var2;
         this.prevPos = var2;
         this.maxAlive = var3;
      }

      float getTimePC() {
         return Mth.clamp((float)(System.currentTimeMillis() - this.startTime) / this.maxAlive, 0.0F, 1.0F);
      }

      float getAlphaPC() {
         return this.alphaAnim;
      }

      Vec3 getRenderPosVec(float var1) {
         return this.pos
            .add(
               -(this.prevPos.x - this.pos.x) * (double)var1,
               -(this.prevPos.y - this.pos.y) * (double)var1,
               -(this.prevPos.z - this.pos.z) * (double)var1
            );
      }

      void updatePart() {
         this.alphaAnim = this.alphaAnim + Mth.clamp(this.alphaTarget - this.alphaAnim, -0.02F, 0.02F) * 2.0F;
         this.alphaAnim = Mth.clamp(this.alphaAnim, 0.0F, 1.0F);
         if (System.currentTimeMillis() - this.rateTimer >= (long)this.msChangeSideRate) {
            this.msChangeSideRate = this.getMsChangeSideRate();
            this.rateTimer = System.currentTimeMillis();
            this.moveYawSet = FireFliesModule.getRandom(0.0, 360.0);
         }

         this.moveYaw = Mth.lerp(0.065F, this.moveYaw, this.moveYawSet);
         this.speed /= 1.005F;
         float var1 = -Mth.sin((double)((float)Math.toRadians((double)this.moveYaw))) * this.speed;
         float var2 = Mth.cos((double)((float)Math.toRadians((double)this.moveYaw))) * this.speed;
         this.prevPos = this.pos;
         float var3 = 0.1F;
         boolean var4 = !MinecraftAccessor.mc
            .level
            .noCollision(
               new AABB(
                  this.pos.x - (double)(var3 / 2.0F),
                  this.pos.y,
                  this.pos.z - (double)(var3 / 2.0F),
                  this.pos.x + (double)(var3 / 2.0F),
                  this.pos.y + (double)var3,
                  this.pos.z + (double)(var3 / 2.0F)
               )
            );
         float var5 = var4 ? 0.3F : 1.0F;
         this.yMotion /= 1.02F;
         this.pos = this.pos.add((double)(var1 / var5), (double)(this.yMotion / var5), (double)(var2 / var5));
         if (this.getTimePC() >= 1.0F) {
            this.alphaTarget = 0.0F;
            if (this.getAlphaPC() < 0.004F) {
               this.setToRemove();
            }
         }

         this.trailParts.add(new FireFliesModule.AccountData(this, 500));
         this.trailParts.removeIf(FireFliesModule.AccountData::toRemove);

         for (int var6 = 0; var6 < 2; var6++) {
            this.sparkParts.add(new FireFliesModule.iiliilliliilliliilliliillilliililliililiililli(this, 600));
         }

         this.sparkParts.forEach(FireFliesModule.iiliilliliilliliilliliillilliililliililiililli::motionSparkProcess);
         this.sparkParts.removeIf(FireFliesModule.iiliilliliilliliilliliillilliililliililiililli::toRemove);
      }

      void setToRemove() {
         this.toRemove = true;
      }

      boolean isToRemove() {
         return this.toRemove;
      }

      int getMsChangeSideRate() {
         return (int)FireFliesModule.getRandom(300.5, 900.5);
      }
   }
}

