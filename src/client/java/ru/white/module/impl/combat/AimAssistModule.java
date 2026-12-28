package ru.white.module.impl.combat;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.manager.event_impl.RotationLookEvent;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.MultiBoolSetting;
import ru.white.module.api.settings.impl.ButtonSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.module.impl.render.ClickGuiScreen;
import ru.white.utils.aura.GcdHelper;
import ru.white.utils.aura.RayTraceUtil;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

@ModuleInfoAnnotation(
        name = "Aim Assist ",
        desc = "Автоматически наводит прицел на врагов с симуляцией движений человека ",
        category = ModuleCategory.COMBAT
)
@Environment(EnvType.CLIENT)
public class AimAssistModule extends Module {

   // ==================== РЕЖИМЫ ====================

   public ModeSetting mode = new ModeSetting(this, "Режим ", "Легит ", "Кастомная ", "Нейро ");
   public ModeSetting priority = new ModeSetting(this, "Приоритет ", "Угол ", "Дистанция ", "Здоровье ");

   // ==================== ЦЕЛИ ====================

   public BoolSetting player = new BoolSetting(this, "Атаковать игроков ", true);
   public BoolSetting golyPlayer = new BoolSetting(this, "Атаковать голых (без брони) ", true);
   public BoolSetting mobs = new BoolSetting(this, "Атаковать мобов ", false);
   public BoolSetting friend = new BoolSetting(this, "Атаковать друзей ", false);
   public BoolSetting invisible = new BoolSetting(this, "Атаковать невидимых ", true);
   public BoolSetting armorOnly = new BoolSetting(this, "Только в броне ", false);

   public ButtonSetting iiliilliliiliilSettings = new ButtonSetting(
           this, "Настроить Target ESP ", () -> {
      if (mc.currentScreen instanceof ClickGuiScreen var0) {
         var0.openModuleSettings(AttackAura.class);
      }
   }
   );

   public FloatSetting range = new FloatSetting(this, "Дистанция ", 3.6F, 1.0F, 6.0F, 0.1F);
   public FloatSetting fov = new FloatSetting(this, "Фов ", 140.0F, 20.0F, 360.0F, 1.0F);

   public MultiBoolSetting conditions = new MultiBoolSetting(
           this,
           "Условия ",
           new BoolSetting("Не целить в инвентаре ", true),
           new BoolSetting("Не целить когда ем ", true),
           new BoolSetting("Проверка стен ", true)
   );

   public FloatSetting holdAfterHit = new FloatSetting(this, "Удержание после удара ", 5.0F, 0.0F, 30.0F, 1.0F);
   public BoolSetting lastHitFocus = new BoolSetting(this, "Фокус на ударившем ", true);

   // ==================== ЛЕГИТ / КАСТОМНАЯ ====================

   public FloatSetting smoothness = new FloatSetting(this, "Плавность ", 0.62F, 0.1F, 0.99F, 0.01F)
           .setVisible(() -> !this.isMode("Нейро"));
   public FloatSetting deadZone = new FloatSetting(this, "Мёртвая зона ", 1.0F, 0.0F, 4.0F, 0.05F)
           .setVisible(() -> !this.isMode("Нейро"));
   public FloatSetting speed = new FloatSetting(this, "Скорость ", 1.6F, 0.1F, 50.0F, 0.05F)
           .setVisible(() -> this.isMode("Легит"));
   public FloatSetting speedX = new FloatSetting(this, "Скорость X ", 1.6F, 0.1F, 50.0F, 0.05F)
           .setVisible(() -> this.isMode("Кастомная"));
   public FloatSetting speedY = new FloatSetting(this, "Скорость Y ", 1.6F, 0.1F, 50.0F, 0.05F)
           .setVisible(() -> this.isMode("Кастомная"));
   public FloatSetting fadeSpeed = new FloatSetting(this, "Скорость затухания ", 2.2F, 0.6F, 6.0F, 0.1F)
           .setVisible(() -> !this.isMode("Нейро"));
   public BoolSetting randomSpeed = new BoolSetting(this, "Рандомная скорость ", false)
           .setVisible(() -> !this.isMode("Нейро"));
   public BoolSetting rotateX = new BoolSetting(this, "Поворот X (Yaw) ", true)
           .setVisible(() -> !this.isMode("Нейро"));
   public BoolSetting rotateY = new BoolSetting(this, "Поворот Y (Pitch) ", true)
           .setVisible(() -> !this.isMode("Нейро"));

