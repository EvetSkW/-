package ru.white.module.impl.render;

import ru.white.utils.render.StagedImmediateRenderer;
import ru.white.MoluchClient;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.EmptyEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.preview.ModulePreview;
import ru.white.module.api.preview.PreviewContext;
import ru.white.module.api.preview.PreviewSettings;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ButtonSetting;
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
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

@ModuleInfoAnnotation(
   name = "Jump Cube",
   desc = "Кубики вокруг игрока - прыгают и крутятся",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class JumpCubeModule extends Module implements ModulePreview {
   public ButtonSetting previewButton = PreviewSettings.button(this);
   public ModeSetting typeColor = new ModeSetting(this, "Режим цвета", "Тема", "Свой");
   public ColorSetting tintColor = new ColorSetting(this, "Цвет", -16711681).setVisible(() -> this.typeColor.is("Свой"));
   public FloatSetting count = new FloatSetting(this, "Кубиков", 3.0F, 1.0F, 10.0F, 1.0F);
   public FloatSetting size = new FloatSetting(this, "Размер", 0.18F, 0.05F, 0.4F, 0.01F);
   private final PreviewSettings previewSettings = PreviewSettings.none(this);
   private static final int RES_PX = 16;
   private static final long LIFETIME_MS = 2000L;
   private static final double SPAWN_MIN_DST = 0.6;
   private static final double SPAWN_MAX_DST = 2.6;
   private static final double MAX_OWNER_DIST = 6.0;
   private static final long RANGE_FADE_MS = 400L;
   static final int[] JUMP_YAWS = new int[]{0, 90, 180, 270};
   final Random random = new Random();
   private final List<JumpCubeModule.MoluchClient> cubes = new ArrayList<>();
   private final List<JumpCubeModule.MoluchClient> visible = new ArrayList<>();
   private final StagedImmediateRenderer allocator = new StagedImmediateRenderer(65536);
   private static final Identifier GLOW_TEX_BIG = Identifier.fromNamespaceAndPath("client", "textures/visuals/particles_1.png");
   private static final Identifier GLOW_TEX_SMALL = Identifier.fromNamespaceAndPath("client", "textures/visuals/particles_2.png");
   private static final RenderPipeline FILL_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "jump_cube_fill"))
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.QUADS)
         .withCull(false)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final RenderType FILL_LAYER = RenderType.create(
      "jump_cube_fill", RenderSetup.builder(FILL_PIPELINE).createRenderSetup()
   );
   private static final RenderPipeline LINE_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "jump_cube_lines"))
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.DEBUG_LINES)
         .withCull(false)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final RenderType LINE_LAYER = RenderType.create(
      "jump_cube_lines", RenderSetup.builder(LINE_PIPELINE).createRenderSetup()
   );
   private static final RenderPipeline GLOW_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.GUI_TEXTURED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "jump_cube_glow"))
         .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, PrimitiveTopology.QUADS)
         .withCull(false)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final RenderType GLOW_LAYER_BIG = RenderType.create(
      "jump_cube_glow_big", RenderSetup.builder(GLOW_PIPELINE).withTexture("Sampler0", GLOW_TEX_BIG).sortOnUpload().createRenderSetup()
   );
   private static final RenderType GLOW_LAYER_SMALL = RenderType.create(
      "jump_cube_glow_small", RenderSetup.builder(GLOW_PIPELINE).withTexture("Sampler0", GLOW_TEX_SMALL).sortOnUpload().createRenderSetup()
   );

   @Override
   protected void onDisable() {
      this.cubes.clear();
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      this.cubes.clear();
   }

   @PriorityAnnotation
   public void onJump(EmptyEvent var1) {
      for (JumpCubeModule.MoluchClient var3 : this.cubes) {
         var3.tryStartJump();
      }
   }

   @Override
   public PreviewSettings previewSettings() {
      return this.previewSettings;
   }

   @Override
   public void previewSpawn(PreviewContext var1) {
   }

   @Override
   public void previewTick(PreviewContext var1) {
      for (JumpCubeModule.MoluchClient var3 : this.cubes) {
         var3.tryStartJump();
      }
   }

   @Override
   public void previewStop() {
      this.cubes.clear();
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (mc.player != null && mc.level != null) {
         Vec3 var2 = mc.player.position();
         List var3 = this.getPlaceableAround(var2, 0.6, 2.6, 3);
         int var4 = this.count.getValue().intValue();

         for (int var5 = 0; var5 < var4 && !var3.isEmpty(); var5++) {
            int var6 = this.random.nextInt(var3.size());
            Vec3 var7 = this.findSpawnPoint((BlockPos)var3.get(var6), var2);
            if (var7 != null) {
               this.cubes.add(new JumpCubeModule.MoluchClient(var7));
            }
         }

         this.cubes.forEach(JumpCubeModule.MoluchClient::updateLogic);
         this.cubes.removeIf(JumpCubeModule.MoluchClient::isDead);
      }
   }

   @PriorityAnnotation
   public void onRender(WorldRenderEvent var1) {
      if (mc.player != null && mc.level != null && !this.cubes.isEmpty()) {
         float var2 = var1.getTickDelta();
         Vec3 var3 = mc.gameRenderer.mainCamera().position();
         PoseStack var4 = var1.getMatrixStack();
         float var5 = this.size.getValue();
         int var6 = this.typeColor.is("Тема") ? ColorUtils.getClientColor1(1) : this.tintColor.getValue();
         int var7 = var6 >> 16 & 0xFF;
         int var8 = var6 >> 8 & 0xFF;
         int var9 = var6 & 0xFF;
         this.visible.clear();

         for (JumpCubeModule.MoluchClient var11 : this.cubes) {
            if (!var11.isDead()) {
               float var12 = var11.getAlpha();
               if (!(var12 < 0.01F)) {
                  double var13 = var11.spawnPos.x - var3.x;
                  double var15 = var11.spawnPos.y + var11.getJumpYOffset(var2) - var3.y;
                  double var17 = var11.spawnPos.z - var3.z;
                  var4.pushPose();
                  var4.translate(var13, var15, var17);
                  if (var11.jumpTicksMax > 0) {
                     float var19 = Mth.lerp(var2, (float)var11.prevJumpTicks, (float)var11.jumpTicks);
                     float var20 = 1.0F - var19 / (float)var11.jumpTicksMax;
                     var4.rotate(Axis.YP.rotationDegrees((float)var11.jumpYaw));
                     var4.rotate(Axis.XP.rotationDegrees(90.0F * var20));
                  }

                  var4.scale(var12, var12, var12);
                  var11.cubeMatrix.set(var4.last().pose());
                  var4.popPose();
                  var4.pushPose();
                  var4.translate(var13, var15, var17);
                  var4.rotate(mc.gameRenderer.mainCamera().rotation());
                  var4.scale(var12, var12, var12);
                  var11.glowMatrix.set(var4.last().pose());
                  var4.popPose();
                  var11.cachedAlpha = var12;
                  this.visible.add(var11);
               }
            }
         }

         if (!this.visible.isEmpty()) {
            StagedImmediateRenderer var21 = this.allocator;
            VertexConsumer var22 = var21.getBuffer(FILL_LAYER);

            for (JumpCubeModule.MoluchClient var30 : this.visible) {
               int var14 = (int)(var30.cachedAlpha * 0.2F * 255.0F);
               if (var14 > 0) {
                  drawCubeFill(var22, var30.cubeMatrix, var5, var7, var8, var9, var14);
               }
            }

            var22 = var21.getBuffer(LINE_LAYER);

            for (JumpCubeModule.MoluchClient var31 : this.visible) {
               int var34 = (int)(var31.cachedAlpha * 255.0F);
               if (var34 > 0) {
                  drawCubeEdges(var22, var31.cubeMatrix, var5, var7, var8, var9, var34);
               }
            }

            var22 = var21.getBuffer(GLOW_LAYER_BIG);

            for (JumpCubeModule.MoluchClient var32 : this.visible) {
               drawGlow(var22, var32.glowMatrix, var7, var8, var9, (int)(35.0F * var32.cachedAlpha), var5 * 5.5F);
            }

            var22 = var21.getBuffer(GLOW_LAYER_SMALL);

            for (JumpCubeModule.MoluchClient var33 : this.visible) {
               drawGlow(var22, var33.glowMatrix, var7, var8, var9, (int)(40.0F * var33.cachedAlpha), var5 * 1.8F);
            }

            var21.endBatch();
         }
      }
   }

   private List<BlockPos> getPlaceableAround(Vec3 var1, double var2, double var4, int var6) {
      ArrayList var7 = new ArrayList();
      if (mc.level == null) {
         return var7;
      } else {
         double var8 = var1.x;
         double var10 = var1.y + 1.0;
         double var12 = var1.z;

         for (double var14 = var8 - var4; var14 < var8 + var4; var14++) {
            for (double var16 = var12 - var4; var16 < var12 + var4; var16++) {
               for (double var18 = var10 - (double)var6; var18 < var10; var18++) {
                  BlockPos var20 = BlockPos.containing(var14, var18, var16);
                  if (this.canPlace(var20) && !var7.contains(var20)) {
                     var7.add(var20);
                  }
               }
            }
         }

         return var7;
      }
   }

   private boolean canPlace(BlockPos var1) {
      if (mc.level == null) {
         return false;
      } else if (!mc.level.isEmptyBlock(var1)) {
         return false;
      } else {
         return mc.level.isEmptyBlock(var1.below()) ? false : mc.level.getEntities(null, new AABB(var1)).isEmpty();
      }
   }

   private Vec3 findSpawnPoint(BlockPos var1, Vec3 var2) {
      double var3 = 0.0625;
      double var5 = var3 / 2.0;

      for (int var7 = 64; var7 > 0; var7--) {
         Vec3 var8 = new Vec3(
            (double)var1.getX() + this.random.nextDouble(),
            (double)var1.getY() + this.random.nextDouble(),
            (double)var1.getZ() + this.random.nextDouble()
         );
         double var9 = var8.distanceTo(var2);
         if (var9 >= 0.6 && var9 <= 2.6) {
            double var11 = Math.floor(var8.x * 16.0) / 16.0 + var5;
            double var13 = Math.floor(var8.y) + var5 - var3;
            double var15 = Math.floor(var8.z * 16.0) / 16.0 + var5;
            return new Vec3(var11, var13, var15);
         }
      }

      return null;
   }

   private static void drawCubeFill(VertexConsumer var0, Matrix4f var1, float var2, int var3, int var4, int var5, int var6) {
      float var7 = var2 / 2.0F;
      var0.addVertex(var1, -var7, -var7, -var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, var7, -var7, -var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, var7, -var7, var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, -var7, -var7, var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, -var7, var7, -var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, var7, var7, -var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, var7, var7, var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, -var7, var7, var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, -var7, -var7, -var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, var7, -var7, -var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, var7, var7, -var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, -var7, var7, -var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, -var7, -var7, var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, var7, -var7, var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, var7, var7, var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, -var7, var7, var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, -var7, -var7, -var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, -var7, -var7, var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, -var7, var7, var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, -var7, var7, -var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, var7, -var7, -var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, var7, -var7, var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, var7, var7, var7).setColor(var3, var4, var5, var6);
      var0.addVertex(var1, var7, var7, -var7).setColor(var3, var4, var5, var6);
   }

   private static void drawCubeEdges(VertexConsumer var0, Matrix4f var1, float var2, int var3, int var4, int var5, int var6) {
      float var7 = var2 / 2.0F;
      line(var0, var1, -var7, -var7, -var7, var7, -var7, -var7, var3, var4, var5, var6);
      line(var0, var1, var7, -var7, -var7, var7, -var7, var7, var3, var4, var5, var6);
      line(var0, var1, var7, -var7, var7, -var7, -var7, var7, var3, var4, var5, var6);
      line(var0, var1, -var7, -var7, var7, -var7, -var7, -var7, var3, var4, var5, var6);
      line(var0, var1, -var7, var7, -var7, var7, var7, -var7, var3, var4, var5, var6);
      line(var0, var1, var7, var7, -var7, var7, var7, var7, var3, var4, var5, var6);
      line(var0, var1, var7, var7, var7, -var7, var7, var7, var3, var4, var5, var6);
      line(var0, var1, -var7, var7, var7, -var7, var7, -var7, var3, var4, var5, var6);
      line(var0, var1, -var7, -var7, -var7, -var7, var7, -var7, var3, var4, var5, var6);
      line(var0, var1, var7, -var7, -var7, var7, var7, -var7, var3, var4, var5, var6);
      line(var0, var1, var7, -var7, var7, var7, var7, var7, var3, var4, var5, var6);
      line(var0, var1, -var7, -var7, var7, -var7, var7, var7, var3, var4, var5, var6);
   }

   private static void line(
      VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8, int var9, int var10, int var11
   ) {
      var0.addVertex(var1, var2, var3, var4).setColor(var8, var9, var10, var11);
      var0.addVertex(var1, var5, var6, var7).setColor(var8, var9, var10, var11);
   }

   private static void drawGlow(VertexConsumer var0, Matrix4f var1, int var2, int var3, int var4, int var5, float var6) {
      if (var5 > 0) {
         var0.addVertex(var1, -var6, -var6, 0.0F)
            .setColor(var2, var3, var4, var5)
            .setUv(0.0F, 1.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0.0F, 0.0F, 1.0F);
         var0.addVertex(var1, var6, -var6, 0.0F)
            .setColor(var2, var3, var4, var5)
            .setUv(1.0F, 1.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0.0F, 0.0F, 1.0F);
         var0.addVertex(var1, var6, var6, 0.0F)
            .setColor(var2, var3, var4, var5)
            .setUv(1.0F, 0.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0.0F, 0.0F, 1.0F);
         var0.addVertex(var1, -var6, var6, 0.0F)
            .setColor(var2, var3, var4, var5)
            .setUv(0.0F, 0.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0.0F, 0.0F, 1.0F);
      }
   }

   @Environment(EnvType.CLIENT)
   class MoluchClient {
      final Vec3 spawnPos;
      final long spawnTime = System.currentTimeMillis();
      float cachedAlpha;
      int jumpTicks = 0;
      int prevJumpTicks = 0;
      int jumpTicksMax = 0;
      int jumpYaw = 0;
      double jumpHeight = 0.0;
      boolean outOfRange = false;
      long outOfRangeStart = 0L;
      final Matrix4f cubeMatrix = new Matrix4f();
      final Matrix4f glowMatrix = new Matrix4f();

      MoluchClient(Vec3 var2) {
         this.spawnPos = var2;
      }

      void updateLogic() {
         this.prevJumpTicks = this.jumpTicks;
         if (this.jumpTicks > 0) {
            this.jumpTicks--;
         }

         if (MinecraftAccessor.mc.player != null
            && MinecraftAccessor.mc.player.position().distanceTo(this.spawnPos) > 6.0
            && !this.outOfRange) {
            this.outOfRange = true;
            this.outOfRangeStart = System.currentTimeMillis();
         }
      }

      void tryStartJump() {
         if (this.jumpTicks <= 0) {
            this.jumpTicksMax = this.jumpTicks = (int)(14.0F * (0.5F + 0.5F * JumpCubeModule.this.random.nextFloat()));
            this.jumpHeight = (double)(2 + JumpCubeModule.this.random.nextInt(11)) / 16.0;
            this.jumpYaw = JumpCubeModule.JUMP_YAWS[JumpCubeModule.this.random
               .nextInt(JumpCubeModule.JUMP_YAWS.length)];
         }
      }

      float getTimePc() {
         return Mth.clamp((float)(System.currentTimeMillis() - this.spawnTime) / 2000.0F, 0.0F, 1.0F);
      }

      float getRangeFade() {
         return !this.outOfRange ? 1.0F : Mth.clamp(1.0F - (float)(System.currentTimeMillis() - this.outOfRangeStart) / 400.0F, 0.0F, 1.0F);
      }

      float getAlpha() {
         float var1 = this.getTimePc();
         float var2 = var1 < 0.1F ? var1 / 0.1F : (var1 > 0.8F ? 1.0F - (var1 - 0.8F) / 0.2F : 1.0F);
         return Mth.clamp(var2, 0.0F, 1.0F) * this.getRangeFade();
      }

      double getJumpYOffset(float var1) {
         if (this.jumpTicksMax <= 0) {
            return 0.0;
         } else {
            float var2 = Mth.lerp(var1, (float)this.prevJumpTicks, (float)this.jumpTicks) / (float)this.jumpTicksMax;
            if (var2 > 0.5F) {
               var2 = 1.0F - var2;
            }

            return (double)var2 * 2.0 * this.jumpHeight;
         }
      }

      boolean isDead() {
         return this.getTimePc() >= 1.0F || this.outOfRange && this.getRangeFade() <= 0.01F;
      }
   }
}

