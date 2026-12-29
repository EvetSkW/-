package ru.white.module.impl.render;

import ru.white.utils.render.StagedImmediateRenderer;
import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.MultiBoolSetting;
import ru.white.utils.ItemRendererUtils;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.ProjectionUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.font.FontRegistry;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

@ModuleInfoAnnotation(
        name = "Trajectories",
        desc = "Показывает траекторию, иконку и точку падения жемчуга, стрелы и трезубца",
        category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class Trajectories extends Module {
   private static final int MAX_STEPS = 200;
   public final MultiBoolSetting items = new MultiBoolSetting(
           this,
           "Предметы",
           BoolSetting.of("Жемчуг эндера", true),
           BoolSetting.of("Стрелы", true),
           BoolSetting.of("Трезубец", true),
           BoolSetting.of("Зелья", true),
           BoolSetting.of("Снежки", true)
   );
   public final BoolSetting fromHand = new BoolSetting(this, "Из рук", true);
   public final BoolSetting flying = new BoolSetting(this, "Летящие снаряды", true);
   public final BoolSetting showLine = new BoolSetting(this, "Линия траектории", true);
   public final BoolSetting glow = new BoolSetting(this, "Свечение линии", false)
           .setVisible(() -> this.showLine.getValue());
   public final BoolSetting showIcon = new BoolSetting(this, "Иконка предмета", true);
   public final BoolSetting showTime = new BoolSetting(this, "Время до падения", true);
   public final BoolSetting showImpactInfo = new BoolSetting(this, "Информация о попадании", true);
   public final BoolSetting showHud = new BoolSetting(this, "HUD предупреждение", false);
   public final FloatSetting lineWidth = new FloatSetting(
           this, "Толщина линии", 2.0F, 1.0F, 5.0F, 0.5F
   )
           .setVisible(() -> this.showLine.getValue());
   public final FloatSetting indicatorSize = new FloatSetting(
           this, "Размер метки", 0.5F, 0.1F, 2.0F, 0.1F
   );
   private static final int HELD_KEY = 0;
   // FIX: разные скорости сглаживания — рука отзывчивая, летящий снаряд стабильный
   private static final float HAND_SMOOTH_SPEED = 60.0F;
   private static final float FLYING_SMOOTH_SPEED = 30.0F;
   private final StagedImmediateRenderer allocator = new StagedImmediateRenderer(131072);
   private final Map<Integer, Trajectories.AccountData> smoothed = new LinkedHashMap<>();
   private final List<Trajectories.AccountData> renderStates = new ArrayList<>();
   private long lastFrameNs = 0L;
   private static final RenderPipeline LINE_PIPELINE = RenderPipelines.register(
           ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
                   .withLocation(Identifier.fromNamespaceAndPath("client", "trajectories_line"))
                   .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.DEBUG_LINES)
                   .withCull(false)
                   .withDepthTestFunction(CompareOp.GREATER_THAN_OR_EQUAL)
                   .withDepthWrite(false)
                   .withBlend(BlendFunction.LIGHTNING)
                   .build()
   );
   private static final RenderPipeline FILL_PIPELINE = RenderPipelines.register(
           ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
                   .withLocation(Identifier.fromNamespaceAndPath("client", "trajectories_fill"))
                   .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.QUADS)
                   .withCull(false)
                   .withDepthTestFunction(CompareOp.GREATER_THAN_OR_EQUAL)
                   .withDepthWrite(false)
                   .withBlend(BlendFunction.LIGHTNING)
                   .build()
   );
   private static final RenderType LINE_LAYER = RenderType.create(
           "trajectories_line", RenderSetup.builder(LINE_PIPELINE).createRenderSetup()
   );
   private static final RenderType FILL_LAYER = RenderType.create(
           "trajectories_fill", RenderSetup.builder(FILL_PIPELINE).createRenderSetup()
   );
   private static final RenderPipeline RIBBON_PIPELINE = RenderPipelines.register(
           ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
                   .withLocation(Identifier.fromNamespaceAndPath("client", "trajectories_ribbon"))
                   .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.QUADS)
                   .withCull(false)
                   .withDepthTestFunction(CompareOp.ALWAYS_PASS)
                   .withDepthWrite(false)
                   .withBlend(BlendFunction.TRANSLUCENT)
                   .build()
   );
   private static final RenderType RIBBON_LAYER = RenderType.create(
           "trajectories_ribbon", RenderSetup.builder(RIBBON_PIPELINE).createRenderSetup()
   );
   private static final RenderPipeline GLOW_RIBBON_PIPELINE = RenderPipelines.register(
           ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
                   .withLocation(Identifier.fromNamespaceAndPath("client", "trajectories_glow_ribbon"))
                   .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.QUADS)
                   .withCull(false)
                   .withDepthTestFunction(CompareOp.ALWAYS_PASS)
                   .withDepthWrite(false)
                   .withBlend(BlendFunction.LIGHTNING)
                   .build()
   );
   private static final RenderType GLOW_RIBBON_LAYER = RenderType.create(
           "trajectories_glow_ribbon", RenderSetup.builder(GLOW_RIBBON_PIPELINE).createRenderSetup()
   );

   @Override
   protected void onDisable() {
      this.smoothed.clear();
      this.renderStates.clear();
      this.lastFrameNs = 0L;
   }

   @PriorityAnnotation
   public void onRender3D(WorldRenderEvent var1) {
      if (mc.player != null && mc.level != null) {
         float var2 = var1.getTickDelta();
         long var3 = System.nanoTime();
         float var5 = this.lastFrameNs == 0L ? 0.05F : Math.min(0.1F, (float)(var3 - this.lastFrameNs) / 1.0E9F);
         this.lastFrameNs = var3;
         this.updateSmoothedPredictions(var2, var5);
         if (!this.renderStates.isEmpty()) {
            PoseStack var6 = var1.getMatrixStack();
            Vec3 var7 = mc.gameRenderer.mainCamera().position();
            Matrix4f var8 = var6.last().pose();
            StagedImmediateRenderer var9 = this.allocator;
            if (this.showLine.getValue()) {
               ArrayList<Trajectories.iiliilliliilliliilliliillilliililliililiililli> var10 = new ArrayList<>(this.renderStates.size());

               for (Trajectories.AccountData var12 : this.renderStates) {
                  Trajectories.iiliilliliilliliilliliillilliililliililiililli var13 = this.buildRibbon(var12, var7);
                  if (var13 != null) {
                     var10.add(var13);
                  }
               }

               if (this.glow.getValue()) {
                  VertexConsumer var15 = var9.getBuffer(GLOW_RIBBON_LAYER);

                  for (Trajectories.iiliilliliilliliilliliillilliililliililiililli var23 : var10) {
                     emitGlowRibbon(var15, var8, var23);
                  }
               }

               VertexConsumer var16 = var9.getBuffer(RIBBON_LAYER);

               for (Trajectories.iiliilliliilliliilliliillilliililliililiililli var24 : var10) {
                  emitRibbon(var16, var8, var24);
               }
            }

            VertexConsumer var14 = var9.getBuffer(FILL_LAYER);

            for (Trajectories.AccountData var21 : this.renderStates) {
               this.drawLandingMarkerFill(var14, var8, var7, var21);
            }

            VertexConsumer var18 = var9.getBuffer(LINE_LAYER);

            for (Trajectories.AccountData var25 : this.renderStates) {
               this.drawLandingMarkerLines(var18, var8, var7, var25);
            }

            var9.endBatch();
         }
      }
   }

   @PriorityAnnotation
   public void onDisplay(RenderContextEvent var1) {
      if (mc.player != null && !this.renderStates.isEmpty()) {
         if (this.showIcon.getValue() || this.showTime.getValue()) {
            for (Trajectories.AccountData var3 : this.renderStates) {
               Vec3 var4 = ProjectionUtils.worldSpaceToScreenSpace(var3.impact.add(0.0, 0.25, 0.0));
               if (!(var4.z <= 0.0) && !(var4.z >= 1.0)) {
                  float var5 = (float)var4.x;
                  float var6 = (float)var4.y;
                  float var7 = 10.0F;
                  float var8 = var7 + 4.0F;
                  if (this.showIcon.getValue() && !var3.icon.isEmpty()) {
                     DrawUtils.Shape.rect(
                             var5 - var8 / 2.0F, var6 - var8 / 2.0F, var8, var8, ColorUtils.getColor(11, 11, 11, 140), 4.0F
                     );
                     ItemRendererUtils.drawItemWithContext(var1.getDrawContext(), var3.icon, var5 - var7 / 2.0F, var6 - var7 / 2.0F, var7 / 16.0F, 1.0F);
                  }

                  if (this.showTime.getValue()) {
                     // FIX: сглаженное время + квантование до 0.1с, чтобы подпись не мигала
                     float var9f = (float)Math.round(var3.ticksSmooth / 2.0F) / 10.0F;
                     String var9 = String.format(Locale.ROOT, "%.1fs", var9f);
                     float var10 = 6.0F;
                     float var11 = FontRegistry.sf_regular.getWidth(var9, var10) + 6.0F;
                     float var12 = var5 - var11 / 2.0F;
                     float var13 = var6 + var8 / 2.0F + 2.0F;
                     DrawUtils.Shape.rect(var12, var13, var11, var10 + 3.0F, ColorUtils.getColor(0, 0, 0, 128), 3.0F);
                     FontRegistry.sf_regular
                             .draw(var9, var12 + 3.0F, var13 + 1.5F, var10, ColorUtils.getColor(255));
                  }

                  if (this.showImpactInfo.getValue() && var3.hitEntity != null) {
                     String var18 = "Попадание: " + var3.hitEntity.getName().getString();
                     float var19 = FontRegistry.sf_regular.getWidth(var18, 5.5F) + 6.0F;
                     float var20 = var6 + var8 / 2.0F + (this.showTime.getValue() ? 15.0F : 2.0F);
                     DrawUtils.Shape.rect(
                             var5 - var19 / 2.0F, var20, var19, 9.0F, ColorUtils.getColor(12, 12, 16, 150), 3.0F
                     );
                     FontRegistry.sf_regular
                             .draw(var18, var5 - var19 / 2.0F + 3.0F, var20 + 1.5F, 5.5F, ColorUtils.getColor(120, 255, 140));
                  }
               }
            }

            if (this.showHud.getValue()) {
               float var14 = 20.0F;

               for (Trajectories.AccountData var16 : this.renderStates) {
                  String var17 = var16.hitEntity == mc.player ? "В вас летит снаряд" : "Траектория активна";
                  FontRegistry.sf_regular
                          .drawCentered(var17, (float)mc.getWindow().getGuiScaledWidth() / 2.0F, var14, 7.0F, ColorUtils.getColor(255, 235, 120));
                  var14 += 10.0F;
               }
            }
         }
      }
   }

   private void updateSmoothedPredictions(float var1, float var2) {
      for (Trajectories.AccountData var4 : this.smoothed.values()) {
         var4.active = false;
      }

      if (this.fromHand.getValue()) {
         this.collectFromHand(var1, var2);
      }

      if (this.flying.getValue()) {
         this.collectFlying(var1, var2);
      }

      this.smoothed.entrySet().removeIf(var0 -> !var0.getValue().active);
      this.renderStates.clear();
      this.renderStates.addAll(this.smoothed.values());
   }

   private void pushRaw(int var1, Trajectories.MoluchClient var2, float var3, float var4) {
      if (var2 != null) {
         Trajectories.AccountData var5 = this.smoothed.get(var1);
         if (var5 == null) {
            var5 = Trajectories.AccountData.from(var2);
            this.smoothed.put(var1, var5);
         } else {
            var5.blendToward(var2, var3, var4);
         }

         var5.active = true;
      }
   }

   private void collectFromHand(float var1, float var2) {
      ItemStack var3 = mc.player.getMainHandItem();
      ItemStack var4 = mc.player.getOffhandItem();

      if (this.items.getValue("Жемчуг эндера")) {
         if (var3.is(Items.ENDER_PEARL)) {
            this.pushRaw(0, this.simulateThrow(var3, var1, 1.5, 0.03, false), var2, HAND_SMOOTH_SPEED);
         } else if (var4.is(Items.ENDER_PEARL)) {
            this.pushRaw(0, this.simulateThrow(var4, var1, 1.5, 0.03, true), var2, HAND_SMOOTH_SPEED);
         }
      }

      if (this.items.getValue("Зелья")) {
         if (var3.is(Items.SPLASH_POTION) || var3.is(Items.LINGERING_POTION)) {
            this.pushRaw(0, this.simulateThrow(var3, var1, 1.5, 0.05, false), var2, HAND_SMOOTH_SPEED);
         } else if (var4.is(Items.SPLASH_POTION) || var4.is(Items.LINGERING_POTION)) {
            this.pushRaw(0, this.simulateThrow(var4, var1, 1.5, 0.05, true), var2, HAND_SMOOTH_SPEED);
         }
      }

      if (this.items.getValue("Снежки")) {
         if (var3.is(Items.SNOWBALL)) {
            this.pushRaw(0, this.simulateThrow(var3, var1, 1.5, 0.03, false), var2, HAND_SMOOTH_SPEED);
         } else if (var4.is(Items.SNOWBALL)) {
            this.pushRaw(0, this.simulateThrow(var4, var1, 1.5, 0.03, true), var2, HAND_SMOOTH_SPEED);
         }
      }

      if (this.items.getValue("Стрелы")) {
         if (mc.player.isUsingItem() && mc.player.getUseItem().getItem() == Items.BOW) {
            float var8 = BowItem.getPowerForTime(mc.player.getTicksUsingItem());
            if (var8 >= 0.1F) {
               boolean var10 = mc.player.getUsedItemHand() == InteractionHand.OFF_HAND;
               this.pushRaw(0, this.simulateThrow(new ItemStack(Items.ARROW), var1, (double)var8 * 3.0, 0.05, var10), var2, HAND_SMOOTH_SPEED);
            }
         } else {
            ItemStack var5 = null;
            boolean var6 = false;
            if (var3.is(Items.CROSSBOW)) {
               var5 = var3;
            } else if (var4.is(Items.CROSSBOW)) {
               var5 = var4;
               var6 = true;
            }

            if (var5 != null && isCrossbowCharged(var5)) {
               this.pushRaw(0, this.simulateThrow(this.getCrossbowProjectile(var5), var1, 3.15, 0.05, var6), var2, HAND_SMOOTH_SPEED);
            }
         }
      }

      if (this.items.getValue("Трезубец") && mc.player.isUsingItem() && mc.player.getUseItem().getItem() == Items.TRIDENT) {
         int var9 = mc.player.getTicksUsingItem();
         if (var9 > 0) {
            float var11 = Math.min((float)var9 / 10.0F, 1.0F);
            if (var11 < 0.1F) {
               var11 = 0.1F;
            }

            boolean var7 = mc.player.getUsedItemHand() == InteractionHand.OFF_HAND;
            this.pushRaw(0, this.simulateThrow(new ItemStack(Items.TRIDENT), var1, 2.5 * (double)var11, 0.05, var7), var2, HAND_SMOOTH_SPEED);
         }
      }
   }

   private ItemStack getCrossbowProjectile(ItemStack var1) {
      ChargedProjectiles var2 = (ChargedProjectiles)var1.get(DataComponents.CHARGED_PROJECTILES);
      return var2 != null && !var2.isEmpty() ? var2.itemCopies().findFirst().orElse(new ItemStack(Items.ARROW)) : new ItemStack(Items.ARROW);
   }

   private void collectFlying(float var1, float var2) {
      for (Entity var4 : mc.level.entitiesForRendering()) {
         if (!(var4.getDeltaMovement().lengthSqr() < 4.0E-4)) {
            double var5;
            ItemStack var7;
            if (var4 instanceof ThrownEnderpearl) {
               if (!this.items.getValue("Жемчуг эндера")) {
                  continue;
               }

               var5 = 0.03;
               var7 = new ItemStack(Items.ENDER_PEARL);
            } else if (var4 instanceof ThrownTrident) {
               ThrownTrident var8 = (ThrownTrident)var4;
               if (!this.items.getValue("Трезубец") || var8.onGround() || var8.isNoPhysics()) {
                  continue;
               }

               var5 = 0.05;
               var7 = new ItemStack(Items.TRIDENT);
            } else if (!(var4 instanceof Arrow) && !(var4 instanceof AbstractArrow)) {
               if (var4 instanceof AbstractThrownPotion) {
                  AbstractThrownPotion var9 = (AbstractThrownPotion)var4;
                  if (!this.items.getValue("Зелья")) {
                     continue;
                  }

                  var5 = 0.05;
                  var7 = var9.getItem().copy();
               } else {
                  if (!(var4 instanceof Snowball) || !this.items.getValue("Снежки")) {
                     continue;
                  }

                  var5 = 0.03;
                  var7 = new ItemStack(Items.SNOWBALL);
               }
            } else {
               if (!this.items.getValue("Стрелы")) {
                  continue;
               }

               if (var4 instanceof Arrow) {
                  Arrow var10 = (Arrow)var4;
                  if (var10.onGround()) {
                     continue;
                  }
               }

               var5 = 0.05;
               var7 = new ItemStack(Items.ARROW);
            }

            Vec3 var12 = var4.getPosition(var1);
            Vec3 var13 = var4.getDeltaMovement();
            Entity var14 = var4 instanceof Projectile var11 ? var11.getOwner() : null;
            this.pushRaw(var4.getId(), this.simulate(var12, var13, var5, var4, var14, var7), var2, FLYING_SMOOTH_SPEED);
         }
      }
   }

   private Trajectories.MoluchClient simulateThrow(
           ItemStack var1, float var2, double var3, double var5, boolean var7
   ) {
      float var8 = mc.player.getViewYRot(var2);
      float var9 = mc.player.getViewXRot(var2);
      double var10 = (double)(
              -Mth.sin((double)(var8 * (float) (Math.PI / 180.0))) * Mth.cos((double)(var9 * (float) (Math.PI / 180.0)))
      );
      double var12 = (double)(-Mth.sin((double)(var9 * (float) (Math.PI / 180.0))));
      double var14 = (double)(
              Mth.cos((double)(var8 * (float) (Math.PI / 180.0))) * Mth.cos((double)(var9 * (float) (Math.PI / 180.0)))
      );
      Vec3 var16 = new Vec3(var10, var12, var14).normalize().scale(var3);
      Vec3 var17 = mc.player.getDeltaMovement();
      var16 = var16.add(var17.x, mc.player.onGround() ? 0.0 : var17.y, var17.z);
      Vec3 var18 = mc.player.getPosition(var2);
      double var19 = var18.y + (double)mc.player.getEyeHeight();
      Vec3 var21 = new Vec3(var18.x, var19, var18.z).add(new Vec3(var10, var12, var14).normalize().scale(0.2));
      Trajectories.MoluchClient var22 = this.simulate(var21, var16, var5, mc.player, mc.player, var1);
      if (var22 == null) {
         return null;
      } else {
         Vec3 var23 = new Vec3(var10, var12, var14).normalize();
         Vec3 var24 = Vec3.directionFromRotation(0.0F, var8 + 90.0F);
         if (var7) {
            var24 = var24.scale(-1.0);
         }

         Vec3 var25 = var24.scale(0.32).add(0.0, -0.18, 0.0).add(var23.scale(0.25));
         List var26 = var22.points;
         int var27 = Math.min(10, var26.size());

         for (int var28 = 0; var28 < var27; var28++) {
            float var29 = 1.0F - (float)var28 / (float)var27;
            var29 *= var29;
            var26.set(var28, ((Vec3)var26.get(var28)).add(var25.scale((double)var29)));
         }

         return var22;
      }
   }

   private Trajectories.MoluchClient simulate(
           Vec3 var1, Vec3 var2, double var3, Entity var5, Entity var6, ItemStack var7
   ) {
      ArrayList var8 = new ArrayList(128);
      var8.add(var1);
      double var9 = 0.25;
      double var11 = Math.pow(0.99, var9);
      double var13 = var3 * var9;

      for (int var15 = 0; var15 < 200; var15++) {
         for (int var16 = 0; var16 < 4; var16++) {
            Vec3 var17 = var1.add(var2.scale(var9));
            BlockHitResult var18 = mc.level.clip(new ClipContext(var1, var17, Block.COLLIDER, Fluid.NONE, var5));
            Vec3 var19 = var18.getType() == Type.BLOCK ? var18.getLocation() : var17;
            Entity var20 = null;
            Vec3 var21 = null;
            double var22 = Double.MAX_VALUE;
            AABB var24 = new AABB(var1, var19).inflate(0.25);

            for (Entity var26 : mc.level
                    .getEntities(var5, var24, var1x -> var1x instanceof LivingEntity && var1x.isAlive() && var1x != var6 && !var1x.isSpectator())) {
               Vec3 var27 = (Vec3)var26.getBoundingBox().inflate(0.25).clip(var1, var19).orElse(null);
               if (var27 != null) {
                  double var28 = var27.distanceToSqr(var1);
                  if (var28 < var22) {
                     var22 = var28;
                     var20 = var26;
                     var21 = var27;
                  }
               }
            }

            if (var20 != null) {
               var8.add(var21);
               return new Trajectories.MoluchClient(densify(var8), var21, var15 + 1, var20, var7);
            }

            if (var18.getType() == Type.BLOCK) {
               var8.add(var19);
               return new Trajectories.MoluchClient(densify(var8), var19, var15 + 1, null, var7);
            }

            var8.add(var17);
            var1 = var17;
            var2 = var2.scale(var11).subtract(0.0, var13, 0.0);
            if (var17.y < (double)(mc.level.getMinY() - 16)) {
               return null;
            }
         }
      }

      return null;
   }

   private static List<Vec3> densify(List<Vec3> var0) {
      if (var0.size() < 2) {
         return var0;
      } else {
         ArrayList var1 = new ArrayList(var0.size() * 2);
         var1.add((Vec3)var0.getFirst());

         for (int var2 = 0; var2 + 1 < var0.size(); var2++) {
            Vec3 var3 = (Vec3)var0.get(var2);
            Vec3 var4 = (Vec3)var0.get(var2 + 1);
            var1.add(var3.lerp(var4, 0.33));
            var1.add(var3.lerp(var4, 0.66));
            var1.add(var4);
         }

         return var1;
      }
   }

   private Trajectories.iiliilliliilliliilliliillilliililliililiililli buildRibbon(
           Trajectories.AccountData var1, Vec3 var2
   ) {
      List var3 = var1.points;
      int var4 = 0;

      while (var3.size() - var4 > 2 && ((Vec3)var3.get(var4)).distanceToSqr(var2) < 0.16) {
         var4++;
      }

      int var5 = var3.size() - var4;
      if (var5 < 2) {
         return null;
      } else {
         boolean var6 = var1.hitEntity instanceof LivingEntity;
         int var7 = var6 ? ColorUtils.getColor(64, 255, 64, 255) : ColorUtils.fade(1);
         Trajectories.iiliilliliilliliilliliillilliililliililiililli var8 = new Trajectories.iiliilliliilliliilliliillilliililliililiililli();
         var8.cr = channel(var7, 16);
         var8.cg = channel(var7, 8);
         var8.cb = channel(var7, 0);
         var8.rel = new Vec3[var5];
         var8.side = new Vec3[var5];
         var8.alpha = new float[var5];
         var8.halfW = new float[var5];
         double var9 = Math.tan(Math.toRadians((double)((Integer)mc.options.fov().get()).floatValue()) / 2.0);
         double var11 = 2.0 * var9 / (double)Math.max(1, mc.getWindow().getHeight());
         float var13 = this.lineWidth.getValue();

         for (int var14 = 0; var14 < var5; var14++) {
            var8.rel[var14] = ((Vec3)var3.get(var4 + var14)).subtract(var2);
         }

         double var20 = 0.0;
         Vec3 var16 = new Vec3(0.0, 1.0, 0.0);

         for (int var17 = 0; var17 < var5; var17++) {
            Vec3 var18 = var8.rel[Math.min(var17 + 1, var5 - 1)].subtract(var8.rel[Math.max(var17 - 1, 0)]);
            Vec3 var19 = var18.cross(var8.rel[var17]);
            if (var19.lengthSqr() < 1.0E-8) {
               var19 = var16;
            } else {
               var19 = var19.normalize();
            }

            var16 = var19;
            var8.side[var17] = var19;
            var8.halfW[var17] = (float)(0.5 * (double)var13 * var8.rel[var17].length() * var11);
            if (var17 > 0) {
               var20 += ((Vec3)var3.get(var4 + var17)).distanceTo((Vec3)var3.get(var4 + var17 - 1));
            }

            var8.alpha[var17] = (float)Mth.clamp((var20 - 0.1) / 0.55, 0.0, 1.0);
         }

         return var8;
      }
   }

   private static void emitRibbon(
           VertexConsumer var0, Matrix4f var1, Trajectories.iiliilliliilliliilliliillilliililliililiililli var2
   ) {
      int var3 = var2.rel.length;

      for (int var4 = 0; var4 < var3 - 1; var4++) {
         int var5 = (int)(var2.alpha[var4] * 255.0F);
         int var6 = (int)(var2.alpha[var4 + 1] * 255.0F);
         if (var5 > 0 || var6 > 0) {
            float var7 = (float)var4 / (float)(var3 - 1);
            float var8 = (float)(var4 + 1) / (float)(var3 - 1);
            int var9 = lighten(var2.cr, var7);
            int var10 = lighten(var2.cg, var7);
            int var11 = lighten(var2.cb, var7);
            int var12 = lighten(var2.cr, var8);
            int var13 = lighten(var2.cg, var8);
            int var14 = lighten(var2.cb, var8);
            Vec3 var15 = var2.rel[var4];
            Vec3 var16 = var2.rel[var4 + 1];
            Vec3 var17 = var2.side[var4].scale((double)var2.halfW[var4]);
            Vec3 var18 = var2.side[var4 + 1].scale((double)var2.halfW[var4 + 1]);
            Vec3 var19 = var17.scale(0.7);
            Vec3 var20 = var18.scale(0.7);
            vtx(var0, var1, var15.subtract(var19), var9, var10, var11, var5);
            vtx(var0, var1, var16.subtract(var20), var12, var13, var14, var6);
            vtx(var0, var1, var16.add(var20), var12, var13, var14, var6);
            vtx(var0, var1, var15.add(var19), var9, var10, var11, var5);
            vtx(var0, var1, var15.add(var19), var9, var10, var11, var5);
            vtx(var0, var1, var16.add(var20), var12, var13, var14, var6);
            vtx(var0, var1, var16.add(var18), var12, var13, var14, 0);
            vtx(var0, var1, var15.add(var17), var9, var10, var11, 0);
            vtx(var0, var1, var15.subtract(var19), var9, var10, var11, var5);
            vtx(var0, var1, var16.subtract(var20), var12, var13, var14, var6);
            vtx(var0, var1, var16.subtract(var18), var12, var13, var14, 0);
            vtx(var0, var1, var15.subtract(var17), var9, var10, var11, 0);
         }
      }
   }

   private static void emitGlowRibbon(
           VertexConsumer var0, Matrix4f var1, Trajectories.iiliilliliilliliilliliillilliililliililiililli var2
   ) {
      int var3 = var2.rel.length;

      for (int var4 = 0; var4 < var3 - 1; var4++) {
         int var5 = (int)(var2.alpha[var4] * 0.3F * 255.0F);
         int var6 = (int)(var2.alpha[var4 + 1] * 0.3F * 255.0F);
         if (var5 > 0 || var6 > 0) {
            Vec3 var7 = var2.rel[var4];
            Vec3 var8 = var2.rel[var4 + 1];
            Vec3 var9 = var2.side[var4].scale((double)(var2.halfW[var4] * 3.0F));
            Vec3 var10 = var2.side[var4 + 1].scale((double)(var2.halfW[var4 + 1] * 3.0F));
            vtx(var0, var1, var7, var2.cr, var2.cg, var2.cb, var5);
            vtx(var0, var1, var8, var2.cr, var2.cg, var2.cb, var6);
            vtx(var0, var1, var8.add(var10), var2.cr, var2.cg, var2.cb, 0);
            vtx(var0, var1, var7.add(var9), var2.cr, var2.cg, var2.cb, 0);
            vtx(var0, var1, var7, var2.cr, var2.cg, var2.cb, var5);
            vtx(var0, var1, var8, var2.cr, var2.cg, var2.cb, var6);
            vtx(var0, var1, var8.subtract(var10), var2.cr, var2.cg, var2.cb, 0);
            vtx(var0, var1, var7.subtract(var9), var2.cr, var2.cg, var2.cb, 0);
         }
      }
   }

   private static int lighten(int var0, float var1) {
      return var0 + (int)((float)(255 - var0) * 0.45F * var1);
   }

   private static void vtx(VertexConsumer var0, Matrix4f var1, Vec3 var2, int var3, int var4, int var5, int var6) {
      var0.addVertex(var1, (float)var2.x, (float)var2.y, (float)var2.z).setColor(var3, var4, var5, var6);
   }

   private void drawLandingMarkerFill(VertexConsumer var1, Matrix4f var2, Vec3 var3, Trajectories.AccountData var4) {
      float var5 = this.indicatorSize.getValue();
      if (!(var5 <= 0.01F)) {
         Vec3 var6 = var4.impact;
         boolean var7 = var4.hitEntity instanceof LivingEntity;
         int var8 = var7 ? ColorUtils.getColor(64, 255, 64, 160) : ColorUtils.multAlpha(ColorUtils.fade(1), 0.6F);
         int var9 = var7 ? ColorUtils.getColor(64, 255, 64, 40) : ColorUtils.multAlpha(ColorUtils.fade(1), 0.15F);
         float var10 = (float)(var6.x - var3.x);
         float var11 = (float)(var6.y - var3.y) + 0.02F;
         float var12 = (float)(var6.z - var3.z);
         int var13 = channel(var8, 16);
         int var14 = channel(var8, 8);
         int var15 = channel(var8, 0);
         int var16 = alphaOf(var8);
         int var17 = channel(var9, 16);
         int var18 = channel(var9, 8);
         int var19 = channel(var9, 0);
         int var20 = alphaOf(var9);

         for (int var21 = 0; var21 < 24; var21++) {
            double var22 = (Math.PI * 2) * (double)var21 / 24.0;
            double var24 = (Math.PI * 2) * (double)(var21 + 1) / 24.0;
            float var26 = var10 + (float)(Math.cos(var22) * (double)var5);
            float var27 = var12 + (float)(Math.sin(var22) * (double)var5);
            float var28 = var10 + (float)(Math.cos(var24) * (double)var5);
            float var29 = var12 + (float)(Math.sin(var24) * (double)var5);
            var1.addVertex(var2, var10, var11, var12).setColor(var13, var14, var15, var16);
            var1.addVertex(var2, var26, var11, var27).setColor(var17, var18, var19, var20);
            var1.addVertex(var2, var28, var11, var29).setColor(var17, var18, var19, var20);
            var1.addVertex(var2, var10, var11, var12).setColor(var13, var14, var15, var16);
         }
      }
   }

   private void drawLandingMarkerLines(VertexConsumer var1, Matrix4f var2, Vec3 var3, Trajectories.AccountData var4) {
      float var5 = this.indicatorSize.getValue();
      if (!(var5 <= 0.01F)) {
         Vec3 var6 = var4.impact;
         boolean var7 = var4.hitEntity instanceof LivingEntity;
         int var8 = var7 ? ColorUtils.getColor(64, 255, 64, 160) : ColorUtils.multAlpha(ColorUtils.fade(1), 0.6F);
         int var9 = var7 ? ColorUtils.getColor(64, 255, 64, 200) : ColorUtils.multAlpha(var8, 1.0F);
         float var10 = (float)(var6.x - var3.x);
         float var11 = (float)(var6.y - var3.y) + 0.02F;
         float var12 = (float)(var6.z - var3.z);
         int var13 = channel(var9, 16);
         int var14 = channel(var9, 8);
         int var15 = channel(var9, 0);
         int var16 = alphaOf(var9);
         float var17 = Math.max(0.15F, var5 * 0.35F);
         drawLine(var1, var2, var10 - var17, var11, var12, var10 + var17, var11, var12, var13, var14, var15, var16);
         drawLine(var1, var2, var10, var11, var12 - var17, var10, var11, var12 + var17, var13, var14, var15, var16);
      }
   }

   private static void drawLine(
           VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8, int var9, int var10, int var11
   ) {
      var0.addVertex(var1, var2, var3, var4).setColor(var8, var9, var10, var11);
      var0.addVertex(var1, var5, var6, var7).setColor(var8, var9, var10, var11);
   }

   private static int channel(int var0, int var1) {
      return var0 >> var1 & 0xFF;
   }

   private static int alphaOf(int var0) {
      int var1 = var0 >> 24 & 0xFF;
      return var1 == 0 ? 255 : var1;
   }

   private static boolean isCrossbowCharged(ItemStack var0) {
      ChargedProjectiles var1 = (ChargedProjectiles)var0.get(DataComponents.CHARGED_PROJECTILES);
      return var1 != null && !var1.isEmpty();
   }

   @Environment(EnvType.CLIENT)
   static final class iiliilliliilliliilliliillilliililliililiililli {
      Vec3[] rel;
      Vec3[] side;
      float[] alpha;
      float[] halfW;
      int cr;
      int cg;
      int cb;
   }

   @Environment(EnvType.CLIENT)
   static final class AccountData {
      // FIX: фиксированное число точек — путь больше не перепараметризуется
      private static final int SAMPLES = 64;
      // FIX: удержание цели, чтобы цвет/панель не мигали
      private static final long HIT_HOLD_MS = 220L;

      List<Vec3> points = new ArrayList<>();
      Vec3 impact = Vec3.ZERO;
      int ticks;
      float ticksSmooth;
      Entity hitEntity;
      private long hitEntityAt;
      ItemStack icon = ItemStack.EMPTY;
      boolean active;

      private AccountData() {
      }

      static Trajectories.AccountData from(Trajectories.MoluchClient var0) {
         Trajectories.AccountData var1 = new Trajectories.AccountData();
         var1.points = resample(var0.points, SAMPLES);
         var1.impact = var0.impact;
         var1.ticks = var0.ticks;
         var1.ticksSmooth = (float)var0.ticks;
         var1.hitEntity = var0.hitEntity;
         var1.hitEntityAt = System.currentTimeMillis();
         var1.icon = var0.icon.copy();
         return var1;
      }

      void blendToward(Trajectories.MoluchClient var1, float var2, float var3) {
         float var4 = 1.0F - (float)Math.exp((double)(-var2 * var3));
         if (this.impact.distanceToSqr(var1.impact) > 4096.0) {
            this.points = resample(var1.points, SAMPLES);
            this.impact = var1.impact;
            this.ticksSmooth = (float)var1.ticks;
         } else {
            this.impact = this.impact.lerp(var1.impact, (double)var4);
            // FIX: прилипание к цели, чтобы метка не дрожала на месте
            if (this.impact.distanceToSqr(var1.impact) < 4.0E-6) {
               this.impact = var1.impact;
            }

            this.blendPoints(var1.points, var4);
            this.ticksSmooth += ((float)var1.ticks - this.ticksSmooth) * var4;
         }

         this.ticks = var1.ticks;

         long var5 = System.currentTimeMillis();
         if (var1.hitEntity != null) {
            this.hitEntity = var1.hitEntity;
            this.hitEntityAt = var5;
         } else if (this.hitEntity != null
                 && (var5 - this.hitEntityAt > HIT_HOLD_MS || !this.hitEntity.isAlive() || this.hitEntity.isRemoved())) {
            this.hitEntity = null;
         }

         // FIX: копируем иконку только при смене предмета
         if (this.icon.getItem() != var1.icon.getItem()) {
            this.icon = var1.icon.copy();
         }
      }

      private void blendPoints(List<Vec3> var1, float var2) {
         if (var1.isEmpty()) {
            this.points.clear();
            return;
         }

         if (this.points.isEmpty()) {
            this.points = resample(var1, SAMPLES);
            return;
         }

         List<Vec3> var3 = resample(this.points, SAMPLES);
         List<Vec3> var4 = resample(var1, SAMPLES);
         ArrayList<Vec3> var5 = new ArrayList<>(SAMPLES);

         // FIX: одинаковый вес по всей длине — нет «волны» от головы к хвосту
         for (int var6 = 0; var6 < SAMPLES; var6++) {
            var5.add(var3.get(var6).lerp(var4.get(var6), (double)var2));
         }

         this.points = var5;
      }

      private static List<Vec3> resample(List<Vec3> var0, int var1) {
         if (var0.isEmpty()) {
            return new ArrayList<>();
         } else if (var0.size() != 1 && var1 > 1) {
            double var6 = 0.0;

            for (int var7 = 0; var7 + 1 < var0.size(); var7++) {
               var6 += ((Vec3)var0.get(var7)).distanceTo((Vec3)var0.get(var7 + 1));
            }

            ArrayList<Vec3> var8 = new ArrayList<>(var1);
            var8.add((Vec3)var0.getFirst());

            for (int var5 = 1; var5 < var1 - 1; var5++) {
               var8.add(sampleAtDistance(var0, var6 * (double)var5 / (double)(var1 - 1)));
            }

            var8.add((Vec3)var0.getLast());
            return var8;
         } else {
            ArrayList<Vec3> var2 = new ArrayList<>(var1);
            Vec3 var3 = (Vec3)var0.getFirst();

            for (int var4 = 0; var4 < var1; var4++) {
               var2.add(var3);
            }

            return var2;
         }
      }

      private static Vec3 sampleAtDistance(List<Vec3> var0, double var1) {
         double var3 = 0.0;

         for (int var5 = 0; var5 + 1 < var0.size(); var5++) {
            Vec3 var6 = (Vec3)var0.get(var5);
            Vec3 var7 = (Vec3)var0.get(var5 + 1);
            double var8 = var6.distanceTo(var7);
            if (var3 + var8 >= var1) {
               double var10 = var8 <= 1.0E-8 ? 0.0 : (var1 - var3) / var8;
               return var6.lerp(var7, var10);
            }

            var3 += var8;
         }

         return (Vec3)var0.getLast();
      }
   }

   @Environment(EnvType.CLIENT)
   public final class MoluchClient {
      final List<Vec3> points;
      private final Vec3 impact;
      private final int ticks;
      private final Entity hitEntity;
      private final ItemStack icon;

      MoluchClient(List<Vec3> var1, Vec3 var2, int var3, Entity var4, ItemStack var5) {
         this.points = var1;
         this.impact = var2;
         this.ticks = var3;
         this.hitEntity = var4;
         this.icon = var5;
      }
   }
}