   // ==================== НЕЙРО (не тронуто) ====================

   public BoolSetting onlyHelpToInput = new BoolSetting(
           this, "Умная остановка (не дергать при наведении) ", true
   ).setVisible(() -> this.isMode("Нейро"));
   public FloatSetting attackSpeedBoost = new FloatSetting(
           this, "Доводка при ударе (Множитель) ", 1.5F, 1.0F, 3.0F, 0.1F
   ).setVisible(() -> this.isMode("Нейро"));
   public FloatSetting speedRandomness = new FloatSetting(
           this, "Случайное изменение скорости ", 0.02F, 0.0F, 0.1F, 0.01F
   ).setVisible(() -> this.isMode("Нейро"));
   public BoolSetting useNoise = new BoolSetting(this, "Дрожание прицела (Шум) ", true)
           .setVisible(() -> this.isMode("Нейро"));
   public FloatSetting noiseStrength = new FloatSetting(this, "Сила дрожания ", 0.5F, 0.1F, 3.0F, 0.1F)
           .setVisible(() -> this.isMode("Нейро") && this.useNoise.getValue());
   public FloatSetting neuroHumanity = new FloatSetting(
           this, "Нейро человечность ", 0.65F, 0.0F, 1.0F, 0.05F
   ).setVisible(() -> this.isMode("Нейро"));
   public FloatSetting neuroReaction = new FloatSetting(
           this, "Нейро реакция ", 120.0F, 20.0F, 300.0F, 10.0F
   ).setVisible(() -> this.isMode("Нейро"));
   public FloatSetting neuroMaxMouse = new FloatSetting(
           this, "Нейро скорость мыши ", 8.0F, 1.0F, 24.0F, 0.5F
   ).setVisible(() -> this.isMode("Нейро"));

   // ==================== СОСТОЯНИЕ ====================

   public static LivingEntity target;

   // --- Нейро ---
   private double mouseVelocityX = 0.0;
   private double mouseVelocityY = 0.0;
   private double aimOffsetX = 0.0;
   private double aimOffsetY = 0.5;
   private double aimOffsetZ = 0.0;
   private long nextAimPointUpdate = 0L;
   private long reactionUntil = 0L;
   private int lastTargetId = -1;
   private long neuroCurveStart = 0L;
   private double neuroCurveSide = 1.0;
   private double neuroCurveStrength = 0.0;

   // --- Легит / Кастомная ---
   private static final double SPEED_GAIN = 85.0;
   private static final double MAX_CRUISE = 420.0;
   private static final long REACTION_NANOS = 40000000L;

   private LivingEntity aimSmoothedTarget;
   private Vec3d aimSmoothedPos;
   private long aimFilterNanos;
   private long lastAimNanos = 0L;
   private double aimRate;
   private double aimRateX;
   private double aimRateY;
   private final Random speedRandom = new Random();
   private double randomTargetMul = 1.0;
   private double randomMul = 1.0;
   private long randomNextNanos;
   private double gcdResidualYaw;
   private double gcdResidualPitch;

   // --- Общее ---
   private long targetTime = 0L;
   private LivingEntity lastHitTarget;
   private ClientWorld lastWorld;

   // ==================== ЖИЗНЕННЫЙ ЦИКЛ ====================

   @Override
   protected void onDisable() {
      this.releaseTarget();
      this.lastHitTarget = null;
      this.lastWorld = null;
      this.resetNeuroMotion();
      super.onDisable();
   }

   private boolean isMode(String name) {
      String cur = this.mode.getValue();
      return cur != null && cur.trim().equalsIgnoreCase(name.trim());
   }

   private String currentPriority() {
      String cur = this.priority.getValue();
      return cur == null ? "Угол" : cur.trim();
   }

   public LivingEntity getTarget() {
      return target != null && target.isAlive() && target.getHealth() > 0.0F ? target : null;
   }

   public boolean isAiming() {
      return this.getTarget() != null;
   }

