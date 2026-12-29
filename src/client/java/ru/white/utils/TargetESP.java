package ru.white.utils;

import ru.white.utils.render.StagedImmediateRenderer;
import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.RotationState;
import ru.white.module.impl.combat.AimAssistModule;
import ru.white.module.impl.combat.AttackAura;
import ru.white.module.impl.combat.LegitAuraModule;
import ru.white.module.impl.combat.TriggerBot;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.aura.GcdHelper;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.player.MovementStrafe;
import ru.white.utils.player.MovementUtils;
import ru.white.utils.player.ServerInfoTracker;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.math.Axis;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public class TargetESP extends HudScreenAccessor {
   public static TargetESP.iiliilliliilliliilliliillilliililliililiililli currentTask = TargetESP.iiliilliliilliliilliliillilliililliililiililli.IDLE;
   public static float currentYawSpeed;
   public static float currentPitchSpeed;
   public static float currentYawReturnSpeed;
   public static float currentPitchReturnSpeed;
   public static int currentPriority;
   public static int currentTimeout;
   public static int idleTicks;
   public static RotationState targetRotation;
   private final StagedImmediateRenderer boxAllocator = new StagedImmediateRenderer(262144);
   private float animationNurik = 0.0F;
   private long currentTimeSpirits = 0L;
   public LivingEntity target = null;
   public Animator alpha = new Animator();
   public Animator alpha_2 = new Animator();
   public static final RenderPipeline ROMB_ESP_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation("pipeline/wtex")
         .withVertexShader("core/position_tex_color")
         .withFragmentShader("core/position_tex_color")
         .withSampler("Sampler0")
         .withBlend(BlendFunction.LIGHTNING)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withCull(false)
         .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, PrimitiveTopology.QUADS)
         .build()
   );
   public static final Function<Identifier, RenderType> ROMB_ESP = Util.memoize(var0 -> {
      RenderSetup var1 = RenderSetup.builder(ROMB_ESP_PIPELINE).withTexture("Sampler0", var0).sortOnUpload().createRenderSetup();
      return RenderType.create("wtex", var1);
   });
   private static final RenderPipeline RING_FILL_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "ring_esp_fill"))
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.QUADS)
         .withCull(false)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final RenderPipeline RING_LINE_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "ring_esp_line"))
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.DEBUG_LINES)
         .withCull(false)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final RenderType RING_FILL_LAYER = RenderType.create(
      "ring_esp_fill", RenderSetup.builder(RING_FILL_PIPELINE).createRenderSetup()
   );
   private static final RenderType RING_LINE_LAYER = RenderType.create(
      "ring_esp_line", RenderSetup.builder(RING_LINE_PIPELINE).createRenderSetup()
   );
   private final TargetESP.MoluchClient[] jitterPresets = new TargetESP.MoluchClient[]{
      new TargetESP.MoluchClient() {
         @Override
         public float getYaw(long var1) {
            return (float)((Math.sin((double)var1 / 80.0) + Math.cos((double)var1 / 35.0) * 0.35) * 13.0);
         }

         @Override
         public float getPitch(long var1) {
            return (float)((Math.cos((double)var1 / 95.0) + Math.sin((double)var1 / 42.0) * 0.4) * 11.0);
         }
      }, new TargetESP.MoluchClient() {
         @Override
         public float getYaw(long var1) {
            return (float)(Math.sin((double)var1 / 55.0 + Math.sin((double)var1 / 350.0)) * 15.0);
         }

         @Override
         public float getPitch(long var1) {
            return (float)(Math.cos((double)var1 / 65.0 + Math.cos((double)var1 / 280.0)) * 14.0);
         }
      }, new TargetESP.MoluchClient() {
         @Override
         public float getYaw(long var1) {
            return (float)((Math.cos((double)var1 / 42.0) * 0.7 + Math.sin((double)var1 / 120.0)) * 17.0);
         }

         @Override
         public float getPitch(long var1) {
            return (float)((Math.sin((double)var1 / 58.0) * 0.5 + Math.cos((double)var1 / 140.0)) * 12.0);
         }
      }, new TargetESP.MoluchClient() {
         @Override
         public float getYaw(long var1) {
            return (float)(Math.sin((double)var1 / 25.0) * (9.0 + Math.sin((double)var1 / 300.0) * 4.0));
         }

         @Override
         public float getPitch(long var1) {
            return (float)(Math.cos((double)var1 / 48.0) * (13.0 + Math.cos((double)var1 / 250.0) * 3.0));
         }
      }, new TargetESP.MoluchClient() {
         @Override
         public float getYaw(long var1) {
            return (float)((Math.sin((double)var1 / 70.0) + Math.sin((double)var1 / 17.0) * 0.25) * 16.0);
         }

         @Override
         public float getPitch(long var1) {
            return (float)((Math.cos((double)var1 / 90.0) + Math.cos((double)var1 / 23.0) * 0.2) * 13.0);
         }
      }, new TargetESP.MoluchClient() {
         @Override
         public float getYaw(long var1) {
            return (float)((Math.cos((double)var1 / 110.0) * 0.8 + Math.sin((double)var1 / 38.0) * 0.6) * 12.0);
         }

         @Override
         public float getPitch(long var1) {
            return (float)((Math.sin((double)var1 / 100.0) * 0.7 + Math.cos((double)var1 / 29.0) * 0.4) * 15.0);
         }
      }, new TargetESP.MoluchClient() {
         @Override
         public float getYaw(long var1) {
            return (float)(Math.sin((double)var1 / 170.0 + 1.2) * 21.0);
         }

         @Override
         public float getPitch(long var1) {
            return (float)((Math.cos((double)var1 / 52.0) + Math.sin((double)var1 / 240.0)) * 10.0);
         }
      }, new TargetESP.MoluchClient() {
         @Override
         public float getYaw(long var1) {
            return (float)((Math.cos((double)var1 / 36.0) * 0.45 + Math.sin((double)var1 / 145.0)) * 18.0);
         }

         @Override
         public float getPitch(long var1) {
            return (float)((Math.sin((double)var1 / 44.0) * 0.35 + Math.cos((double)var1 / 180.0)) * 14.0);
         }
      }, new TargetESP.MoluchClient() {
         @Override
         public float getYaw(long var1) {
            return (float)(Math.sin((double)var1 / 60.0 + Math.cos((double)var1 / 180.0)) * 14.0);
         }

         @Override
         public float getPitch(long var1) {
            return (float)(Math.cos((double)var1 / 73.0 + Math.sin((double)var1 / 210.0)) * 17.0);
         }
      }, new TargetESP.MoluchClient() {
         @Override
         public float getYaw(long var1) {
            return (float)((Math.sin((double)var1 / 48.0) * 0.9 + Math.cos((double)var1 / 140.0) * 0.5) * 15.0);
         }

         @Override
         public float getPitch(long var1) {
            return (float)((Math.cos((double)var1 / 84.0) * 0.8 + Math.sin((double)var1 / 32.0) * 0.3) * 12.0);
         }
      }
   };
   private final TargetESP.AccountData[] speedPresets = new TargetESP.AccountData[]{
      new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 40.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 12.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 55.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 15.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 30.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 10.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 48.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 18.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 60.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 14.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 35.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 16.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 50.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 13.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 44.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 17.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 58.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 11.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 32.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 19.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 46.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 12.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 53.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 15.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 37.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 18.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 42.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 13.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 57.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 16.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 34.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 11.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 49.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 20.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 62.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 14.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 39.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 17.0F;
         }
      }, new TargetESP.AccountData() {
         @Override
         public float getYawSpeed() {
            return 52.0F;
         }

         @Override
         public float getPitchSpeed() {
            return 12.0F;
         }
      }
   };
   private float currentSpeedYaw = 0.0F;
   private float currentSpeedPitch = 0.0F;
   float jitterIntensity = 0.0F;
   private long jitterSwitchTime = ThreadLocalRandom.current().nextLong(1000L, 2001L);
   private long nextJitterSwitch = System.currentTimeMillis() + this.jitterSwitchTime;
   private int currentJitterPreset = 0;
   private int nextJitterPreset = 1;
   private long speedSwitchTime = ThreadLocalRandom.current().nextLong(2000L, 4001L);
   private long nextSpeedSwitch = System.currentTimeMillis() + this.speedSwitchTime;
   private int currentSpeedPreset = 0;
   private int nextSpeedPreset = 1;
   private static final long JITTER_SWITCH_TIME = 1000L;
   private float lastYawJitter;
   private float lastPitchJitter;
   private static final long SPEED_SWITCH_TIME = 2500L;
   private float lastYawSpeed;
   private float lastPitchSpeed;
   int tick;

   public static boolean isRotating() {
      return !currentTask.equals(TargetESP.iiliilliliilliliilliliillilliililliililiililli.IDLE);
   }

   private void resetRotation() {
      RotationState var1 = new RotationState(FreeLookController.freeYaw, FreeLookController.freePitch);
      if (ServerInfoTracker.isHolyWorld()) {
         this.stopRotation();
      } else if (updateRotation(var1, currentYawReturnSpeed, currentPitchReturnSpeed)) {
         this.stopRotation();
      }
   }

   public static void resetParentTimeout() {
      currentTimeout = 0;
      currentTask = TargetESP.iiliilliliilliliilliliillilliililliililiililli.IDLE;
      currentPriority = 0;
      FreeLookController.setActive(false);
   }

   @PriorityAnnotation
   public void onEventMovement(MovementStrafe var1) {
      if (currentTask.equals(TargetESP.iiliilliliilliliilliliillilliililliililiililli.RESET)) {
         MovementUtils.fixMovement(var1, mc.player.getYRot(), mc.gameRenderer.mainCamera().yRot());
      }
   }

   @PriorityAnnotation
   public void onEvent(CooldownTickEvent var1) {
      if (currentTask.equals(TargetESP.iiliilliliilliliilliliillilliililliililiililli.AIM) && idleTicks > currentTimeout) {
         currentTask = TargetESP.iiliilliliilliliilliliillilliililliililiililli.RESET;
      }

      if (currentTask.equals(TargetESP.iiliilliliilliliilliliillilliililliililiililli.RESET)) {
         if (!ServerInfoTracker.isHolyWorld() && !ServerInfoTracker.isCopyTime()) {
            this.resetRotation();
         } else {
            this.stopRotation();
         }
      }

      idleTicks++;
   }

   public static void update(RotationState var0, float var1, float var2, float var3, float var4, int var5, int var6, boolean var7) {
      if (currentPriority <= var6) {
         if (currentTask.equals(TargetESP.iiliilliliilliliilliliillilliililliililiililli.IDLE) && !var7) {
            FreeLookController.active = true;
         }

         currentYawSpeed = var1;
         currentPitchSpeed = var2;
         currentYawReturnSpeed = var3;
         currentPitchReturnSpeed = var4;
         currentTimeout = var5;
         currentPriority = var6;
         currentTask = TargetESP.iiliilliliilliliilliliillilliililliililiililli.AIM;
         targetRotation = var0;
         updateRotation(var0, var1, var2);
      }
   }

   public static void update(RotationState var0, float var1, float var2, int var3, int var4) {
      update(var0, var1, var1, var2, var2, var3, var4, false);
   }

   static boolean updateRotation(RotationState var0, float var1, float var2) {
      if (mc.player == null) {
         return false;
      } else {
         RotationState var3 = new RotationState(mc.player);
         float var4 = var0.pitch - var3.pitch;
         float var5 = Mth.wrapDegrees(var0.yaw - var3.yaw);
         float var6 = Math.min(Math.abs(var5), var1);
         float var7 = Math.min(Math.abs(var4), var2);
         mc.player
            .setYRot(
               mc.player.yHeadRot = mc.player.yHeadRot + GcdHelper.getSensitivity(Mth.clamp(var5, -var6, var6))
            );
         mc.player
            .setXRot(
               Mth.clamp(
                  mc.player.getXRot() + GcdHelper.getSensitivity(Mth.clamp(var4, -var7, var7)), -90.0F, 90.0F
               )
            );
         idleTicks = 0;
         return new RotationState(mc.player).getDelta(var0) < 1.0F;
      }
   }

   public void stopRotation() {
      currentTask = TargetESP.iiliilliliilliliilliliillilliililliililiililli.IDLE;
      currentPriority = 0;
      FreeLookController.setActive(false);
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      this.boxAllocator.clear();
   }

   private void renderCorner(
      PoseStack var1, VertexConsumer var2, float var3, float var4, float var5, float var6, int var7, int var8, int var9, int var10, float var11
   ) {
      var1.pushPose();
      var1.translate(var3, var4, 0.0F);
      var1.rotate(Axis.ZP.rotationDegrees(var5));
      var1.scale(var6 * 0.6F, var6 * 0.6F, 1.0F);
      Matrix4f var12 = var1.last().pose();
      drawGradientQuad(var2, var12, var7, var8, var9, var10, (int)(255.0F * var11));
      var1.popPose();
   }

   @PriorityAnnotation(
      priority = -250
   )
   public void onEventMovement(WorldRenderEvent var1) {
      AttackAura var2 = AttackAura.get();
      this.alpha.update();
      LivingEntity var3 = this.getCombatTarget();
      if (var3 != null) {
         this.target = var3;
      }

      if (mc.level != null && mc.player != null) {
         this.alpha.run(var3 != null ? 1.0 : 0.0, 0.2F, EasingFunctions.SINE_OUT);
         float var4 = this.alpha.get();
         var2.renderTargetEffects(var1, var3);
         StagedImmediateRenderer var5 = this.boxAllocator;
         if (var4 > 0.001F && this.target != null && var2.typeiiliilliliiliil.is("Картинка")) {
            int var6 = this.target.hurtTime;
            float var7 = (float)Math.sin((double)var6 * (Math.PI / 20));
            this.alpha_2.update();
            this.alpha_2.run((double)var7, 0.12F, EasingFunctions.SINE_OUT);
            int var8 = ColorUtils.getColor(185, 80, 80, (int)(255.0F * var4));
            int var9 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(0), var4), var8, this.alpha_2.get());
            int var10 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(90), var4), var8, this.alpha_2.get());
            int var11 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(180), var4), var8, this.alpha_2.get());
            int var12 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(360), var4), var8, this.alpha_2.get());
            PoseStack var13 = var1.getMatrixStack();
            VertexConsumer var14 = var5.getBuffer(ROMB_ESP.apply(Identifier.fromNamespaceAndPath("client", "textures/visuals/union.png")));
            Vec3 var15 = this.target.getPosition(var1.getTickDelta());
            double var16 = var15.x;
            double var18 = var15.y;
            double var20 = var15.z;
            Vec3 var22 = mc.gameRenderer.mainCamera().position();
            var13.pushPose();
            var13.translate(var16 - var22.x, var18 - var22.y + (double)(this.target.getBbHeight() / 1.75F), var20 - var22.z);
            var13.rotate(Axis.YP.rotationDegrees(-mc.gameRenderer.mainCamera().yRot()));
            var13.rotate(Axis.XP.rotationDegrees(mc.gameRenderer.mainCamera().xRot()));
            long var23 = System.currentTimeMillis();
            float var25 = (float)RenderMathUtils.clamps(0.0, 720.0, (Math.sin((double)var23 / 1000.0) + 1.0) / 2.0 * 360.0 * 2.0);
            var13.rotate(Axis.ZP.rotationDegrees(var25));
            Matrix4f var26 = var13.last().pose();
            float var27 = 0.7F;
            float var28 = 0.3F * var27;
            float var29 = this.alpha_2.get();
            long var30 = System.currentTimeMillis();
            float var32 = 0.0F;
            float var33 = 0.1F;
            float var34 = 0.2F - 0.2F * var4;
            this.renderCorner(var13, var14, var28 + var33 * var29 + var34, var28 + var33 * var29 + var34, 135.0F, var27, var9, var10, var11, var12, var4);
            this.renderCorner(var13, var14, -var28 - var33 * var29 - var34, var28 + var33 * var29 + var34, -135.0F, var27, var9, var10, var11, var12, var4);
            this.renderCorner(var13, var14, -var28 - var33 * var29 - var34, -var28 - var33 * var29 - var34, -45.0F, var27, var9, var10, var11, var12, var4);
            this.renderCorner(var13, var14, var28 + var33 * var29 + var34, -var28 - var33 * var29 - var34, 45.0F, var27, var9, var10, var11, var12, var4);
            var13.popPose();
         }

         if (var4 > 0.001F && this.target != null && var2.typeiiliilliliiliil.is("Кольцо")) {
            int var38 = this.target.hurtTime;
            float var40 = (float)Math.sin((double)var38 * (Math.PI / 10));
            int var42 = ColorUtils.getColor(255, 100, 100, (int)(255.0F * var4));
            double var44 = 1200.0;
            double var47 = (double)System.currentTimeMillis() % var44;
            boolean var50 = var47 > var44 / 2.0;
            double var52 = var47 / (var44 / 2.0);
            var52 = var50 ? var52 - 1.0 : 1.0 - var52;
            double var55 = var52 < 0.5 ? 2.0 * var52 * var52 : 1.0 - Math.pow(-2.0 * var52 + 2.0, 2.0) / 2.0;
            float var56 = this.target.getBbHeight();
            double var19 = (double)var56 / 1.7 * (var55 > 0.5 ? 1.0 - var55 : var55) * (double)(var50 ? -1 : 1) / 0.7;
            PoseStack var21 = var1.getMatrixStack();
            Vec3 var60 = this.target.getPosition(var1.getTickDelta());
            Vec3 var62 = mc.gameRenderer.mainCamera().position();
            var21.pushPose();
            var21.translate(var60.x - var62.x, var60.y - var62.y, var60.z - var62.z);
            Matrix4f var24 = var21.last().pose();
            float var67 = this.target.getBbWidth() - 0.1F + 0.35F - 0.35F * var4;
            float var71 = (float)((double)var56 * var55);
            float var75 = (float)((double)var56 * var55 + var19);
            VertexConsumer var79 = var5.getBuffer(RING_FILL_LAYER);

            for (int var83 = 0; var83 < 360; var83++) {
               float var85 = (float)Math.toRadians((double)var83);
               float var31 = (float)Math.toRadians((double)(var83 + 1));
               int var91 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(var83), var4), var42, var40);
               int var96 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(var83), var4), var42, var40);
               float var98 = (float)(Math.cos((double)var85) * (double)var67);
               float var35 = (float)(Math.sin((double)var85) * (double)var67);
               float var36 = (float)(Math.cos((double)var31) * (double)var67);
               float var37 = (float)(Math.sin((double)var31) * (double)var67);
               var79.addVertex(var24, var98, var71, var35).setColor(ColorUtils.replAlpha(var91, (int)(120.0F * var4)));
               var79.addVertex(var24, var36, var71, var37).setColor(ColorUtils.replAlpha(var96, (int)(120.0F * var4)));
               var79.addVertex(var24, var36, var75, var37).setColor(ColorUtils.replAlpha(var96, 0));
               var79.addVertex(var24, var98, var75, var35).setColor(ColorUtils.replAlpha(var91, 0));
            }

            VertexConsumer var84 = var5.getBuffer(RING_LINE_LAYER);

            for (int var86 = 0; var86 < 360; var86++) {
               float var90 = (float)Math.toRadians((double)var86);
               float var92 = (float)Math.toRadians((double)(var86 + 1));
               int var97 = ColorUtils.multAlpha(
                  ColorUtils.overCol(ColorUtils.multBright(ColorUtils.fade(1), 0.7F), var42, var40), var4
               );
               var84.addVertex(var24, (float)(Math.cos((double)var90) * (double)var67), var71, (float)(Math.sin((double)var90) * (double)var67))
                  .setColor(ColorUtils.replAlpha(var97, (int)(150.0F * var4)));
               var84.addVertex(var24, (float)(Math.cos((double)var92) * (double)var67), var71, (float)(Math.sin((double)var92) * (double)var67))
                  .setColor(ColorUtils.replAlpha(var97, (int)(150.0F * var4)));
            }

            var21.popPose();
         }

         if (var4 > 0.001F && this.target != null && var2.typeiiliilliliiliil.is("Кубики")) {
            int var39 = this.target.hurtTime;
            float var41 = (float)Math.sin((double)var39 * (Math.PI / 10));
            this.alpha_2.update();
            this.alpha_2.run((double)var41, 0.1F, EasingFunctions.SINE_OUT);
            int var43 = ColorUtils.getColor(255, 100, 100, (int)(255.0F * var4));
            int var45 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(1), var4), var43, this.alpha_2.get());
            PoseStack var46 = var1.getMatrixStack();
            Vec3 var48 = mc.gameRenderer.mainCamera().position();
            Vec3 var49 = this.target.getPosition(var1.getTickDelta());
            long var51 = 40L;
            long var54 = System.currentTimeMillis();
            if (this.currentTimeSpirits == 0L) {
               this.currentTimeSpirits = var54;
            }

            long var17 = var54 - this.currentTimeSpirits;
            if (var17 > 0L) {
               this.animationNurik += (float)(5L * var17) / (float)var51;
            }

            this.currentTimeSpirits = var54;
            float var57 = this.animationNurik - 12.0F * this.alpha_2.get();
            byte var58 = 12;
            float var59 = this.target.getBbWidth() * 1.5F;
            float var61 = (1.0F - 0.3F * this.alpha_2.get()) * var4;
            Camera var63 = mc.gameRenderer.mainCamera();

            for (byte var64 = 0; var64 < 360; var64 += var58) {
               float var68 = 0.70000005F;
               float var72 = (float)(Math.sin((double)((float)Math.toRadians((double)((float)var64 + var57)))) * (double)var59 * (double)var68);
               float var76 = (float)(Math.cos((double)((float)Math.toRadians((double)((float)var64 + var57)))) * (double)var59 * (double)var68);
               double var80 = var49.x + (double)var72;
               double var87 = var49.z + (double)var76;
               double var93 = var49.y + (double)this.target.getBbHeight() * Math.abs(RenderMathUtils.sin((double)var64));
               var46.pushPose();
               var46.translate(var80 - var48.x, var93 - var48.y, var87 - var48.z);
               var46.rotate(var63.rotation());
               float var99 = 0.6F * var61;
               var46.scale(var99, var99, var99);
               drawGradientQuad(
                  var5.getBuffer(ROMB_ESP.apply(Identifier.fromNamespaceAndPath("client", "textures/visuals/particles_1.png"))),
                  var46.last().pose(),
                  ColorUtils.multAlpha(var45, 0.3F),
                  ColorUtils.multAlpha(var45, 0.3F),
                  ColorUtils.multAlpha(var45, 0.3F),
                  ColorUtils.multAlpha(var45, 0.3F),
                  (int)(var4 * 0.35F * 255.0F)
               );
               var46.popPose();
            }

            for (byte var65 = 0; var65 < 360; var65 += var58) {
               float var69 = 0.70000005F;
               float var73 = (float)(Math.sin((double)((float)Math.toRadians((double)((float)var65 + var57)))) * (double)var59 * (double)var69);
               float var77 = (float)(Math.cos((double)((float)Math.toRadians((double)((float)var65 + var57)))) * (double)var59 * (double)var69);
               double var81 = var49.x + (double)var73;
               double var88 = var49.z + (double)var77;
               double var94 = var49.y + (double)this.target.getBbHeight() * Math.abs(RenderMathUtils.sin((double)var65));
               Vec3 var100 = new Vec3(var81, var94, var88);
               Vector3f var102 = new Vector3f(
                     (float)(var49.x - var100.x),
                     (float)(var49.y - var100.y),
                     (float)(var49.z - var100.z)
                  )
                  .normalize();
               var46.pushPose();
               var46.translate(var81 - var48.x, var94 - var48.y, var88 - var48.z);
               var46.rotate(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), var102));
               Matrix4f var104 = var46.last().pose();
               float var106 = 0.06F * var61;
               drawCubeFillTESP(var5.getBuffer(RING_FILL_LAYER), var104, var106, ColorUtils.replAlpha(var45, (int)(var4 * 0.2F * 255.0F)));
               var46.popPose();
            }

            for (byte var66 = 0; var66 < 360; var66 += var58) {
               float var70 = 0.70000005F;
               float var74 = (float)(Math.sin((double)((float)Math.toRadians((double)((float)var66 + var57)))) * (double)var59 * (double)var70);
               float var78 = (float)(Math.cos((double)((float)Math.toRadians((double)((float)var66 + var57)))) * (double)var59 * (double)var70);
               double var82 = var49.x + (double)var74;
               double var89 = var49.z + (double)var78;
               double var95 = var49.y + (double)this.target.getBbHeight() * Math.abs(RenderMathUtils.sin((double)var66));
               Vec3 var101 = new Vec3(var82, var95, var89);
               Vector3f var103 = new Vector3f(
                     (float)(var49.x - var101.x),
                     (float)(var49.y - var101.y),
                     (float)(var49.z - var101.z)
                  )
                  .normalize();
               var46.pushPose();
               var46.translate(var82 - var48.x, var95 - var48.y, var89 - var48.z);
               var46.rotate(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), var103));
               Matrix4f var105 = var46.last().pose();
               float var107 = 0.06F * var61;
               drawCubeOutlineTESP(var5.getBuffer(RING_LINE_LAYER), var105, var107, ColorUtils.replAlpha(var45, (int)(var4 * 255.0F)));
               var46.popPose();
            }
         }

         if (var2.typeiiliilliliiliil.is("Куб")) {
            var2.renderTargetCubeFragments(var1, var5);
            if (var4 > 0.001F && this.target != null) {
               var2.renderTargetCube(var1, this.target, var4, var5);
            }
         }

         var5.endBatch();
      }
   }

   private LivingEntity getCombatTarget() {
      if (AttackAura.get().isEnabled() && AttackAura.target != null) {
         return AttackAura.target;
      } else {
         TriggerBot var1 = ru.white.MoluchClient.get()
            .moduleManager()
            .get(TriggerBot.class);
         if (var1.isEnabled() && TriggerBot.targets != null) {
            return TriggerBot.targets;
         } else {
            LegitAuraModule var2 = ru.white.MoluchClient.get().moduleManager().get(LegitAuraModule.class);
            if (var2 != null && var2.isEnabled() && LegitAuraModule.target != null) {
               return LegitAuraModule.target;
            } else {
               AimAssistModule var3 = ru.white.MoluchClient.get().moduleManager().get(AimAssistModule.class);
               return var3.isEnabled() ? AimAssistModule.target : null;
            }
         }
      }
   }

   private static void drawCubeFillTESP(VertexConsumer var0, Matrix4f var1, float var2, int var3) {
      var0.addVertex(var1, -var2, var2, -var2).setColor(var3);
      var0.addVertex(var1, var2, var2, -var2).setColor(var3);
      var0.addVertex(var1, var2, var2, var2).setColor(var3);
      var0.addVertex(var1, -var2, var2, var2).setColor(var3);
      var0.addVertex(var1, -var2, -var2, var2).setColor(var3);
      var0.addVertex(var1, var2, -var2, var2).setColor(var3);
      var0.addVertex(var1, var2, -var2, -var2).setColor(var3);
      var0.addVertex(var1, -var2, -var2, -var2).setColor(var3);
      var0.addVertex(var1, var2, -var2, -var2).setColor(var3);
      var0.addVertex(var1, var2, -var2, var2).setColor(var3);
      var0.addVertex(var1, var2, var2, var2).setColor(var3);
      var0.addVertex(var1, var2, var2, -var2).setColor(var3);
      var0.addVertex(var1, -var2, -var2, var2).setColor(var3);
      var0.addVertex(var1, -var2, -var2, -var2).setColor(var3);
      var0.addVertex(var1, -var2, var2, -var2).setColor(var3);
      var0.addVertex(var1, -var2, var2, var2).setColor(var3);
      var0.addVertex(var1, -var2, -var2, var2).setColor(var3);
      var0.addVertex(var1, var2, -var2, var2).setColor(var3);
      var0.addVertex(var1, var2, var2, var2).setColor(var3);
      var0.addVertex(var1, -var2, var2, var2).setColor(var3);
      var0.addVertex(var1, var2, -var2, -var2).setColor(var3);
      var0.addVertex(var1, -var2, -var2, -var2).setColor(var3);
      var0.addVertex(var1, -var2, var2, -var2).setColor(var3);
      var0.addVertex(var1, var2, var2, -var2).setColor(var3);
   }

   private static void drawCubeOutlineTESP(VertexConsumer var0, Matrix4f var1, float var2, int var3) {
      var0.addVertex(var1, -var2, -var2, -var2).setColor(var3);
      var0.addVertex(var1, var2, -var2, -var2).setColor(var3);
      var0.addVertex(var1, var2, -var2, -var2).setColor(var3);
      var0.addVertex(var1, var2, -var2, var2).setColor(var3);
      var0.addVertex(var1, var2, -var2, var2).setColor(var3);
      var0.addVertex(var1, -var2, -var2, var2).setColor(var3);
      var0.addVertex(var1, -var2, -var2, var2).setColor(var3);
      var0.addVertex(var1, -var2, -var2, -var2).setColor(var3);
      var0.addVertex(var1, -var2, var2, -var2).setColor(var3);
      var0.addVertex(var1, var2, var2, -var2).setColor(var3);
      var0.addVertex(var1, var2, var2, -var2).setColor(var3);
      var0.addVertex(var1, var2, var2, var2).setColor(var3);
      var0.addVertex(var1, var2, var2, var2).setColor(var3);
      var0.addVertex(var1, -var2, var2, var2).setColor(var3);
      var0.addVertex(var1, -var2, var2, var2).setColor(var3);
      var0.addVertex(var1, -var2, var2, -var2).setColor(var3);
      var0.addVertex(var1, -var2, -var2, -var2).setColor(var3);
      var0.addVertex(var1, -var2, var2, -var2).setColor(var3);
      var0.addVertex(var1, var2, -var2, -var2).setColor(var3);
      var0.addVertex(var1, var2, var2, -var2).setColor(var3);
      var0.addVertex(var1, var2, -var2, var2).setColor(var3);
      var0.addVertex(var1, var2, var2, var2).setColor(var3);
      var0.addVertex(var1, -var2, -var2, var2).setColor(var3);
      var0.addVertex(var1, -var2, var2, var2).setColor(var3);
   }

   private static void drawGradientQuad(VertexConsumer var0, Matrix4f var1, int var2, int var3, int var4, int var5, int var6) {
      var0.addVertex(var1, -0.5F, -0.5F, 0.0F)
         .setColor(ColorUtils.replAlpha(var2, var6))
         .setUv(0.0F, 1.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, 0.0F, 1.0F);
      var0.addVertex(var1, 0.5F, -0.5F, 0.0F)
         .setColor(ColorUtils.replAlpha(var3, var6))
         .setUv(1.0F, 1.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, 0.0F, 1.0F);
      var0.addVertex(var1, 0.5F, 0.5F, 0.0F)
         .setColor(ColorUtils.replAlpha(var4, var6))
         .setUv(1.0F, 0.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, 0.0F, 1.0F);
      var0.addVertex(var1, -0.5F, 0.5F, 0.0F)
         .setColor(ColorUtils.replAlpha(var5, var6))
         .setUv(0.0F, 0.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, 0.0F, 1.0F);
   }

   @Environment(EnvType.CLIENT)
   public static enum iiliilliliilliliilliliillilliililliililiililli {
      AIM,
      RESET,
      IDLE;
   }

   @Environment(EnvType.CLIENT)
   interface AccountData {
      float getYawSpeed();

      float getPitchSpeed();
   }

   @Environment(EnvType.CLIENT)
   interface MoluchClient {
      float getYaw(long var1);

      float getPitch(long var1);
   }
}

