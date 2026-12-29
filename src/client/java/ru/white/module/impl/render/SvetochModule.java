package ru.white.module.impl.render;

import ru.white.utils.render.StagedImmediateRenderer;
import ru.white.MoluchClient;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.PositionRotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ColorSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.RenderMathUtils;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

@ModuleInfoAnnotation(
   name = "Svetoch",
   desc = "Летающие светящиеся кубы с физикой",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class SvetochModule extends Module {
   public ModeSetting typeColor = new ModeSetting(this, "Режим цвета", "Тема", "Свой");
   public ColorSetting tintColor = new ColorSetting(this, "Цвет", -16711681).setVisible(() -> this.typeColor.is("Свой"));
   public FloatSetting count = new FloatSetting(this, "Кол кубиков", 100.0F, 50.0F, 300.0F, 1.0F);
   public FloatSetting cubeSize = new FloatSetting(this, "Размер куба", 0.26F, 0.1F, 0.6F, 0.02F);
   private static final long LIFETIME = 1500L;
   private static final double CULL_DIST_SQ = 9216.0;
   private static final float[][] CORNERS = new float[][]{
      {-1.0F, -1.0F, -1.0F},
      {1.0F, -1.0F, -1.0F},
      {1.0F, -1.0F, 1.0F},
      {-1.0F, -1.0F, 1.0F},
      {-1.0F, 1.0F, -1.0F},
      {1.0F, 1.0F, -1.0F},
      {1.0F, 1.0F, 1.0F},
      {-1.0F, 1.0F, 1.0F}
   };
   private static final int[][] FACES = new int[][]{{0, 1, 2, 3}, {4, 5, 6, 7}, {0, 1, 5, 4}, {2, 3, 7, 6}, {1, 2, 6, 5}, {3, 0, 4, 7}};
   private static final int[][] EDGES = new int[][]{{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
   private final List<SvetochModule.MoluchClient> particles = new ArrayList<>();
   private final List<SvetochModule.MoluchClient> visible = new ArrayList<>();
   private final StagedImmediateRenderer allocator = new StagedImmediateRenderer(65536);
   private long lastFrameTime = System.nanoTime();
   private static final Identifier GLOW_TEXTURE_BIG = Identifier.fromNamespaceAndPath("client", "textures/particles/glow.png");
   private static final Identifier GLOW_TEXTURE_SMALL = Identifier.fromNamespaceAndPath("client", "textures/visuals/particles_2.png");
   private static final RenderPipeline FILL_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "svetoch_fill"))
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.QUADS)
         .withCull(false)
         .withDepthTestFunction(CompareOp.GREATER_THAN_OR_EQUAL)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final RenderType FILL_LAYER = RenderType.create(
      "svetoch_fill", RenderSetup.builder(FILL_PIPELINE).createRenderSetup()
   );
   private static final RenderPipeline LINE_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "svetoch_lines"))
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.DEBUG_LINES)
         .withCull(false)
         .withDepthTestFunction(CompareOp.GREATER_THAN_OR_EQUAL)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final RenderType LINE_LAYER = RenderType.create(
      "svetoch_lines", RenderSetup.builder(LINE_PIPELINE).createRenderSetup()
   );
   private static final RenderPipeline GLOW_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.GUI_TEXTURED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "svetoch_glow"))
         .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, PrimitiveTopology.QUADS)
         .withCull(false)
         .withDepthTestFunction(CompareOp.GREATER_THAN_OR_EQUAL)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final RenderType GLOW_LAYER_BIG = RenderType.create(
      "svetoch_glow_big", RenderSetup.builder(GLOW_PIPELINE).withTexture("Sampler0", GLOW_TEXTURE_BIG).sortOnUpload().createRenderSetup()
   );
   private static final RenderType GLOW_LAYER_SMALL = RenderType.create(
      "svetoch_glow_small",
      RenderSetup.builder(GLOW_PIPELINE).withTexture("Sampler0", GLOW_TEXTURE_SMALL).sortOnUpload().createRenderSetup()
   );

   public int getColor() {
      return this.typeColor.is("Тема") ? ColorUtils.getClientColor1(1) : this.tintColor.getValue();
   }

   @Override
   public void toggle() {
      super.toggle();
      this.particles.clear();
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      this.particles.clear();
   }

   @PriorityAnnotation
   public void onUpdate(PositionRotation var1) {
      if (mc.player != null && mc.level != null) {
         int var2 = this.count.getValue().intValue();
         byte var3 = 24;

         for (int var4 = 0; var4 < 3 && this.particles.size() < var2; var4++) {
            Vec3 var5 = mc.player
               .position()
               .add(
                  (double)RenderMathUtils.randomValue((float)(-var3), (float)var3), 0.0, (double)RenderMathUtils.randomValue((float)(-var3), (float)var3)
               );
            BlockPos var6 = mc.level.getHeightmapPos(Types.MOTION_BLOCKING, BlockPos.containing(var5));
            double var7 = (double)((float)var6.getX() + RenderMathUtils.randomValue(-3.0F, 3.0F));
            double var9 = (double)((float)var6.getZ() + RenderMathUtils.randomValue(-3.0F, 3.0F));
            double var11 = mc.player.getY() + (double)RenderMathUtils.randomValue(mc.player.getBbHeight(), (float)var3);
            Vec3 var13 = new Vec3(var7, var11, var9);

            while (!mc.level.isEmptyBlock(BlockPos.containing(var13)) && var13.y < (double)mc.level.getMaxY()) {
               var13 = var13.add(0.0, 1.0, 0.0);
            }

            Vec3 var14 = new Vec3(
               mc.player.getDeltaMovement().x + (double)RenderMathUtils.randomValue(-0.6F, 0.6F),
               RenderMathUtils.randomValue(-0.01, 0.44),
               mc.player.getDeltaMovement().z + (double)RenderMathUtils.randomValue(-0.6F, 0.6F)
            );
            this.particles.add(new SvetochModule.MoluchClient(var13, var14));
         }
      }
   }

   @PriorityAnnotation
   public void onRender3D(WorldRenderEvent var1) {
      if (!this.particles.isEmpty() && mc.player != null && mc.level != null) {
         long var2 = System.currentTimeMillis();
         long var4 = System.nanoTime();
         float var6 = (float)Math.min((double)(var4 - this.lastFrameTime) / 1.0E9, 0.1) * 60.0F;
         this.lastFrameTime = var4;
         PoseStack var7 = var1.getMatrixStack();
         Vec3 var8 = mc.gameRenderer.mainCamera().position();
         Matrix4f var9 = var7.last().pose();
         Quaternionf var10 = mc.gameRenderer.mainCamera().rotation();
         float var11 = (float)(var2 % 9000L) / 9000.0F * 360.0F;
         float var12 = (float)Math.toRadians((double)(var11 * 0.5F));
         int var13 = this.getColor();
         int var14 = var13 >> 16 & 0xFF;
         int var15 = var13 >> 8 & 0xFF;
         int var16 = var13 & 0xFF;
         float var17 = this.cubeSize.getValue();
         StagedImmediateRenderer var18 = this.allocator;
         this.visible.clear();
         Iterator var19 = this.particles.iterator();

         while (var19.hasNext()) {
            SvetochModule.MoluchClient var20 = (SvetochModule.MoluchClient)var19.next();
            var20.update(var2, var6);
            if (var20.shouldRemove()) {
               var19.remove();
            } else if (!(var20.alphaValue <= 0.01F)) {
               double var21 = var20.x - var8.x;
               double var23 = var20.y - var8.y;
               double var25 = var20.z - var8.z;
               if (!(var21 * var21 + var23 * var23 + var25 * var25 > 9216.0)) {
                  var20.cubeMatrix
                     .set(var9)
                     .translate((float)var21, (float)var23, (float)var25)
                     .rotateY((float)Math.toRadians((double)(var11 + var20.phase)))
                     .rotateX(var12);
                  var20.glowMatrix.set(var9).translate((float)var21, (float)var23, (float)var25).rotate(var10);
                  this.visible.add(var20);
               }
            }
         }

         if (!this.visible.isEmpty()) {
            VertexConsumer var33 = var18.getBuffer(FILL_LAYER);

            for (SvetochModule.MoluchClient var22 : this.visible) {
               int var41 = (int)(var22.alphaValue * 0.2F * 255.0F);
               if (var41 > 0) {
                  for (int[] var27 : FACES) {
                     for (int var31 : var27) {
                        float[] var32 = CORNERS[var31];
                        var33.addVertex(var22.cubeMatrix, var32[0] * var17, var32[1] * var17, var32[2] * var17).setColor(var14, var15, var16, var41);
                     }
                  }
               }
            }

            var33 = var18.getBuffer(LINE_LAYER);

            for (SvetochModule.MoluchClient var39 : this.visible) {
               int var42 = (int)(var39.alphaValue * 255.0F);
               if (var42 > 0) {
                  for (int[] var47 : EDGES) {
                     float[] var48 = CORNERS[var47[0]];
                     float[] var49 = CORNERS[var47[1]];
                     var33.addVertex(var39.cubeMatrix, var48[0] * var17, var48[1] * var17, var48[2] * var17).setColor(var14, var15, var16, var42);
                     var33.addVertex(var39.cubeMatrix, var49[0] * var17, var49[1] * var17, var49[2] * var17).setColor(var14, var15, var16, var42);
                  }
               }
            }

            var33 = var18.getBuffer(GLOW_LAYER_BIG);

            for (SvetochModule.MoluchClient var40 : this.visible) {
               drawGlow(var33, var40.glowMatrix, var14, var15, var16, (int)(80.0F * var40.alphaValue), var17 * 6.0F);
            }

            var18.endBatch();
         }
      }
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
   static class MoluchClient {
      private static final double BASE_VELOCITY = 0.05;
      private static final double BOUNCINESS = 0.85;
      private static final double GRAVITY = 1.0E-4;
      double x;
      double y;
      double z;
      double mX;
      double mY;
      double mZ;
      final long start;
      final float phase;
      boolean fadingOut;
      float alphaValue;
      final Animator alpha = new Animator();
      final Matrix4f cubeMatrix = new Matrix4f();
      final Matrix4f glowMatrix = new Matrix4f();

      MoluchClient(Vec3 var1, Vec3 var2) {
         this.start = System.currentTimeMillis();
         this.phase = (float)(Math.random() * 100.0);
         this.x = var1.x;
         this.y = var1.y;
         this.z = var1.z;
         this.mX = var2.x * 0.05;
         this.mY = var2.y * 0.05;
         this.mZ = var2.z * 0.05;
         this.alpha.set(0.0);
         this.alpha.run(1.0, 0.5, EasingFunctions.LINEAR, true);
      }

      void update(long var1, float var3) {
         double var4 = this.x + this.mX * (double)var3;
         double var6 = this.y + this.mY * (double)var3;
         double var8 = this.z + this.mZ * (double)var3;
         if (Math.floor(var4) == Math.floor(this.x) && Math.floor(var6) == Math.floor(this.y) && Math.floor(var8) == Math.floor(this.z)) {
            if (isHit(var4, var6, var8)) {
               this.mX = -this.mX * 0.85;
               this.mY = -this.mY * 0.85;
               this.mZ = -this.mZ * 0.85;
            } else {
               this.x = var4;
               this.y = var6;
               this.z = var8;
            }
         } else {
            if (isHit(var4, this.y, this.z)) {
               this.mX = -this.mX * 0.85;
            } else {
               this.x = var4;
            }

            if (isHit(this.x, var6, this.z)) {
               this.mY = -this.mY * 0.85;
            } else {
               this.y = var6;
            }

            if (isHit(this.x, this.y, var8)) {
               this.mZ = -this.mZ * 0.85;
            } else {
               this.z = var8;
            }
         }

         this.mY -= 1.0E-4 * (double)var3;
         if (!this.fadingOut && var1 - this.start > 1500L) {
            this.fadingOut = true;
            this.alpha.run(0.0, 2.0, EasingFunctions.LINEAR, true);
         }

         this.alpha.update();
         this.alphaValue = this.alpha.get();
      }

      boolean shouldRemove() {
         return this.fadingOut && this.alphaValue <= 0.01F;
      }

      private static boolean isHit(double var0, double var2, double var4) {
         BlockPos var6 = BlockPos.containing(var0, var2, var4);
         return MinecraftAccessor.mc
            .level
            .getBlockState(var6)
            .isCollisionShapeFullBlock(MinecraftAccessor.mc.level, var6);
      }
   }
}