   public void setLastHitTarget(LivingEntity entity) {
      if (entity != null && entity != mc.player && entity.isAlive() && !(entity instanceof ArmorStandEntity)) {
         this.lastHitTarget = entity;
      }
   }

   // ==================== ТИК: ВЫБОР ЦЕЛИ ====================

   @PriorityAnnotation
   public void onEvent(TickEvent var1) {
      if (mc.player == null || mc.world == null) {
         this.releaseTarget();
         this.lastWorld = null;
         return;
      }

      if (!this.isEnabled()) {
         return;
      }

      if (this.lastWorld == null) {
         this.lastWorld = mc.world;
      } else if (this.lastWorld != mc.world) {
         this.lastWorld = mc.world;
         this.releaseTarget();
         this.lastHitTarget = null;
         return;
      }

      AttackAura aura = AttackAura.get();
      if (aura != null && aura.isEnabled() && aura.typeRotation.is("TriggerBot") && AttackAura.target != null) {
         if (this.isValidTarget(AttackAura.target)) {
            this.setTarget(AttackAura.target);
         }
      }

      if (!this.checkConditions()) {
         this.releaseTarget();
         return;
      }

      if (target != null && target.hurtTime > 0) {
         this.lastHitTarget = target;
      }

      LivingEntity current = target;
      if (current != null && this.isTargetViable(current)) {
         return;
      }

      LivingEntity found = this.findTarget();
      if (found != null) {
         this.setTarget(found);
         return;
      }

      long holdMs = (long)(this.holdAfterHit.getValue().floatValue() * 1000.0F);
      long now = System.currentTimeMillis();
      boolean hold = holdMs > 0L
              && current != null
              && this.targetTime > 0L
              && now - this.targetTime < holdMs
              && this.isHoldable(current);

      if (!hold) {
         this.releaseTarget();
      }
   }

   private void setTarget(LivingEntity entity) {
      if (entity != target) {
         target = entity;
         this.targetTime = System.currentTimeMillis();
         this.stopMotion();
      }
   }

   private boolean isHoldable(LivingEntity entity) {
      return entity != null
              && entity.isAlive()
              && !entity.isRemoved()
              && mc.player.distanceTo(entity) <= (double)this.range.getValue() + 2.0;
   }

   private void releaseTarget() {
      target = null;
      this.targetTime = 0L;
      this.stopMotion();
   }

   private void stopMotion() {
      this.lastAimNanos = 0L;
      this.aimRate = 0.0;
      this.aimRateX = 0.0;
      this.aimRateY = 0.0;
      this.randomMul = 1.0;
      this.randomTargetMul = 1.0;
      this.randomNextNanos = 0L;
      this.gcdResidualYaw = 0.0;
      this.gcdResidualPitch = 0.0;
      this.aimSmoothedTarget = null;
      this.aimSmoothedPos = null;
      this.aimFilterNanos = 0L;
   }

   // ==================== РЕНДЕР: ЛЕГИТ / КАСТОМНАЯ ====================

   @PriorityAnnotation
   public void onEvent(RenderContextEvent var1) {
      if (this.isMode("Нейро")) {
         this.stopMotion();
         return;
      }

      if (!this.isEnabled() || mc.player == null || mc.world == null) {
         this.stopMotion();
         return;
      }

      if (mc.currentScreen != null && !(mc.currentScreen instanceof ClickGuiScreen)) {
         this.stopMotion();
         return;
      }

      LivingEntity current = target;
      if (current == null || !this.isTargetViable(current)) {
         this.stopMotion();
         return;
      }

      this.aimAtSmooth(current, mc.getRenderTickCounter().getTickProgress(true));
   }

