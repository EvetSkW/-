package ru.white.module.impl.render;

import ru.white.utils.render.StagedImmediateRenderer;
import ru.white.MoluchClient;
import ru.white.manager.event_impl.AttackTargetEvent;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.PacketEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.PositionRotation;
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
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.PulseTimer;
import ru.white.utils.math.RenderMathUtils;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@ModuleInfoAnnotation(
   name = "Particles",
   desc = "Кастомные частицы вокруг игрока",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class CustomParticles extends Module implements ModulePreview {
   public ButtonSetting previewButton = PreviewSettings.button(this);
   public BoolSetting onAttack = new BoolSetting(this, "При атаке", true);
   public FloatSetting onAtSizs = new FloatSetting(this, "Кол в атаке", 20.0F, 5.0F, 50.0F, 1.0F)
      .setVisible(() -> this.onAttack.getValue());
   public BoolSetting totem = new BoolSetting(this, "При тотеме", true);
   public FloatSetting onTtSizs = new FloatSetting(this, "Кол при тотеме", 75.0F, 20.0F, 150.0F, 1.0F)
      .setVisible(() -> this.totem.getValue());
   public BoolSetting perka = new BoolSetting(this, "При кидании", true);
   public FloatSetting onPerkSizs = new FloatSetting(this, "Кол при кидании", 3.0F, 1.0F, 8.0F, 1.0F)
      .setVisible(() -> this.perka.getValue());
   public BoolSetting worlds = new BoolSetting(this, "В мире", true);
   public FloatSetting onworldsSizs = new FloatSetting(this, "Кол в мире", 10.0F, 2.0F, 60.0F, 1.0F)
      .setVisible(() -> this.worlds.getValue());
   public BoolSetting move = new BoolSetting(this, "При движении", true);
   private final ModeSetting particleMode = new ModeSetting(
      this, "Тип частиц", "Client", "Circle", "Bloom", "Star", "Heart", "Snow", "Dollar", "Pumpkin"
   );
   private final FloatSetting size = new FloatSetting(this, "Размер", 0.5F, 0.0F, 1.0F, 0.1F);
   public BoolSetting glows = new BoolSetting(this, "Свечения", true);
   private final FloatSetting glowsiz = new FloatSetting(
         this, "Сила свечения", 0.5F, 0.0F, 1.0F, 0.1F
      )
      .setVisible(() -> this.glows.getValue());
   public BoolSetting rotations = new BoolSetting(this, "Ротация", true);
   private final PreviewSettings previewSettings = PreviewSettings.of(this, 4.0F, 0.0F, 2.0F);
   public final List<CustomParticles.MoluchClient> targetParticles = new ArrayList<>();
   public final List<CustomParticles.MoluchClient> totemParticles = new ArrayList<>();
   public final List<CustomParticles.MoluchClient> frameParticles = new ArrayList<>();
   public final List<CustomParticles.MoluchClient> worldParticles = new ArrayList<>();
   private long totemSpawnStartTime = 0L;
   private Entity totemTargetEntity = null;
   private int totemParticlesLeftToSpawn = 0;
   private int totalTotemParticlesToSpawn = 0;
   private long lastUpdateTime = System.nanoTime();
   private final StagedImmediateRenderer boxAllocator = new StagedImmediateRenderer(4096);
   private static final Map<CustomParticles.iiliilliliilliliilliliillilliililliililiililli, RenderType> RENDER_LAYER_CACHE = new ConcurrentHashMap<>();
   private static final RenderPipeline TEXTURED_QUADS_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.GUI_TEXTURED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "pipeline/world/textured_quads"))
         .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, PrimitiveTopology.QUADS)
         .withCull(false)
         .withDepthTestFunction(CompareOp.GREATER_THAN_OR_EQUAL)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   public static final Function<Identifier, RenderType> ROMB_ESP = Util.memoize(var0 -> {
      RenderSetup var1 = RenderSetup.builder(TEXTURED_QUADS_PIPELINE).withTexture("Sampler0", var0).sortOnUpload().createRenderSetup();
      return RenderType.create("wtex", var1);
   });
   private static final Vector3f REUSABLE_NORMAL = new Vector3f(0.0F, 0.0F, 1.0F);

   @Override
   public void toggle() {
      super.toggle();
      this.clear();
   }

   @PriorityAnnotation
   public void onEvent(EmptyBaseEvent var1) {
      this.clear();
   }

   private void spawnParticle(List<CustomParticles.MoluchClient> var1, Vec3 var2, Vec3 var3, boolean var4) {
      float var5 = 0.05F + this.size.getValue() * 0.2F;
      int var6 = ColorUtils.fade(var1.size() * 100);
      String var8 = this.particleMode.getValue();

      CustomParticles.iiliilliliilliliilliliillilliililliililiililli var7 = switch (var8) {
         case "Heart" -> CustomParticles.iiliilliliilliliilliliillilliililliililiililli.HEART;
         case "Star" -> CustomParticles.iiliilliliilliliilliliillilliililliililiililli.STAR;
         case "Snow" -> CustomParticles.iiliilliliilliliilliliillilliililliililiililli.SNOOW;
         case "Bloom" -> CustomParticles.iiliilliliilliliilliliillilliililliililiililli.BLOOM;
         case "Circle" -> CustomParticles.iiliilliliilliliilliliillilliililliililiililli.CIRCLE;
         case "Client" -> CustomParticles.iiliilliliilliliilliliillilliililliililiililli.STAR_NEW;
         case "Dollar" -> CustomParticles.iiliilliliilliliilliliillilliililliililiililli.DOLLAR;
         case "Pumpkin" -> CustomParticles.iiliilliliilliliilliliillilliililliililiililli.PUMPKIN;
         default -> CustomParticles.iiliilliliilliliilliliillilliililliililiililli.BLOOM;
      };
      var1.add(
         new CustomParticles.MoluchClient(
            var7,
            var2.add(0.0, (double)var5, 0.0),
            var3,
            var1.size(),
            (int)RenderMathUtils.step(RenderMathUtils.randomValue(0.0F, 360.0F), 15.0F),
            var6,
            var5,
            1.1F,
            var4,
            false
         )
      );
   }

   public void spawnParticleTotem(List<CustomParticles.MoluchClient> var1, Vec3 var2, Vec3 var3) {
      float var4 = 0.05F + this.size.getValue() * 0.2F;
      String var6 = this.particleMode.getValue();

      CustomParticles.iiliilliliilliliilliliillilliililliililiililli var5 = switch (var6) {
         case "Heart" -> CustomParticles.iiliilliliilliliilliliillilliililliililiililli.HEART;
         case "Star" -> CustomParticles.iiliilliliilliliilliliillilliililliililiililli.STAR;
         case "Snow" -> CustomParticles.iiliilliliilliliilliliillilliililliililiililli.SNOOW;
         case "Circle" -> CustomParticles.iiliilliliilliliilliliillilliililliililiililli.CIRCLE;
         case "Bloom" -> CustomParticles.iiliilliliilliliilliliillilliililliililiililli.BLOOM;
         case "Client" -> CustomParticles.iiliilliliilliliilliliillilliililliililiililli.STAR_NEW;
         case "Dollar" -> CustomParticles.iiliilliliilliliilliliillilliililliililiililli.DOLLAR;
         case "Pumpkin" -> CustomParticles.iiliilliliilliliilliliillilliililliililiililli.PUMPKIN;
         default -> CustomParticles.iiliilliliilliliilliliillilliililliililiililli.BLOOM;
      };
      int[] var8 = new int[]{
         ColorUtils.getColor(221, 218, 127),
         ColorUtils.getColor(127, 221, 144),
         ColorUtils.getColor(255, 215, 0),
         ColorUtils.getColor(50, 205, 50)
      };
      int var9 = var8[RenderMathUtils.randomInt(0, var8.length - 1)];
      var1.add(
         new CustomParticles.MoluchClient(
            var5,
            var2.add(0.0, (double)var4, 0.0),
            var3,
            var1.size(),
            (int)RenderMathUtils.step(RenderMathUtils.randomValue(0.0F, 360.0F), 15.0F),
            var9,
            var4,
            1.1F,
            false,
            true
         )
      );
   }

   @PriorityAnnotation
   public void onEvent(AttackTargetEvent var1) {
      if (this.onAttack.getValue()) {
         this.spawnAttackBurst(var1.getTarget());
      }
   }

   public void spawnAttackBurst(Entity var1) {
      if (var1 != null) {
         float var2 = 1.1F;

         for (int var3 = 0; (float)var3 < this.onAtSizs.getValue(); var3++) {
            this.spawnParticle(
               this.targetParticles,
               new Vec3(
                  var1.getX() + (double)RenderMathUtils.randomValue(-0.035F, 0.035F),
                  var1.getY() + (double)RenderMathUtils.randomValue(0.1F, var1.getBbHeight()),
                  var1.getZ() + (double)RenderMathUtils.randomValue(-0.035F, 0.035F)
               ),
               new Vec3(
                  (double)RenderMathUtils.randomValue(-var2 + 0.2F, var2 - 0.2F),
                  (double)RenderMathUtils.randomValue(-var2, var2 / 2.0F),
                  (double)RenderMathUtils.randomValue(-var2 + 0.2F, var2 - 0.2F)
               ),
               false
            );
         }
      }
   }

   public void spawnTotemBurst(Entity var1, int var2) {
      if (var1 != null) {
         for (int var3 = 0; var3 < var2; var3++) {
            double var4 = RenderMathUtils.randomValue(0.0, Math.PI * 2);
            double var6 = RenderMathUtils.randomValue(2.5, 4.0) * 0.1F;
            this.spawnParticleTotem(
               this.totemParticles,
               new Vec3(
                  var1.getX() + RenderMathUtils.randomValue(-0.2, 0.2),
                  var1.getY() + (double)RenderMathUtils.randomValue(0.1F, var1.getBbHeight()),
                  var1.getZ() + RenderMathUtils.randomValue(-0.2, 0.2)
               ),
               new Vec3(Math.cos(var4) * var6, RenderMathUtils.randomValue(0.0, (double)(var1.getBbHeight() / 4.0F)), Math.sin(var4) * var6)
            );
         }
      }
   }

   public void spawnThrowBurst(Entity var1) {
      if (var1 != null) {
         Vec3 var2 = var1.position().add(0.0, (double)(var1.getBbHeight() * 0.6F), 0.0);

         for (int var3 = 0; (float)var3 < this.onPerkSizs.getValue() * 8.0F; var3++) {
            this.spawnParticle(
               this.frameParticles,
               var2.add(RenderMathUtils.randomValue(-0.1, 0.1), RenderMathUtils.randomValue(-0.1, 0.1), RenderMathUtils.randomValue(-0.1, 0.1)),
               new Vec3(RenderMathUtils.randomValue(-0.15, 0.15), RenderMathUtils.randomValue(-0.15, 0.15), RenderMathUtils.randomValue(-0.15, 0.15)),
               true
            );
         }
      }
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
      RemotePlayer var2 = var1.dummy();
      if (var2 != null) {
         ArrayList<Runnable> var3 = new ArrayList<Runnable>();
         if (this.onAttack.getValue()) {
            var3.add(() -> this.spawnAttackBurst(var2));
         }

         if (this.totem.getValue()) {
            var3.add(() -> this.spawnTotemBurst(var2, this.onTtSizs.getValue().intValue()));
         }

         if (this.perka.getValue()) {
            var3.add(() -> this.spawnThrowBurst(var2));
         }

         if (var3.isEmpty()) {
            var3.add(() -> this.spawnAttackBurst(var2));
         }

         ((Runnable)var3.get(Math.floorMod(var1.phase(), var3.size()))).run();
      }
   }

   @Override
   public void previewStop() {
      this.clear();
   }

   @PriorityAnnotation
   public void onPacket(PacketEvent var1) {
      if (var1.getPacket() instanceof ClientboundEntityEventPacket var2) {
         if (var2.getEventId() == 35) {
            Entity var4 = var2.getEntity(mc.level);
            if (var4 == null) {
               return;
            }

            if (this.totem.getValue()) {
               this.totemTargetEntity = var4;
               this.totalTotemParticlesToSpawn = this.onTtSizs.getValue().intValue();
               this.totemParticlesLeftToSpawn = this.totalTotemParticlesToSpawn;
               this.totemSpawnStartTime = System.currentTimeMillis();
            }
         }
      }
   }

   @PriorityAnnotation
   public void onEvent(CooldownTickEvent var1) {
      LocalPlayer var2 = mc.player;
      if (var2 != null && mc.level != null) {
         if (this.perka.getValue()) {
            for (Entity var4 : mc.level.entitiesForRendering()) {
               if ((var4 instanceof ThrownEnderpearl || var4 instanceof Arrow || var4 instanceof ThrownTrident)
                  && (!(var4 instanceof ThrownTrident var5) || !var5.onGround())) {
                  boolean var8 = var4.xOld != var4.getX() || var4.yOld != var4.getY() || var4.zOld != var4.getZ();
                  if (var8) {
                     Vec3 var6 = var4.position();

                     for (int var7 = 0; (float)var7 < this.onPerkSizs.getValue(); var7++) {
                        this.spawnParticle(
                           this.frameParticles,
                           new Vec3(
                              var6.x + Mth.nextDouble(RandomSource.create(), -0.1, 0.1),
                              var6.y + Mth.nextDouble(RandomSource.create(), -0.1, 0.1),
                              var6.z + Mth.nextDouble(RandomSource.create(), -0.1, 0.1)
                           ),
                           new Vec3(
                              Mth.nextDouble(RandomSource.create(), -0.15, 0.15),
                              Mth.nextDouble(RandomSource.create(), -0.15, 0.15),
                              Mth.nextDouble(RandomSource.create(), -0.15, 0.15)
                           ),
                           true
                        );
                     }
                  }
               }
            }
         }
      }
   }

   @PriorityAnnotation
   public void onEvent(PositionRotation var1) {
      if (this.move.getValue() && this.hasPlayerMoved()) {
         this.spawnParticle(
            this.frameParticles,
            new Vec3(
               mc.player.getX() + RenderMathUtils.randomValue(-0.1, 0.1),
               mc.player.getY() + (double)RenderMathUtils.randomValue(0.0F, mc.player.getBbHeight()),
               mc.player.getZ() + RenderMathUtils.randomValue(-0.1, 0.1)
            ),
            new Vec3(RenderMathUtils.randomValue(-0.3, 0.3), RenderMathUtils.randomValue(-0.03, 0.3), RenderMathUtils.randomValue(-0.3, 0.3)),
            true
         );
      }

      if (this.worlds.getValue()) {
         if (mc.level == null || mc.player == null) {
            return;
         }

         byte var2 = 24;

         for (int var3 = 0; (float)var3 < this.onworldsSizs.getValue(); var3++) {
            Vec3 var4 = mc.player
               .position()
               .add(
                  (double)RenderMathUtils.randomValue((float)(-var2), (float)var2), 0.0, (double)RenderMathUtils.randomValue((float)(-var2), (float)var2)
               );
            BlockPos var5 = mc.level.getHeightmapPos(Types.MOTION_BLOCKING, BlockPos.containing(var4));
            double var6 = (double)((float)var5.getX() + RenderMathUtils.randomValue(-3.0F, 3.0F));
            double var8 = (double)((float)var5.getZ() + RenderMathUtils.randomValue(-3.0F, 3.0F));
            double var10 = mc.player.getY() + (double)RenderMathUtils.randomValue(mc.player.getBbHeight(), (float)var2);
            Vec3 var12 = new Vec3(var6, var10, var8);

            while (!mc.level.isEmptyBlock(BlockPos.containing(var12)) && var12.y < (double)mc.level.getMaxY()) {
               var12 = var12.add(0.0, 1.0, 0.0);
            }

            this.spawnParticle(
               this.worldParticles,
               var12,
               new Vec3(
                  mc.player.getDeltaMovement().x + (double)RenderMathUtils.randomValue(-0.6F, 0.6F),
                  RenderMathUtils.randomValue(-0.01, 0.44),
                  mc.player.getDeltaMovement().z + (double)RenderMathUtils.randomValue(-0.6F, 0.6F)
               ),
               true
            );
         }
      }

      if (this.totemParticlesLeftToSpawn > 0 && this.totemTargetEntity != null) {
         if (!this.totemTargetEntity.isAlive() && mc.level.getEntity(this.totemTargetEntity.getId()) == null) {
            this.totemParticlesLeftToSpawn = 0;
            this.totemTargetEntity = null;
         } else {
            long var20 = System.currentTimeMillis() - this.totemSpawnStartTime;
            long var21 = 1500L;
            if (var20 < var21) {
               int var22 = (int)((double)var20 / (double)var21 * (double)this.totalTotemParticlesToSpawn);
               int var7 = this.totalTotemParticlesToSpawn - this.totemParticlesLeftToSpawn;
               int var25 = var22 - var7;
               if (var25 > this.totemParticlesLeftToSpawn) {
                  var25 = this.totemParticlesLeftToSpawn;
               }

               for (int var9 = 0; var9 < var25; var9++) {
                  double var27 = RenderMathUtils.randomValue(0.0, Math.PI * 2);
                  double var28 = RenderMathUtils.randomValue(2.5, 4.0) * 0.1F;
                  double var14 = Math.cos(var27) * var28;
                  double var16 = Math.sin(var27) * var28;
                  double var18 = RenderMathUtils.randomValue(0.0, (double)(this.totemTargetEntity.getBbHeight() / 4.0F));
                  this.spawnParticleTotem(
                     this.totemParticles,
                     new Vec3(
                        this.totemTargetEntity.getX() + RenderMathUtils.randomValue(-0.2, 0.2),
                        this.totemTargetEntity.getY() + (double)RenderMathUtils.randomValue(0.1F, this.totemTargetEntity.getBbHeight()),
                        this.totemTargetEntity.getZ() + RenderMathUtils.randomValue(-0.2, 0.2)
                     ),
                     new Vec3(var14, var18, var16)
                  );
                  this.totemParticlesLeftToSpawn--;
               }
            } else {
               for (int var23 = 0; var23 < this.totemParticlesLeftToSpawn; var23++) {
                  double var24 = RenderMathUtils.randomValue(0.0, Math.PI * 2);
                  double var26 = RenderMathUtils.randomValue(2.5, 4.0) * 0.1F;
                  double var11 = Math.cos(var24) * var26;
                  double var13 = Math.sin(var24) * var26;
                  double var15 = RenderMathUtils.randomValue(0.0, (double)(this.totemTargetEntity.getBbHeight() / 4.0F));
                  this.spawnParticleTotem(
                     this.totemParticles,
                     new Vec3(
                        this.totemTargetEntity.getX() + RenderMathUtils.randomValue(-0.2, 0.2),
                        this.totemTargetEntity.getY() + (double)RenderMathUtils.randomValue(0.1F, this.totemTargetEntity.getBbHeight()),
                        this.totemTargetEntity.getZ() + RenderMathUtils.randomValue(-0.2, 0.2)
                     ),
                     new Vec3(var11, var15, var13)
                  );
               }

               this.totemParticlesLeftToSpawn = 0;
               this.totemTargetEntity = null;
            }
         }
      }

      this.removeExpiredParticles(this.frameParticles, 3000L);
      this.removeExpiredParticles(this.totemParticles, 3500L);
      this.removeExpiredParticles(this.worldParticles, 3500L);
      this.removeExpiredParticles(this.targetParticles, 6000L);
   }

   private boolean hasPlayerMoved() {
      return mc.player.xOld != mc.player.getX()
         || mc.player.yOld != mc.player.getY()
         || mc.player.zOld != mc.player.getZ();
   }

   private void removeExpiredParticles(List<CustomParticles.MoluchClient> var1, long var2) {
      var1.removeIf(var2x -> var2x.time().finished((double)var2));
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      this.boxAllocator.clear();
   }

   @PriorityAnnotation
   public void onEvent(WorldRenderEvent var1) {
      PoseStack var2 = var1.getMatrixStack();
      long var3 = System.nanoTime();
      double var5 = (double)(var3 - this.lastUpdateTime) / 1.0E9;
      this.lastUpdateTime = var3;
      var2.pushPose();
      StagedImmediateRenderer var7 = this.boxAllocator;
      if (this.glows.getValue()) {
         this.renderParticlesGlow(var2, var7, this.targetParticles, 2000L, 2500L, var5);
         this.renderParticlesGlow(var2, var7, this.totemParticles, 1000L, 1500L, var5);
         this.renderParticlesGlow(var2, var7, this.worldParticles, 1000L, 1500L, var5);
         this.renderParticlesGlow(var2, var7, this.frameParticles, 750L, 1000L, var5);
      }

      this.renderParticles(var2, var7, this.targetParticles, 2000L, 2500L, var5);
      this.renderParticles(var2, var7, this.totemParticles, 1000L, 1500L, var5);
      this.renderParticles(var2, var7, this.worldParticles, 1000L, 1500L, var5);
      this.renderParticles(var2, var7, this.frameParticles, 750L, 1000L, var5);
      var7.endBatch();
      var2.popPose();
   }

   private void renderParticles(
      PoseStack var1,
      StagedImmediateRenderer var2,
      List<CustomParticles.MoluchClient> var3,
      long var4,
      long var6,
      double var8
   ) {
      if (!var3.isEmpty()) {
         var1.pushPose();

         for (CustomParticles.MoluchClient var11 : var3) {
            var11.update(var8);
            boolean var12 = !var11.time().finished((double)var4);
            boolean var13 = var11.time().finished((double)var6);
            if (var12) {
               var11.animation().run(1.0, 0.5, EasingFunctions.LINEAR, true);
            } else if (var13) {
               var11.animation().run(0.0, 2.0, EasingFunctions.LINEAR, true);
            }

            if (var11.animation.isAlive()) {
               var11.animation.update();
            }

            float var14 = var11.animation.get();
            int var15 = (int)(var14 * 255.0F);
            if (var15 > 0) {
               int var16 = ColorUtils.replAlpha(var11.color(), var15);
               Vec3 var17 = var11.position();
               this.renderParticle(
                  var1, var2, var11, (float)var17.x, (float)var17.y, (float)var17.z, var11.size * var14, var16, var15
               );
            }
         }

         var1.popPose();
      }
   }

   private void renderParticle(
      PoseStack var1,
      StagedImmediateRenderer var2,
      CustomParticles.MoluchClient var3,
      float var4,
      float var5,
      float var6,
      float var7,
      int var8,
      int var9
   ) {
      var1.pushPose();
      setupOrientationMatrix(var1, var4, var5, var6);
      var1.rotate(mc.gameRenderer.mainCamera().rotation());
      if (this.rotations.getValue()) {
         var1.rotate(Axis.ZP.rotationDegrees(var3.rotate()));
      }

      Pose var10 = var1.last();
      Matrix4f var11 = var10.pose();
      Matrix3f var12 = var10.normal();
      VertexConsumer var13 = var2.getBuffer(ROMB_ESP.apply(var3.type().texture()));
      this.drawTexturedQuad(var13, var11, var12, -var7, -var7, var7 * 2.0F, var7 * 2.0F, var8, var9);
      if (var3.type == CustomParticles.iiliilliliilliliilliliillilliililliililiililli.BLOOM && this.glows.getValue()) {
         this.drawTexturedQuad(var13, var11, var12, -var7 / 2.0F, -var7 / 2.0F, var7, var7, var8, var9);
      }

      var1.popPose();
   }

   private void renderParticlesGlow(
      PoseStack var1,
      StagedImmediateRenderer var2,
      List<CustomParticles.MoluchClient> var3,
      long var4,
      long var6,
      double var8
   ) {
      if (!var3.isEmpty()) {
         var1.pushPose();

         for (CustomParticles.MoluchClient var11 : var3) {
            float var12 = var11.animation.get();
            int var13 = (int)(var12 * 255.0F * this.glowsiz.getValue());
            if (var13 > 0) {
               int var14 = ColorUtils.replAlpha(var11.color(), var13);
               Vec3 var15 = var11.position();
               this.renderParticle2(
                  var1, var2, var11, (float)var15.x, (float)var15.y, (float)var15.z, var11.size * var12, var14, var13
               );
            }
         }

         var1.popPose();
      }
   }

   private void renderParticle2(
      PoseStack var1,
      StagedImmediateRenderer var2,
      CustomParticles.MoluchClient var3,
      float var4,
      float var5,
      float var6,
      float var7,
      int var8,
      int var9
   ) {
      var1.pushPose();
      setupOrientationMatrix(var1, var4, var5, var6);
      var1.rotate(mc.gameRenderer.mainCamera().rotation());
      if (this.rotations.getValue()) {
         var1.rotate(Axis.ZP.rotationDegrees(var3.rotate()));
      }

      Pose var10 = var1.last();
      Matrix4f var11 = var10.pose();
      Matrix3f var12 = var10.normal();
      VertexConsumer var13 = var2.getBuffer(
         ROMB_ESP.apply(CustomParticles.iiliilliliilliliilliliillilliililliililiililli.BLOOM.texture)
      );
      this.drawTexturedQuad(var13, var11, var12, -var7 * 3.0F, -var7 * 3.0F, var7 * 6.0F, var7 * 6.0F, var8, var9);
      var1.popPose();
   }

   private void drawTexturedQuad(VertexConsumer var1, Matrix4f var2, Matrix3f var3, float var4, float var5, float var6, float var7, int var8, int var9) {
      int var10 = var8 >> 16 & 0xFF;
      int var11 = var8 >> 8 & 0xFF;
      int var12 = var8 & 0xFF;
      REUSABLE_NORMAL.set(0.0F, 0.0F, 1.0F);
      var3.transform(REUSABLE_NORMAL);
      REUSABLE_NORMAL.normalize();
      float var15 = var4 + var6;
      float var16 = var5 + var7;
      var1.addVertex(var2, var4, var5, 0.0F)
         .setColor(var10, var11, var12, var9)
         .setUv(0.0F, 1.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(REUSABLE_NORMAL.x, REUSABLE_NORMAL.y, REUSABLE_NORMAL.z);
      var1.addVertex(var2, var15, var5, 0.0F)
         .setColor(var10, var11, var12, var9)
         .setUv(1.0F, 1.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(REUSABLE_NORMAL.x, REUSABLE_NORMAL.y, REUSABLE_NORMAL.z);
      var1.addVertex(var2, var15, var16, 0.0F)
         .setColor(var10, var11, var12, var9)
         .setUv(1.0F, 0.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(REUSABLE_NORMAL.x, REUSABLE_NORMAL.y, REUSABLE_NORMAL.z);
      var1.addVertex(var2, var4, var16, 0.0F)
         .setColor(var10, var11, var12, var9)
         .setUv(0.0F, 0.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(REUSABLE_NORMAL.x, REUSABLE_NORMAL.y, REUSABLE_NORMAL.z);
   }

   public static void setupOrientationMatrix(PoseStack var0, float var1, float var2, float var3) {
      setupOrientationMatrix(var0, (double)var1, (double)var2, (double)var3);
   }

   public static void setupOrientationMatrix(PoseStack var0, double var1, double var3, double var5) {
      Vec3 var7 = mc.getEntityRenderDispatcher().camera.position();
      var0.translate(var1 - var7.x, var3 - var7.y, var5 - var7.z);
   }

   private void clear() {
      this.targetParticles.clear();
      this.frameParticles.clear();
      this.totemParticles.clear();
      this.worldParticles.clear();
      this.totemParticlesLeftToSpawn = 0;
      this.totalTotemParticlesToSpawn = 0;
      this.totemTargetEntity = null;
      this.totemSpawnStartTime = 0L;
   }

   public static boolean isBlockSolid(double var0, double var2, double var4) {
      if (mc.level == null) {
         return false;
      } else {
         BlockPos var6 = BlockPos.containing(var0, var2, var4);
         return mc.level.getBlockState(var6).isCollisionShapeFullBlock(mc.level, var6);
      }
   }

   @Environment(EnvType.CLIENT)
   public static enum iiliilliliilliliilliliillilliililliililiililli {
      HEART("heart", true),
      STAR("star", true),
      BLOOM("glow", true),
      CIRCLE("circle", true),
      STAR_NEW("client", true),
      SNOOW("snowflake", true),
      DOLLAR("dollar", true),
      PUMPKIN("pumpkin", true);

      final Identifier texture;
      private final boolean rotatable;

      private iiliilliliilliliilliliillilliililliililiililli(String var3, boolean var4) {
         this.texture = Identifier.fromNamespaceAndPath("client", "textures/particles/" + var3 + ".png");
         this.rotatable = var4;
      }

            public Identifier texture() {
         return this.texture;
      }

            public boolean rotatable() {
         return this.rotatable;
      }
   }

   @Environment(EnvType.CLIENT)
   public static class MoluchClient {
      final CustomParticles.iiliilliliilliliilliliillilliililliililiililli type;
      private Vec3 position;
      private Vec3 velocity;
      private final int index;
      private final int color;
      final float size;
      private static final double BASE_VELOCITY = 0.05;
      private final double speedMultiplier;
      private final boolean isWorldParticle;
      private final boolean isTotem;
      private final PulseTimer time = new PulseTimer();
      final Animator animation = new Animator();
      private float rotate = 0.0F;

      public MoluchClient(
         CustomParticles.iiliilliliilliliilliliillilliililliililiililli var1,
         Vec3 var2,
         Vec3 var3,
         int var4,
         int var5,
         int var6,
         float var7,
         double var8,
         boolean var10,
         boolean var11
      ) {
         this.type = var1;
         this.position = var2;
         this.velocity = var11 ? var3.scale(0.08) : var3.scale(0.05);
         this.index = var4;
         this.color = var6;
         this.rotate = (float)var5;
         this.size = var7;
         this.speedMultiplier = var8;
         this.isWorldParticle = var10;
         this.isTotem = var11;
         this.time.reset();
      }

      public void update(double var1) {
         double var3 = var1 * 120.0;
         if (!(var3 <= 0.0)) {
            double var5 = 0.85;
            double var7 = this.isWorldParticle ? 1.0E-4 : 5.0E-4;
            double var9 = this.position.x + this.velocity.x * var3;
            double var11 = this.position.y + this.velocity.y * var3;
            double var13 = this.position.z + this.velocity.z * var3;
            if (CustomParticles.isBlockSolid(var9, this.position.y, this.position.z)) {
               this.velocity = new Vec3(-this.velocity.x * var5, this.velocity.y, this.velocity.z);
            } else {
               this.position = new Vec3(var9, this.position.y, this.position.z);
            }

            if (CustomParticles.isBlockSolid(this.position.x, var11, this.position.z)) {
               this.velocity = new Vec3(this.velocity.x, -this.velocity.y * var5, this.velocity.z);
            } else {
               this.position = new Vec3(this.position.x, var11, this.position.z);
            }

            if (CustomParticles.isBlockSolid(this.position.x, this.position.y, var13)) {
               this.velocity = new Vec3(this.velocity.x, this.velocity.y, -this.velocity.z * var5);
            } else {
               this.position = new Vec3(this.position.x, this.position.y, var13);
            }

            this.velocity = this.velocity.subtract(0.0, var7 * var3, 0.0);
            this.rotate = (float)((double)this.rotate + 2.0 * var3);
         }
      }

            public CustomParticles.iiliilliliilliliilliliillilliililliililiililli type() {
         return this.type;
      }

            public Vec3 position() {
         return this.position;
      }

            public Vec3 velocity() {
         return this.velocity;
      }

            public int index() {
         return this.index;
      }

            public int color() {
         return this.color;
      }

            public float size() {
         return this.size;
      }

            public double speedMultiplier() {
         return this.speedMultiplier;
      }

            public boolean isWorldParticle() {
         return this.isWorldParticle;
      }

            public boolean isTotem() {
         return this.isTotem;
      }

            public PulseTimer time() {
         return this.time;
      }

            public Animator animation() {
         return this.animation;
      }

            public float rotate() {
         return this.rotate;
      }
   }
}

