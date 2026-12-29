package ru.white.module.impl.render;

import ru.white.utils.render.StagedImmediateRenderer;
import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.module.impl.combat.HitBoxesModule;
import ru.white.module.impl.utils.ReportHelperModule;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.ProjectionUtils;
import ru.white.utils.render.DrawUtils;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4d;

@ModuleInfoAnnotation(
   name = "Entity Esp",
   category = ModuleCategory.RENDER,
   desc = "Боксы сущностей через стены"
)
@Environment(EnvType.CLIENT)
public class EntityEspModule extends Module {
   public BoolSetting player = new BoolSetting(this, "Отображения игроков", true);
   public BoolSetting ignoreNaked = new BoolSetting(this, "Игнорировать голых", false)
      .setVisible(() -> this.player.getValue());
   public BoolSetting mobs = new BoolSetting(this, "Отображения мобов", true);
   public BoolSetting items = new BoolSetting(this, "Отображения предметов", true);
   public ModeSetting box = new ModeSetting(this, "Вид бокса", "2д", "3д");
   private final List<Entity> entities = new ArrayList<>();
   private final StagedImmediateRenderer boxAllocator = new StagedImmediateRenderer(262144);
   private static final RenderPipeline BOX_FILL_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("minecraft", "rendertype_lequal_depth_test"))
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.QUADS)
         .withCull(false)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final RenderPipeline BOX_LINE_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("minecraft", "rendertype_lines"))
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.DEBUG_LINES)
         .withCull(false)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final int QUAD_BUFFER_SIZE_BYTES = 4096;
   private static final RenderType BOX_FILL_LAYER = RenderType.create(
      "night_esp_box_fill", RenderSetup.builder(BOX_FILL_PIPELINE).createRenderSetup()
   );
   private static final RenderType BOX_LINE_LAYER = RenderType.create(
      "night_esp_box_line", RenderSetup.builder(BOX_LINE_PIPELINE).createRenderSetup()
   );

   public static EntityEspModule get() {
      return ModuleRegistry.get(EntityEspModule.class);
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      this.entities.clear();
      this.boxAllocator.clear();
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      this.entities.clear();
      if (mc.level != null) {
         for (Entity var3 : mc.level.entitiesForRendering()) {
            if (var3 instanceof Player) {
               Player var4 = (Player)var3;
               if (this.player.getValue()
                  && (var4.getCustomName() == null || !var4.getCustomName().getString().startsWith("Ghost_"))
                  && (!this.ignoreNaked.getValue() || hasArmor(var4))) {
                  this.entities.add(var3);
               }
            } else if (var3 instanceof LivingEntity) {
               if (this.mobs.getValue()) {
                  this.entities.add(var3);
               }
            } else if (var3 instanceof ItemEntity && this.items.getValue()) {
               this.entities.add(var3);
            }
         }
      }
   }

   @PriorityAnnotation
   public void onTick(WorldRenderEvent var1) {
      float var2 = var1.getTickDelta();
      if (mc.level != null && mc.player != null && !this.entities.isEmpty()) {
         if (this.box.is("3д")) {
            StagedImmediateRenderer var3 = this.boxAllocator;

            for (Entity var5 : this.entities) {
               if ((var5 != mc.player || !mc.options.getCameraType().isFirstPerson())
                  && ProjectionUtils.isInFrontOfCamera(var5.getBoundingBox().getCenter())) {
                  this.renderBox(var1.getMatrixStack(), var3, var5, var2);
               }
            }

            var3.endBatch();
         }
      }
   }

   @PriorityAnnotation
   public void onTick(RenderContextEvent var1) {
      float var2 = var1.getPartialTicks();
      if (mc.level != null && mc.player != null) {
         if (this.box.is("2д")) {
            for (Entity var4 : this.entities) {
               Vector4d var5 = ProjectionUtils.getVector4D(var4, var2);
               if (!ProjectionUtils.cantSee(var5)) {
                  float var6 = (float)mc.gameRenderer.mainCamera().position().distanceTo(var4.getBoundingBox().getCenter());
                  if (!(var6 < 1.0F)) {
                     boolean var10000;
                     label28: {
                        if (var4 instanceof Player var8
                           && MoluchClient.get().friendManager().isFriend(var8.getName().getString())) {
                           var10000 = true;
                           break label28;
                        }

                        var10000 = false;
                     }

                     boolean var7 = var10000;
                     this.drawBox(var7, var5, var4);
                  }
               }
            }
         }
      }
   }

   private void drawBox(boolean var1, Vector4d var2, Entity var3) {
      int var4 = var1 ? ColorUtils.getColor(100, 200, 100) : ColorUtils.fade(1);
      if (ReportHelperModule.isReported(var3)) {
         var4 = ReportHelperModule.getReportColor(var4);
      }

      float var5 = (float)var2.x;
      float var6 = (float)var2.y;
      float var7 = (float)var2.z;
      float var8 = (float)var2.w;
      float var9 = (var7 - var5) / 3.0F;
      DrawUtils.Shape.rect(var5 - 0.5F, var6 - 0.5F, var9, 0.5F, var4);
      DrawUtils.Shape.rect(var5 - 0.5F, var6, 0.5F, var9 + 0.5F, var4);
      DrawUtils.Shape.rect(var5 - 0.5F, var8 - var9 - 0.5F, 0.5F, var9, var4);
      DrawUtils.Shape.rect(var5 - 0.5F, var8 - 0.5F, var9, 0.5F, var4);
      DrawUtils.Shape.rect(var7 - var9 + 1.0F, var6 - 0.5F, var9, 0.5F, var4);
      DrawUtils.Shape.rect(var7 + 0.5F, var6, 0.5F, var9 + 0.5F, var4);
      DrawUtils.Shape.rect(var7 + 0.5F, var8 - var9 - 0.5F, 0.5F, var9, var4);
      DrawUtils.Shape.rect(var7 - var9 + 1.0F, var8 - 0.5F, var9, 0.5F, var4);
   }

   public static boolean hasArmor(Player var0) {
      return !var0.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
         || !var0.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
         || !var0.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
         || !var0.getItemBySlot(EquipmentSlot.FEET).isEmpty();
   }

   private void renderBox(PoseStack var1, StagedImmediateRenderer var2, Entity var3, float var4) {
      if (var3 != null) {
         Vec3 var5 = mc.gameRenderer.mainCamera().position();
         double var6 = var3.xOld + (var3.getX() - var3.xOld) * (double)var4;
         double var8 = var3.yOld + (var3.getY() - var3.yOld) * (double)var4;
         double var10 = var3.zOld + (var3.getZ() - var3.zOld) * (double)var4;
         AABB var12 = var3.getBoundingBox();
         double var13 = 0.0;
         if (HitBoxesModule.get().isEnabled() && var3 instanceof Player) {
            var13 = (double)HitBoxesModule.get().size.getValue().floatValue();
         }

         double var15;
         double var17;
         double var19;
         double var21;
         double var23;
         double var25;
         int var10000;
         label23: {
            var15 = var12.minX - var3.getX() + var6 - var13 - var5.x;
            var17 = var12.minY - var3.getY() + var8 - var13 - var5.y;
            var19 = var12.minZ - var3.getZ() + var10 - var13 - var5.z;
            var21 = var12.maxX - var3.getX() + var6 + var13 - var5.x;
            var23 = var12.maxY - var3.getY() + var8 + var13 - var5.y;
            var25 = var12.maxZ - var3.getZ() + var10 + var13 - var5.z;
            if (var3 instanceof AbstractClientPlayer var28 && MoluchClient.get().friendManager().isFriend(var28.getScoreboardName())) {
               var10000 = ColorUtils.GREEN;
               break label23;
            }

            var10000 = ColorUtils.getClientColor1(1);
         }

         int var27 = var10000;
         if (ReportHelperModule.isReported(var3)) {
            var27 = ReportHelperModule.getReportColor(var27);
         }

         int[] var30 = new int[]{
            ColorUtils.gradient(var27, var27, 0, 7),
            ColorUtils.gradient(var27, var27, 90, 7),
            ColorUtils.gradient(var27, var27, 180, 7),
            ColorUtils.gradient(var27, var27, 270, 7)
         };
         Matrix4f var31 = var1.last().pose();
         VertexConsumer var32 = var2.getBuffer(BOX_FILL_LAYER);
         drawBoxFill(var32, var31, var15, var17, var19, var21, var23, var25, var30, 10);
         VertexConsumer var33 = var2.getBuffer(BOX_LINE_LAYER);
         drawBoxOutline(var33, var31, var15, var17, var19, var21, var23, var25, var30, 255, 0.12, 0.08);
      }
   }

   public static void drawBoxFill(
      VertexConsumer var0, Matrix4f var1, double var2, double var4, double var6, double var8, double var10, double var12, int[] var14, int var15
   ) {
      int var16 = ColorUtils.replAlpha(var14[0], var15);
      int var17 = ColorUtils.replAlpha(var14[1], var15);
      int var18 = ColorUtils.replAlpha(var14[2], var15);
      int var19 = ColorUtils.replAlpha(var14[3], var15);
      float var20 = (float)var2;
      float var21 = (float)var8;
      float var22 = (float)var4;
      float var23 = (float)var10;
      float var24 = (float)var6;
      float var25 = (float)var12;
      var0.addVertex(var1, var20, var22, var24).setColor(var16);
      var0.addVertex(var1, var21, var22, var24).setColor(var17);
      var0.addVertex(var1, var21, var22, var25).setColor(var18);
      var0.addVertex(var1, var20, var22, var25).setColor(var19);
      var0.addVertex(var1, var20, var23, var24).setColor(var16);
      var0.addVertex(var1, var20, var23, var25).setColor(var19);
      var0.addVertex(var1, var21, var23, var25).setColor(var18);
      var0.addVertex(var1, var21, var23, var24).setColor(var17);
      var0.addVertex(var1, var20, var22, var25).setColor(var19);
      var0.addVertex(var1, var21, var22, var25).setColor(var18);
      var0.addVertex(var1, var21, var23, var25).setColor(var18);
      var0.addVertex(var1, var20, var23, var25).setColor(var19);
      var0.addVertex(var1, var21, var22, var24).setColor(var17);
      var0.addVertex(var1, var20, var22, var24).setColor(var16);
      var0.addVertex(var1, var20, var23, var24).setColor(var16);
      var0.addVertex(var1, var21, var23, var24).setColor(var17);
      var0.addVertex(var1, var20, var22, var24).setColor(var16);
      var0.addVertex(var1, var20, var22, var25).setColor(var19);
      var0.addVertex(var1, var20, var23, var25).setColor(var19);
      var0.addVertex(var1, var20, var23, var24).setColor(var16);
      var0.addVertex(var1, var21, var22, var25).setColor(var18);
      var0.addVertex(var1, var21, var22, var24).setColor(var17);
      var0.addVertex(var1, var21, var23, var24).setColor(var17);
      var0.addVertex(var1, var21, var23, var25).setColor(var18);
   }

   public static void drawBoxOutline(
      VertexConsumer var0,
      Matrix4f var1,
      double var2,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      int[] var14,
      int var15,
      double var16,
      double var18
   ) {
      int[] var20 = new int[4];

      for (int var21 = 0; var21 < 4; var21++) {
         var20[var21] = ColorUtils.replAlpha(var14[var21], var15);
      }

      drawDashedLineSegment(var0, var1, var2, var4, var6, var8, var4, var6, var20[0], var20[1], var16, var18);
      drawDashedLineSegment(var0, var1, var8, var4, var6, var8, var4, var12, var20[1], var20[2], var16, var18);
      drawDashedLineSegment(var0, var1, var8, var4, var12, var2, var4, var12, var20[2], var20[3], var16, var18);
      drawDashedLineSegment(var0, var1, var2, var4, var12, var2, var4, var6, var20[3], var20[0], var16, var18);
      drawDashedLineSegment(var0, var1, var2, var10, var6, var8, var10, var6, var20[0], var20[1], var16, var18);
      drawDashedLineSegment(var0, var1, var8, var10, var6, var8, var10, var12, var20[1], var20[2], var16, var18);
      drawDashedLineSegment(var0, var1, var8, var10, var12, var2, var10, var12, var20[2], var20[3], var16, var18);
      drawDashedLineSegment(var0, var1, var2, var10, var12, var2, var10, var6, var20[3], var20[0], var16, var18);
      drawDashedLineSegment(var0, var1, var2, var4, var6, var2, var10, var6, var20[0], var20[0], var16, var18);
      drawDashedLineSegment(var0, var1, var8, var4, var6, var8, var10, var6, var20[1], var20[1], var16, var18);
      drawDashedLineSegment(var0, var1, var8, var4, var12, var8, var10, var12, var20[2], var20[2], var16, var18);
      drawDashedLineSegment(var0, var1, var2, var4, var12, var2, var10, var12, var20[3], var20[3], var16, var18);
   }

   public static void drawDashedLineSegment(
      VertexConsumer var0,
      Matrix4f var1,
      double var2,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      int var14,
      int var15,
      double var16,
      double var18
   ) {
      double var20 = var8 - var2;
      double var22 = var10 - var4;
      double var24 = var12 - var6;
      double var26 = Math.sqrt(var20 * var20 + var22 * var22 + var24 * var24);
      if (!(var26 < 0.001)) {
         double var28 = var20 / var26;
         double var30 = var22 / var26;
         double var32 = var24 / var26;
         int var34 = var14 >> 16 & 0xFF;
         int var35 = var14 >> 8 & 0xFF;
         int var36 = var14 & 0xFF;
         int var37 = var14 >> 24 & 0xFF;
         int var38 = var15 >> 16 & 0xFF;
         int var39 = var15 >> 8 & 0xFF;
         int var40 = var15 & 0xFF;
         int var41 = var15 >> 24 & 0xFF;
         double var42 = var16 + var18;

         for (double var44 = 0.0; var44 < var26; var44 += var42) {
            double var48 = Math.min(var44 + var16, var26);
            if (var48 > var44) {
               double var50 = var2 + var28 * var44;
               double var52 = var4 + var30 * var44;
               double var54 = var6 + var32 * var44;
               double var56 = var2 + var28 * var48;
               double var58 = var4 + var30 * var48;
               double var60 = var6 + var32 * var48;
               double var62 = var44 / var26;
               int var64 = (int)((double)var34 + (double)(var38 - var34) * var62);
               int var65 = (int)((double)var35 + (double)(var39 - var35) * var62);
               int var66 = (int)((double)var36 + (double)(var40 - var36) * var62);
               int var67 = (int)((double)var37 + (double)(var41 - var37) * var62);
               var0.addVertex(var1, (float)var50, (float)var52, (float)var54).setColor(var64, var65, var66, var67);
               var62 = var48 / var26;
               var64 = (int)((double)var34 + (double)(var38 - var34) * var62);
               var65 = (int)((double)var35 + (double)(var39 - var35) * var62);
               var66 = (int)((double)var36 + (double)(var40 - var36) * var62);
               var67 = (int)((double)var37 + (double)(var41 - var37) * var62);
               var0.addVertex(var1, (float)var56, (float)var58, (float)var60).setColor(var64, var65, var66, var67);
            }
         }
      }
   }
}