   private void aimAtSmooth(LivingEntity entity, float tickDelta) {
      long now = System.nanoTime();
      if (this.lastAimNanos == 0L) {
         this.lastAimNanos = now;
         return;
      }

      double dt = Math.min((now - this.lastAimNanos) / 1.0E9, 0.05);
      this.lastAimNanos = now;
      if (dt <= 0.0) {
         return;
      }

      Vec3d eye = mc.player.getCameraPosVec(tickDelta);
      Vec3d raw = entity.getLerpedPos(tickDelta);

      if (this.aimSmoothedTarget == entity && this.aimSmoothedPos != null) {
         double tau = 0.012 + this.smoothness.getValue() * 0.05;
         double k = 1.0 - Math.exp(-dt / tau);
         this.aimSmoothedPos = mix(this.aimSmoothedPos, raw, k);
      } else {
         this.aimSmoothedTarget = entity;
         this.aimSmoothedPos = raw;
         this.aimRate = 0.0;
         this.aimRateX = 0.0;
         this.aimRateY = 0.0;
         this.gcdResidualYaw = 0.0;
         this.gcdResidualPitch = 0.0;
         this.aimFilterNanos = now;
      }

      if (this.aimFilterNanos != 0L && now - this.aimFilterNanos < REACTION_NANOS) {
         return;
      }

      Vec3d base = this.aimSmoothedPos;
      Vec3d aim = this.getAimPoint(entity, base, eye);

      double dx = aim.x - eye.x;
      double dy = aim.y - eye.y;
      double dz = aim.z - eye.z;
      double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (dist < 0.001) {
         return;
      }

      double wantYaw = Math.toDegrees(Math.atan2(-dx, dz));
      double wantPitch = -Math.toDegrees(Math.asin(MathHelper.clamp(dy / dist, -1.0, 1.0)));

      float yaw = mc.player.getYaw();
      float pitch = mc.player.getPitch();

      double dYaw = this.wrapAngle(wantYaw - yaw);
      double dPitch = wantPitch - pitch;

      double height = entity.getHeight();
      double dead = Math.max(0.0, (double)this.deadZone.getValue());
      double lateral = 0.03 + dead * 0.09;
      double vertical = 0.05 + dead * 0.2;

      double brakeTau = 0.018 + this.smoothness.getValue() * 0.1;
      double accelTau = 0.045 + this.smoothness.getValue() * 0.075;

      double horiz = Math.max(Math.hypot(base.x - eye.x, base.z - eye.z), 0.05);
      double yawDead = Math.toDegrees(Math.atan2(lateral, horiz));
      double yawError = Math.max(0.0, Math.abs(dYaw) - yawDead);

      double pitchUpper = pitchTo(base.y + height + vertical, horiz, eye.y);
      double pitchLower = pitchTo(base.y - vertical, horiz, eye.y);
      double pitchError = pitch < pitchUpper ? pitchUpper - pitch : (pitch > pitchLower ? pitch - pitchLower : 0.0);

      double error = Math.hypot(yawError, pitchError);

      if (error <= 0.0) {
         double brake = Math.exp(-dt / brakeTau);
         this.brakeRates(brake);
         this.gcdResidualYaw *= brake;
         this.gcdResidualPitch *= brake;
         return;
      }

      double total = Math.sqrt(dYaw * dYaw + dPitch * dPitch);
      if (total < 1.0E-4) {
         double brake = Math.exp(-dt / brakeTau);
         this.brakeRates(brake);
         this.gcdResidualYaw *= brake;
         this.gcdResidualPitch *= brake;
         return;
      }

      double cruise = Math.min(Math.max((double)this.speed.getValue(), 0.05) * SPEED_GAIN, MAX_CRUISE);
      double window = Math.max(yawDead, Math.abs(pitchUpper - pitchLower) * 0.5);
      double fade = Math.max(window * Math.max(0.2, (double)this.fadeSpeed.getValue()), 0.6);

      double approach = 1.0 - Math.exp(-error / fade);
      double ramp = 1.0 - Math.exp(-error / Math.max(window * 1.1, 0.5));
      double gain = Math.min(1.0, approach * (0.5 * ramp + 0.5 * ramp * ramp * (3.0 - 2.0 * ramp)));

      double wobble = 1.0 + 0.05 * Math.sin(now / 1.0E9 * 2.1) + 0.02 * Math.sin(now / 1.0E9 * 5.3);

      if (this.randomSpeed.getValue()) {
         if (now >= this.randomNextNanos) {
            this.randomTargetMul = 0.85 + this.speedRandom.nextDouble() * 0.3;
            this.randomNextNanos = now + 300000000L + (long)(this.speedRandom.nextDouble() * 3.5E8);
         }
      } else {
         this.randomTargetMul = 1.0;
      }

      this.randomMul = this.randomMul + (this.randomTargetMul - this.randomMul) * (1.0 - Math.exp(-dt / 0.22));
      double randomMul = Math.min(1.15, Math.max(0.85, this.randomMul));

      double accel = accelTau * (1.0 + 1.5 * Math.exp(-error / Math.max(window, 0.5)));
      double smooth = 1.0 - Math.exp(-dt / accel);

      double stepYaw;
      double stepPitch;

      if (this.isMode("Кастомная")) {
         double cruiseX = Math.min(Math.max((double)this.speedX.getValue(), 0.05) * SPEED_GAIN, MAX_CRUISE);
         double cruiseY = Math.min(Math.max((double)this.speedY.getValue(), 0.05) * SPEED_GAIN, MAX_CRUISE);

         double targetX = cruiseX * gain * wobble * randomMul;
         double targetY = cruiseY * gain * wobble * randomMul;

         this.aimRateX = this.aimRateX + (targetX - this.aimRateX) * smooth;
         this.aimRateY = this.aimRateY + (targetY - this.aimRateY) * smooth;

         stepYaw = Math.signum(dYaw) * Math.min(Math.abs(dYaw), this.aimRateX * dt);
         stepPitch = Math.signum(dPitch) * Math.min(Math.abs(dPitch), this.aimRateY * dt);
      } else {
         double targetRate = cruise * gain * wobble * randomMul;
         this.aimRate = this.aimRate + (targetRate - this.aimRate) * smooth;

         double len = Math.min(this.aimRate * dt, total);
         stepYaw = this.clampStep(dYaw / total * len, dYaw, len);
         stepPitch = this.clampStep(dPitch / total * len, dPitch, len);
      }

      double gcd = Math.max(1.0E-7, (double)GcdHelper.getGCDValue());

      double applyYaw = 0.0;
      double applyPitch = 0.0;

      if (this.rotateX.getValue()) {
         applyYaw = this.snapToGcd(stepYaw, gcd, true);
      } else {
         this.gcdResidualYaw = 0.0;
      }

      if (this.rotateY.getValue()) {
         applyPitch = this.snapToGcd(stepPitch, gcd, false);
      } else {
         this.gcdResidualPitch = 0.0;
      }

      if (this.rotateX.getValue()) {
         mc.player.setYaw((float)(yaw + applyYaw));
      }

      if (this.rotateY.getValue()) {
         mc.player.setPitch(MathHelper.clamp((float)(pitch + applyPitch), -90.0F, 90.0F));
      }
   }

