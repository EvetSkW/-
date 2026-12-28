package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.PacketEvent;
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
import ru.white.utils.math.ColorUtils;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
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
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

@ModuleInfoAnnotation(
   name = "Totem Ghost",
   desc = "Призрак модельки при лопании тотема",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class TotemGhost extends Module implements ModulePreview {
   public ButtonSetting previewButton = PreviewSettings.button(this);
   public ModeSetting typeColor = new ModeSetting(this, "Режим цвета", "Тема", "Свой");
   public ColorSetting tintColor = new ColorSetting(this, "Цвет", -16711681).setVisible(() -> this.typeColor.is("Свой"));
   public FloatSetting rise = new FloatSetting(this, "Высота подъёма", 2.0F, 0.5F, 4.0F, 0.1F);
   public FloatSetting duration = new FloatSetting(this, "Длительность", 2.0F, 1.0F, 4.0F, 0.1F);
   private final PreviewSettings previewSettings = PreviewSettings.of(this, 4.0F, 0.0F, 3.0F);
   private static final float[][] PARTS = new float[][]{
      {-0.25F, 1.5F, -0.25F, 0.25F, 2.0F, 0.25F},
      {-0.25F, 0.75F, -0.125F, 0.25F, 1.5F, 0.125F},
      {0.25F, 0.75F, -0.125F, 0.5F, 1.5F, 0.125F},
      {-0.5F, 0.75F, -0.125F, -0.25F, 1.5F, 0.125F},
      {0.0F, 0.0F, -0.125F, 0.25F, 0.75F, 0.125F},
      {-0.25F, 0.0F, -0.125F, 0.0F, 0.75F, 0.125F}
   };
   private static final float[][] PIVOTS = new float[][]{
      {0.0F, 1.5F, 0.0F}, {0.0F, 0.75F, 0.0F}, {0.375F, 1.4F, 0.0F}, {-0.375F, 1.4F, 0.0F}, {0.125F, 0.75F, 0.0F}, {-0.125F, 0.75F, 0.0F}
   };
   static final int PART_COUNT = PARTS.length;
   private static final int[][] FACES = new int[][]{{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};
   private static final int[][] EDGES = new int[][]{{0, 1}, {1, 3}, {3, 2}, {2, 0}, {4, 5}, {5, 7}, {7, 6}, {6, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
   private final List<TotemGhost.MoluchClient> ghosts = new ArrayList<>();
   private final BufferAllocator allocator = new BufferAllocator(16384);
   private static final Identifier GLOW_TEXTURE_BIG = Identifier.of("client", "textures/visuals/particles_1.png");
   private static final Identifier GLOW_TEXTURE_SMALL = Identifier.of("client", "textures/visuals/particles_2.png");
   private static final RenderPipeline FILL_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.POSITION_COLOR_SNIPPET})
         .withLocation(Identifier.of("client", "totem_ghost_fill"))
         .withVertexFormat(VertexFormats.POSITION_COLOR, DrawMode.QUADS)
         .withCull(false)
         .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final RenderLayer FILL_LAYER = RenderLayer.of(
      "totem_ghost_fill", RenderSetup.builder(FILL_PIPELINE).translucent().expectedBufferSize(4096).build()
   );
   private static final RenderPipeline LINE_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.POSITION_COLOR_SNIPPET})
         .withLocation(Identifier.of("client", "totem_ghost_lines"))
         .withVertexFormat(VertexFormats.POSITION_COLOR, DrawMode.DEBUG_LINES)
         .withCull(false)
         .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final RenderLayer LINE_LAYER = RenderLayer.of(
      "totem_ghost_lines", RenderSetup.builder(LINE_PIPELINE).expectedBufferSize(4096).build()
   );
   private static final RenderPipeline GLOW_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.POSITION_TEX_COLOR_SNIPPET})
         .withLocation(Identifier.of("client", "totem_ghost_glow"))
         .withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, DrawMode.QUADS)
         .withCull(false)
         .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final RenderLayer GLOW_LAYER_BIG = RenderLayer.of(
      "totem_ghost_glow_big",
      RenderSetup.builder(GLOW_PIPELINE).texture("Sampler0", GLOW_TEXTURE_BIG).translucent().expectedBufferSize(1024).build()
   );
   private static final RenderLayer GLOW_LAYER_SMALL = RenderLayer.of(
      "totem_ghost_glow_small",
      RenderSetup.builder(GLOW_PIPELINE).texture("Sampler0", GLOW_TEXTURE_SMALL).translucent().expectedBufferSize(1024).build()
   );

   public int getColor() {
      return this.typeColor.is("Тема") ? ColorUtils.getClientColor1(1) : this.tintColor.getValue();
   }

   @Override
   public void toggle() {
      super.toggle();
      this.ghosts.clear();
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      this.ghosts.clear();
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
   public void previewSpawn(PreviewContext var1) {
      this.spawnGhost(var1.dummy());
   }

   @Override
   public void previewStop() {
      this.ghosts.clear();
   }

   @PriorityAnnotation
   public void onPacket(PacketEvent var1) {
      if (var1.getPacket() instanceof EntityStatusS2CPacket var2) {
         if (var2.getStatus() == 35) {
            if (mc.world != null) {
               Entity var4 = var2.getEntity(mc.world);
               if (var4 != null) {
                  this.spawnGhost(var4);
               }
            }
         }
      }
   }

   public void spawnGhost(Entity var1) {
      if (this.isEnabled() && var1 != null) {
         TotemGhost.MoluchClient var2 = new TotemGhost.MoluchClient(
            var1.getEntityPos(), var1.getYaw()
         );
         if (var1 instanceof LivingEntity var3) {
            var2.bodyYaw = var3.getBodyYaw();
            var2.headYawDeg = MathHelper.clamp(MathHelper.wrapDegrees(var3.getHeadYaw() - var3.getBodyYaw()), -75.0F, 75.0F);
            float var4 = var3.limbAnimator.getAnimationProgress();
            float var5 = Math.min(var3.limbAnimator.getSpeed(), 1.0F);
            var2.partPitchDeg[0] = var3.getPitch();
            var2.partPitchDeg[2] = (float)Math.toDegrees((double)(MathHelper.cos((double)(var4 * 0.6662F + (float) Math.PI)) * 2.0F * var5 * 0.5F));
            var2.partPitchDeg[3] = (float)Math.toDegrees((double)(MathHelper.cos((double)(var4 * 0.6662F)) * 2.0F * var5 * 0.5F));
            var2.partPitchDeg[4] = (float)Math.toDegrees((double)(MathHelper.cos((double)(var4 * 0.6662F)) * 1.4F * var5));
            var2.partPitchDeg[5] = (float)Math.toDegrees((double)(MathHelper.cos((double)(var4 * 0.6662F + (float) Math.PI)) * 1.4F * var5));
         } else {
            var2.bodyYaw = var1.getYaw();
         }

         this.ghosts.add(var2);
      }
   }

   @PriorityAnnotation
   public void onRender3D(WorldRenderEvent var1) {
      if (!this.ghosts.isEmpty() && mc.player != null && mc.world != null) {
         long var2 = System.currentTimeMillis();
         long var4 = (long)(this.duration.getValue() * 1000.0F);
         float var6 = this.rise.getValue();
         int var7 = this.getColor();
         int var8 = var7 >> 16 & 0xFF;
         int var9 = var7 >> 8 & 0xFF;
         int var10 = var7 & 0xFF;
         MatrixStack var11 = var1.getMatrixStack();
         Vec3d var12 = mc.gameRenderer.getCamera().getCameraPos();
         Iterator var13 = this.ghosts.iterator();

         while (var13.hasNext()) {
            TotemGhost.MoluchClient var14 = (TotemGhost.MoluchClient)var13.next();
            float var15 = (float)(var2 - var14.start) / (float)var4;
            if (var15 >= 1.0F) {
               var13.remove();
            } else {
               float var16 = 1.0F - (1.0F - var15) * (1.0F - var15) * (1.0F - var15);
               float var17 = Math.min(var15 * 8.0F, 1.0F);
               float var18 = var15 > 0.55F ? 1.0F - (var15 - 0.55F) / 0.45F : 1.0F;
               var14.alphaValue = var17 * var18;
               double var19 = var14.x - var12.x;
               double var21 = var14.y - var12.y + (double)(var16 * var6);
               double var23 = var14.z - var12.z;
               var11.push();
               var11.translate(var19, var21, var23);
               var11.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-var14.bodyYaw + var15 * 40.0F));

               for (int var25 = 0; var25 < PART_COUNT; var25++) {
                  float var26 = var14.partPitchDeg[var25];
                  float var27 = var25 == 0 ? var14.headYawDeg : 0.0F;
                  if (var26 == 0.0F && var27 == 0.0F) {
                     var14.partMatrices[var25].set(var11.peek().getPositionMatrix());
                  } else {
                     float[] var28 = PIVOTS[var25];
                     var11.push();
                     var11.translate(var28[0], var28[1], var28[2]);
                     if (var27 != 0.0F) {
                        var11.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-var27));
                     }

                     if (var26 != 0.0F) {
                        var11.multiply(RotationAxis.POSITIVE_X.rotationDegrees(var26));
                     }

                     var11.translate(-var28[0], -var28[1], -var28[2]);
                     var14.partMatrices[var25].set(var11.peek().getPositionMatrix());
                     var11.pop();
                  }
               }

               var11.pop();
               var11.push();
               var11.translate(var19, var21 + 1.1, var23);
               var11.multiply(mc.gameRenderer.getCamera().getRotation());
               var14.glowMatrix.set(var11.peek().getPositionMatrix());
               var11.pop();
            }
         }

         if (!this.ghosts.isEmpty()) {
            Immediate var29 = VertexConsumerProvider.immediate(this.allocator);
            VertexConsumer var30 = var29.getBuffer(FILL_LAYER);

            for (TotemGhost.MoluchClient var38 : this.ghosts) {
               int var42 = (int)(var38.alphaValue * 0.25F * 255.0F);
               if (var42 > 0) {
                  for (int var44 = 0; var44 < PART_COUNT; var44++) {
                     drawBoxFill(var30, var38.partMatrices[var44], PARTS[var44], var8, var9, var10, var42);
                  }
               }
            }

            var30 = var29.getBuffer(LINE_LAYER);

            for (TotemGhost.MoluchClient var39 : this.ghosts) {
               int var43 = (int)(var39.alphaValue * 0.45F * 255.0F);
               if (var43 > 0) {
                  for (int var45 = 0; var45 < PART_COUNT; var45++) {
                     drawBoxLines(var30, var39.partMatrices[var45], PARTS[var45], var8, var9, var10, var43);
                  }
               }
            }

            var30 = var29.getBuffer(GLOW_LAYER_BIG);

            for (TotemGhost.MoluchClient var40 : this.ghosts) {
               drawGlow(var30, var40.glowMatrix, var8, var9, var10, (int)(110.0F * var40.alphaValue), 1.5F);
            }

            var30 = var29.getBuffer(GLOW_LAYER_SMALL);

            for (TotemGhost.MoluchClient var41 : this.ghosts) {
               drawGlow(var30, var41.glowMatrix, var8, var9, var10, (int)(160.0F * var41.alphaValue), 0.7F);
            }

            var29.draw();
         }
      }
   }

   private static float corner(float[] var0, int var1, int var2) {
      return (var1 >> var2 & 1) == 0 ? var0[var2] : var0[var2 + 3];
   }

   private static void drawBoxFill(VertexConsumer var0, Matrix4f var1, float[] var2, int var3, int var4, int var5, int var6) {
      for (int[] var10 : FACES) {
         for (int var14 : var10) {
            var0.vertex(var1, corner(var2, var14, 0), corner(var2, var14, 1), corner(var2, var14, 2)).color(var3, var4, var5, var6);
         }
      }
   }

   private static void drawBoxLines(VertexConsumer var0, Matrix4f var1, float[] var2, int var3, int var4, int var5, int var6) {
      for (int[] var10 : EDGES) {
         var0.vertex(var1, corner(var2, var10[0], 0), corner(var2, var10[0], 1), corner(var2, var10[0], 2)).color(var3, var4, var5, var6);
         var0.vertex(var1, corner(var2, var10[1], 0), corner(var2, var10[1], 1), corner(var2, var10[1], 2)).color(var3, var4, var5, var6);
      }
   }

   private static void drawGlow(VertexConsumer var0, Matrix4f var1, int var2, int var3, int var4, int var5, float var6) {
      if (var5 > 0) {
         var0.vertex(var1, -var6, -var6, 0.0F)
            .color(var2, var3, var4, var5)
            .texture(0.0F, 1.0F)
            .overlay(OverlayTexture.DEFAULT_UV)
            .light(15728880)
            .normal(0.0F, 0.0F, 1.0F);
         var0.vertex(var1, var6, -var6, 0.0F)
            .color(var2, var3, var4, var5)
            .texture(1.0F, 1.0F)
            .overlay(OverlayTexture.DEFAULT_UV)
            .light(15728880)
            .normal(0.0F, 0.0F, 1.0F);
         var0.vertex(var1, var6, var6, 0.0F)
            .color(var2, var3, var4, var5)
            .texture(1.0F, 0.0F)
            .overlay(OverlayTexture.DEFAULT_UV)
            .light(15728880)
            .normal(0.0F, 0.0F, 1.0F);
         var0.vertex(var1, -var6, var6, 0.0F)
            .color(var2, var3, var4, var5)
            .texture(0.0F, 0.0F)
            .overlay(OverlayTexture.DEFAULT_UV)
            .light(15728880)
            .normal(0.0F, 0.0F, 1.0F);
      }
   }

   @Environment(EnvType.CLIENT)
   static class MoluchClient {
      final double x;
      final double y;
      final double z;
      final long start;
      float bodyYaw;
      float headYawDeg;
      final float[] partPitchDeg = new float[TotemGhost.PART_COUNT];
      float alphaValue;
      final Matrix4f[] partMatrices = new Matrix4f[TotemGhost.PART_COUNT];
      final Matrix4f glowMatrix = new Matrix4f();

      MoluchClient(Vec3d var1, float var2) {
         this.x = var1.x;
         this.y = var1.y;
         this.z = var1.z;
         this.bodyYaw = var2;
         this.start = System.currentTimeMillis();

         for (int var3 = 0; var3 < TotemGhost.PART_COUNT; var3++) {
            this.partMatrices[var3] = new Matrix4f();
         }
      }
   }
}