   private void brakeRates(double factor) {
      this.aimRate *= factor;
      this.aimRateX *= factor;
      this.aimRateY *= factor;
   }

   private double snapToGcd(double step, double gcd, boolean yaw) {
      if (gcd <= 1.0E-7) {
         return step;
      }

      double withResidual = step + (yaw ? this.gcdResidualYaw : this.gcdResidualPitch);
      double snapped = Math.round(withResidual / gcd) * gcd;

      if (yaw) {
         this.gcdResidualYaw = withResidual - snapped;
      } else {
         this.gcdResidualPitch = withResidual - snapped;
      }

      return snapped;
   }

   private double clampStep(double step, double max, double limit) {
      if (step > limit) {
         step = limit;
      }

      if (step < -limit) {
         step = -limit;
      }

      return Math.abs(step) > Math.abs(max) ? max : step;
   }

   private static Vec3d mix(Vec3d from, Vec3d to, double factor) {
      return new Vec3d(
              from.x + (to.x - from.x) * factor,
              from.y + (to.y - from.y) * factor,
              from.z + (to.z - from.z) * factor
      );
   }

   private static double pitchTo(double pointY, double horizontal, double eyeY) {
      double dy = pointY - eyeY;
      double len = Math.hypot(horizontal, dy);
      return len < 1.0E-4 ? 0.0 : -Math.toDegrees(Math.asin(MathHelper.clamp(dy / len, -1.0, 1.0)));
   }

   private Vec3d getAimPoint(LivingEntity entity, Vec3d base, Vec3d eye) {
      double distance = mc.player.distanceTo(entity);

      double near = MathHelper.clamp((distance - 2.5) / 1.5, 0.0, 1.0);
      double mid = MathHelper.clamp((distance - 4.0) / 8.0, 0.0, 1.0);
      double far = MathHelper.clamp((distance - 12.0) / 13.0, 0.0, 1.0);

      double midSmooth = mid * mid * (3.0 - 2.0 * mid);
      double farSmooth = far * far * (3.0 - 2.0 * far);

      double factor = 0.62 - 0.07 * near + 0.30 * midSmooth + 0.20 * farSmooth;

      double delta = base.y + entity.getHeight() * 0.5 - eye.y;
      if (distance > 0.001) {
         factor -= MathHelper.clamp(delta / distance * 0.15 * near, -0.15, 0.15);
      }

      factor = MathHelper.clamp(factor, 0.2, 1.15);

      return new Vec3d(base.x, base.y + entity.getHeight() * factor, base.z);
   }

   private double wrapAngle(double angle) {
      while (angle > 180.0) {
         angle -= 360.0;
      }

      while (angle < -180.0) {
         angle += 360.0;
      }

      return angle;
   }

   // ==================== НЕЙРО (без изменений) ====================

   @PriorityAnnotation
   public void onLook(RotationLookEvent var1) {
      if (!this.isMode("Нейро") || target == null || mc.player == null || mc.world == null) {
         this.resetNeuroMotion();
      } else if (!this.isValidTarget(target)) {
         target = null;
         this.resetNeuroMotion();
      } else if (this.onlyHelpToInput.getValue()
              && RayTraceUtil.rayTraceEntity(mc.player.getYaw(), mc.player.getPitch(), 3.0, target)) {
         this.mouseVelocityX *= 0.55;
         this.mouseVelocityY *= 0.55;
      } else {
         long var2 = System.currentTimeMillis();
         if (target.getId() != this.lastTargetId) {
            this.lastTargetId = target.getId();
            this.reactionUntil = var2 + this.neuroReaction.getValue().longValue() + ThreadLocalRandom.current().nextLong(20L, 90L);
            this.nextAimPointUpdate = 0L;
            this.neuroCurveStart = var2;
            this.neuroCurveSide = ThreadLocalRandom.current().nextBoolean() ? 1.0 : -1.0;
            this.neuroCurveStrength = ThreadLocalRandom.current().nextDouble(0.55, 1.35);
            this.mouseVelocityX *= 0.25;
            this.mouseVelocityY *= 0.25;
         }

         this.updateNeuroAimPoint(target, var2);
         if (var2 >= this.reactionUntil) {
            Vec3d var4 = target.getEntityPos()
                    .add(this.aimOffsetX, (double)target.getHeight() * this.aimOffsetY, this.aimOffsetZ)
                    .subtract(mc.player.getEyePos());
            float var5 = (float)Math.toDegrees(Math.atan2(-var4.x, var4.z));
            float var6 = (float)MathHelper.clamp(-Math.toDegrees(Math.atan2(var4.y, Math.hypot(var4.x, var4.z))), -90.0, 90.0);
            double var7 = (double)MathHelper.wrapDegrees(var5 - mc.player.getYaw());
            double var9 = (double)(var6 - mc.player.getPitch());
            double var11 = Math.hypot(var7, var9);
            if (var11 < 0.08) {
               this.mouseVelocityX *= 0.62;
               this.mouseVelocityY *= 0.62;
            } else {
               double var13 = (double)this.neuroHumanity.getValue().floatValue();
               double var15 = Math.max(1.0E-4, (double)GcdHelper.getGCDValue());
               double var17 = var7 / var15;
               double var19 = var9 / var15;
               double var21 = MathHelper.clamp(var11 / 35.0, 0.18, 1.0);
               var21 = var21 * var21 * (3.0 - 2.0 * var21);
               double var23 = MathHelper.clamp(var11 / 8.0, 0.22, 1.0);
               double var25 = (0.07 + 0.21 * var21) * var23 * (1.0 - var13 * 0.28);
               double var27 = (double)this.neuroMaxMouse.getValue().floatValue() * (0.45 + var21 * 0.75);
               if (mc.player.handSwingProgress > 0.0F) {
                  var25 *= (double)this.attackSpeedBoost.getValue().floatValue();
                  var27 *= 1.25;
               }

               double var29 = (double)var2 / 1000.0;
               double var31 = this.useNoise.getValue() ? (double)this.noiseStrength.getValue().floatValue() * 0.035 * var13 : 0.0;
               double var33 = (Math.sin(var29 * 7.1) + Math.cos(var29 * 3.7)) * var31;
               double var35 = (Math.cos(var29 * 6.4) - Math.sin(var29 * 2.9)) * var31;
               double var37 = MathHelper.clamp(var11 / 90.0, 0.0, 1.0) * var13;
               var17 += Math.signum(var7) * var37 * 0.65;
               var19 += Math.signum(var9) * var37 * 0.35;
               double var39 = MathHelper.clamp((double)(var2 - this.neuroCurveStart) / 520.0, 0.0, 1.0);
               double var41 = Math.sin(var39 * Math.PI);
               double var43 = var41 * this.neuroCurveStrength * var13 * MathHelper.clamp(var11 / 22.0, 0.0, 1.0);
               if (var11 > 0.001) {
                  var17 += -var9 / var11 * var43 * this.neuroCurveSide;
                  var19 += var7 / var11 * var43 * 0.42 * this.neuroCurveSide;
               }

               double var45 = 0.24 + var21 * 0.3 + Math.sin((double)(var2 - this.neuroCurveStart) / 95.0) * 0.035 * var13;
               this.mouseVelocityX = this.mouseVelocityX + (var17 * var25 - this.mouseVelocityX) * var45;
               this.mouseVelocityY = this.mouseVelocityY + (var19 * var25 - this.mouseVelocityY) * var45 * 0.88;
               this.mouseVelocityX = this.mouseVelocityX
                       + ThreadLocalRandom.current().nextDouble((double)(-this.speedRandomness.getValue()), (double)this.speedRandomness.getValue().floatValue())
                       * var13;
               this.mouseVelocityY = this.mouseVelocityY
                       + ThreadLocalRandom.current().nextDouble((double)(-this.speedRandomness.getValue()), (double)this.speedRandomness.getValue().floatValue())
                       * var13;
               double var47 = MathHelper.clamp(this.mouseVelocityX + var33, -var27, var27);
               double var49 = MathHelper.clamp(this.mouseVelocityY + var35, -var27, var27);
               var1.setYaw(var1.getYaw() + var47);
               var1.setPitch(var1.getPitch() + var49);
            }
         }
      }
   }

   private void updateNeuroAimPoint(LivingEntity var1, long var2) {
      if (var2 >= this.nextAimPointUpdate) {
         double var4 = (double)this.neuroHumanity.getValue().floatValue();
         double var6 = (double)var1.getWidth() * 0.5;
         this.aimOffsetX = ThreadLocalRandom.current().nextDouble(-var6, var6) * 0.55 * var4;
         this.aimOffsetY = ThreadLocalRandom.current().nextDouble(0.38, 0.82);
         this.aimOffsetZ = ThreadLocalRandom.current().nextDouble(-var6, var6) * 0.55 * var4;
         this.nextAimPointUpdate = var2 + ThreadLocalRandom.current().nextLong(140L, 360L);
      }
   }

   private void resetNeuroMotion() {
      this.mouseVelocityX = 0.0;
      this.mouseVelocityY = 0.0;
      this.lastTargetId = -1;
      this.nextAimPointUpdate = 0L;
      this.reactionUntil = 0L;
      this.neuroCurveStart = 0L;
      this.neuroCurveStrength = 0.0;
   }

   // ==================== ТАРГЕТИНГ (порт из AimAssist.java) ====================

   private LivingEntity findTarget() {
      if (mc.player == null || mc.world == null) {
         return null;
      }

      if (this.lastHitFocus.getValue() && this.lastHitTarget != null) {
         if (this.isTargetViable(this.lastHitTarget)) {
            return this.lastHitTarget;
         }

         this.lastHitTarget = null;
      }

      double maxRange = this.range.getValue();
      double halfFov = this.fov.getValue() / 2.0;
      double cosLimit = Math.cos(Math.toRadians(halfFov));
      String priority = this.currentPriority();

      Vec3d eye = mc.player.getEyePos();
      Vec3d look = mc.player.getRotationVec(1.0F).normalize();

      LivingEntity best = null;
      double bestScore = Double.MAX_VALUE;

      for (Entity entity : mc.world.getEntities()) {
         if (!(entity instanceof LivingEntity living)) {
            continue;
         }

         if (!this.isBaseValid(living)) {
            continue;
         }

         double distance = mc.player.distanceTo(living);
         if (distance < 0.5 || distance > maxRange) {
            continue;
         }

         Vec3d to = living.getEntityPos()
                 .add(0.0, (double)living.getHeight() * 0.78, 0.0)
                 .subtract(eye)
                 .normalize();

         double dot = look.dotProduct(to);
         if (dot < cosLimit) {
            continue;
         }

         if (this.conditions.getValue("Проверка стен ") && this.isBlocked(living)) {
            continue;
         }

         double angle = Math.toDegrees(Math.acos(MathHelper.clamp(dot, -1.0, 1.0)));
         double score;
         if ("Здоровье".equalsIgnoreCase(priority)) {
            score = (double)(living.getHealth() + living.getAbsorptionAmount());
         } else if ("Дистанция".equalsIgnoreCase(priority)) {
            score = distance;
         } else {
            score = angle;
         }

         if (score < bestScore) {
            bestScore = score;
            best = living;
         }
      }

      return best;
   }

   private boolean isTargetViable(LivingEntity entity) {
      if (!this.isBaseValid(entity)) {
         return false;
      }

      double distance = mc.player.distanceTo(entity);
      if (distance < 0.5 || distance > (double)this.range.getValue()) {
         return false;
      }

      if (this.conditions.getValue("Проверка стен ") && this.isBlocked(entity)) {
         return false;
      }

      Vec3d eye = mc.player.getEyePos();
      Vec3d to = entity.getEntityPos()
              .add(0.0, (double)entity.getHeight() * 0.78, 0.0)
              .subtract(eye)
              .normalize();
      Vec3d look = mc.player.getRotationVec(1.0F).normalize();
      double cosLimit = Math.cos(Math.toRadians(this.fov.getValue() / 2.0));

      return look.dotProduct(to) >= cosLimit;
   }

   private boolean isValidTarget(LivingEntity entity) {
      return this.isTargetViable(entity);
   }

   private boolean isBaseValid(LivingEntity entity) {
      if (entity == null || mc.player == null || mc.world == null) {
         return false;
      }

      if (entity == mc.player || entity instanceof ClientPlayerEntity) {
         return false;
      }

      if (entity.isRemoved() || !entity.isAlive() || entity.getHealth() <= 0.0F) {
         return false;
      }

      if (entity instanceof ArmorStandEntity || entity.isInvulnerable()) {
         return false;
      }

      if (!this.invisible.getValue() && entity.isInvisible()) {
         return false;
      }

      boolean hasArmor = entity.getArmorVisibility() > 0.0F;
      if (this.armorOnly.getValue() && !hasArmor) {
         return false;
      }

      if (entity instanceof PlayerEntity playerEntity) {
         if (!this.player.getValue()) {
            return false;
         }

         if (playerEntity.isCreative()) {
            return false;
         }

         if (!hasArmor && !this.golyPlayer.getValue()) {
            return false;
         }

         if (AntiBotModule.getInstance().isBot(playerEntity)) {
            return false;
         }

         if (!this.friend.getValue()
                 && MoluchClient.get().friendManager().isFriend(playerEntity.getName().getString())) {
            return false;
         }
      } else if (!this.mobs.getValue()) {
         return false;
      }

      return true;
   }

   private boolean isBlocked(LivingEntity entity) {
      if (mc.player == null || mc.world == null) {
         return true;
      }

      Vec3d from = mc.player.getEyePos();
      Vec3d to = entity.getEntityPos().add(0.0, (double)entity.getHeight() * 0.6, 0.0);

      HitResult result = RayTraceUtil.traceBlock(
              from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE
      );

      return result != null && result.getType() == HitResult.Type.BLOCK;
   }

   private boolean checkConditions() {
      if (mc.player == null) {
         return false;
      }

      if (this.conditions.getValue("Не целить в инвентаре ")
              && mc.currentScreen != null
              && !(mc.currentScreen instanceof ClickGuiScreen)) {
         return false;
      }

      return !this.conditions.getValue("Не целить когда ем ") || !mc.player.isUsingItem();
   }
}