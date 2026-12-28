package ru.white.manager;

import ru.white.MoluchClient;
import ru.white.module.impl.combat.AttackAura;
import ru.white.module.impl.combat.CriticalsModule;
import ru.white.utils.aura.CombatUtils;
import ru.white.utils.player.PlayerState;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class CatCompanionController {
   private static final MinecraftClient MC = MinecraftClient.getInstance();

   // насколько должен уйти игрок, чтобы питомец сменил точку
   private static final double ANCHOR_REFRESH_DIST = 0.6;
   // минимальная скорость, чтобы считать направление движения
   private static final double MOVE_YAW_MIN_SPEED = 0.035;

   private Vec3d prevPos;
   private Vec3d pos;
   private Vec3d lastPlayerPos;
   private Vec3d motion = Vec3d.ZERO;
   private Vec3d smoothVel = Vec3d.ZERO;
   private float smoothBody;
   private float smoothHeadYaw;
   private float smoothHeadPitch;
   private float prevBody;
   private float prevHeadYaw;
   private float prevHeadPitch;
   private float prevLimbSwing;
   private float prevLimbSwingAmount;
   private boolean laying;
   private long lastMoveTime = System.currentTimeMillis();
   private CatCompanionController.MoluchClient attackPhase = CatCompanionController.MoluchClient.RUNNING_FORWARD;
   private Vec3d attackStrikeTarget;
   private boolean jumpedThisPhase;
   private int attackTargetId = -1;
   public float limbSwingAmount;
   public float limbSwing;
   private ClientPlayerEntity entity;
   private LivingEntity attackTarget;
   private boolean hugTarget;
   private boolean orbitTarget;
   private boolean pounceTarget;
   private double orbitAngle;
   private int orbitDirection = 1;
   private CatCompanionController.iiliilliliilliliilliliillilliililliililiililli pouncePhase = CatCompanionController.iiliilliliilliliilliliillilliililliililiililli.IDLE;
   private Vec3d pounceStrike;
   private int pounceTicks;
   private int pounceCooldown;
   private boolean pounceArmed = true;
   private long lastCooldownElapsed;

   // --- позиция следования ---
   private String followPosition = "Сзади";
   private double followDistance = 1.6;
   private boolean repositioning;

   // --- направление ДВИЖЕНИЯ игрока (не камеры) ---
   private float moveYaw;
   private boolean moveYawValid;

   // --- зафиксированная точка в мире ---
   private Vec3d stayAnchor;
   private Vec3d stayAnchorBase;
   private String stayAnchorMode;
   private double stayAnchorDist;

   // --- телепорт при застревании ---
   private double stuckTeleportSeconds = 10.0;
   private long farSince = 0L;

   public void setEntity(ClientPlayerEntity var1) {
      this.entity = var1;
      this.farSince = 0L;
      this.repositioning = false;
      this.stayAnchor = null;
      this.stayAnchorBase = null;
      this.moveYawValid = false;
      if (var1 != null) {
         this.moveYaw = var1.getYaw();
      }
   }

   public void setFollowPosition(String var1) {
      if (var1 != null && !var1.equals(this.followPosition)) {
         this.followPosition = var1;
         this.repositioning = false;
      }
   }

   public void setFollowDistance(double var1) {
      this.followDistance = Math.max(0.5, var1);
   }

   public void setStuckTeleportSeconds(double var1) {
      this.stuckTeleportSeconds = Math.max(0.0, var1);
      if (this.stuckTeleportSeconds <= 0.0) {
         this.farSince = 0L;
      }
   }

   public void setHugTarget(boolean var1) {
      this.hugTarget = var1;
   }

   public void setOrbitTarget(boolean var1) {
      this.orbitTarget = var1;
   }

   public void setPounceTarget(boolean var1) {
      this.pounceTarget = var1;
   }

   public void setAttackTarget(LivingEntity var1) {
      if (var1 == null) {
         this.clearAttackTarget();
      } else {
         int var2 = var1.getId();
         if (var2 != this.attackTargetId) {
            this.attackTarget = var1;
            this.attackTargetId = var2;
            this.attackPhase = CatCompanionController.MoluchClient.RUNNING_FORWARD;
            this.attackStrikeTarget = null;
            this.jumpedThisPhase = false;
            this.resetPounce();
            this.resetOrbit();
         }
      }
   }

   public void onUpdate(boolean var1) {
      this.onUpdate(var1, 20.0);
   }

   public void onUpdate(boolean var1, double var2) {
      if (this.entity != null && MC.world != null) {
         Vec3d var4 = this.entity.getEntityPos();
         this.updateMoveYaw();
         if (this.pos == null) {
            this.pos = var4;
            this.prevPos = this.pos;
            this.lastPlayerPos = var4;
            this.capturePrev();
         } else {
            this.prevPos = this.pos;
            this.capturePrev();
            double var5 = this.pos.distanceTo(var4);
            boolean var7 = this.lastPlayerPos != null && this.lastPlayerPos.distanceTo(var4) > 10.0;
            this.lastPlayerPos = var4;
            if (!(var5 > var2) && !var7) {
               boolean var9 = this.isSolidBox(this.pos.x, this.pos.y - 0.1, this.pos.z, 0.25);
               if (!var9) {
                  this.motion = this.motion.add(0.0, -0.078, 0.0);
               } else if (this.motion.y < 0.0) {
                  this.motion = new Vec3d(this.motion.x, 0.0, this.motion.z);
               }

               if (this.attackTarget != null
                       && (
                       !this.attackTarget.isAlive()
                               || this.attackTarget.isRemoved()
                               || var4.distanceTo(this.attackTarget.getEntityPos()) > 5.0
                               || this.pos.distanceTo(this.attackTarget.getEntityPos()) > 14.0
               )) {
                  this.clearAttackTarget();
               }

               if (this.attackTarget != null) {
                  if (this.pounceTarget) {
                     this.handlePounceMode(var9);
                  } else {
                     if (this.hugTarget) {
                        this.handleHugMode();
                        return;
                     }

                     if (this.orbitTarget) {
                        this.handleOrbitMode();
                     } else {
                        this.handleAttackMode(var9);
                     }
                  }
               } else {
                  this.handleStay();
               }

               this.motion = new Vec3d(this.motion.x * 0.88, this.motion.y, this.motion.z * 0.88);
               this.pos = this.moveWithCollision(this.pos, this.motion);
               this.handleRotation();
               this.updateLimbs();
               this.resolveStuck();
               this.tickStuckTeleport();
               if (this.motion.horizontalLengthSquared() > 4.0E-4 || this.attackTarget != null) {
                  this.lastMoveTime = System.currentTimeMillis();
               }

               this.laying = System.currentTimeMillis() - this.lastMoveTime > 2500L;
            } else {
               this.teleportToAnchor();
            }
         }
      }
   }

   private void capturePrev() {
      this.prevBody = this.smoothBody;
      this.prevHeadYaw = this.smoothHeadYaw;
      this.prevHeadPitch = this.smoothHeadPitch;
      this.prevLimbSwing = this.limbSwing;
      this.prevLimbSwingAmount = this.limbSwingAmount;
   }

   // ============================================================
   //  Направление считаем от VELOCITY, поворот камеры игнорируем
   // ============================================================
   private void updateMoveYaw() {
      Vec3d var1 = this.entity.getVelocity();
      double var2 = Math.hypot(var1.x, var1.z);
      if (var2 > MOVE_YAW_MIN_SPEED) {
         float var4 = (float)Math.toDegrees(Math.atan2(-var1.x, var1.z));
         if (!this.moveYawValid) {
            this.moveYaw = var4;
            this.moveYawValid = true;
         } else {
            this.moveYaw = this.moveYaw + MathHelper.wrapDegrees(var4 - this.moveYaw) * 0.25F;
         }
      }
   }

   private float anchorYaw() {
      return this.moveYawValid ? this.moveYaw : this.entity.getYaw();
   }

   private Vec3d computeAnchor() {
      Vec3d var1 = this.entity.getEntityPos();
      double var2 = Math.toRadians((double)this.anchorYaw());
      double var4 = Math.sin(var2);
      double var6 = Math.cos(var2);
      double var8;
      double var10;
      switch (this.followPosition) {
         case "Слева":
            var8 = var6;
            var10 = var4;
            break;
         case "Справа":
            var8 = -var6;
            var10 = -var4;
            break;
         default:
            var8 = var4;
            var10 = -var6;
            break;
      }

      return new Vec3d(var1.x + var8 * this.followDistance, var1.y, var1.z + var10 * this.followDistance);
   }

   private void refreshAnchor() {
      this.stayAnchor = this.computeAnchor();
      this.stayAnchorBase = this.entity.getEntityPos();
      this.stayAnchorMode = this.followPosition;
      this.stayAnchorDist = this.followDistance;
   }

   private Vec3d stayAnchor() {
      Vec3d var1 = this.entity.getEntityPos();
      boolean var3 = this.stayAnchor == null
              || this.stayAnchorBase == null
              || !this.followPosition.equals(this.stayAnchorMode)
              || Math.abs(this.followDistance - this.stayAnchorDist) > 0.001
              || Math.hypot(var1.x - this.stayAnchorBase.x, var1.z - this.stayAnchorBase.z) > ANCHOR_REFRESH_DIST;
      if (var3) {
         this.refreshAnchor();
      }

      return this.stayAnchor;
   }

   private void handleStay() {
      Vec3d var1 = this.stayAnchor();
      Vec3d var2 = var1.subtract(this.pos);
      double var3 = Math.hypot(var2.x, var2.z);
      double var5 = this.repositioning ? 0.3 : 0.75;
      if (var3 > var5) {
         this.repositioning = true;
         Vec3d var7 = new Vec3d(var2.x / var3, 0.0, var2.z / var3);
         double var8 = Math.min(0.46, 0.16 + var3 * 0.24);
         this.smoothVel = lerp(this.smoothVel, var7.multiply(var8), 0.2);
         this.motion = new Vec3d(this.smoothVel.x, this.motion.y, this.smoothVel.z);
      } else {
         this.repositioning = false;
         this.smoothVel = Vec3d.ZERO;
         this.motion = new Vec3d(0.0, this.motion.y, 0.0);
      }
   }

   // ============================================================
   //  Если питомец далеко 10 секунд — возвращаем к игроку
   // ============================================================
   private void tickStuckTeleport() {
      if (this.stuckTeleportSeconds <= 0.0 || this.entity == null || this.pos == null) {
         this.farSince = 0L;
         return;
      }

      Vec3d var1 = this.entity.getEntityPos();
      double var2 = Math.hypot(var1.x - this.pos.x, var1.z - this.pos.z);
      double var4 = this.attackTarget != null ? 8.0 : Math.max(4.0, this.followDistance + 2.5);
      long var6 = System.currentTimeMillis();
      if (var2 <= var4) {
         this.farSince = 0L;
         return;
      }

      if (this.farSince == 0L) {
         this.farSince = var6;
         return;
      }

      if (var6 - this.farSince >= (long)(this.stuckTeleportSeconds * 1000.0)) {
         this.teleportToAnchor();
      }
   }

   private void teleportToAnchor() {
      this.refreshAnchor();
      Vec3d var1 = this.findSafeSpot(this.stayAnchor);
      this.pos = var1;
      this.prevPos = var1;
      this.motion = Vec3d.ZERO;
      this.smoothVel = Vec3d.ZERO;
      this.farSince = 0L;
      this.repositioning = false;
      this.lastMoveTime = System.currentTimeMillis();
      this.laying = false;
   }

   private Vec3d findSafeSpot(Vec3d var1) {
      if (this.isSpotFree(var1)) {
         return var1;
      }

      double[][] var2 = new double[][]{
              {0.8, 0.0}, {-0.8, 0.0}, {0.0, 0.8}, {0.0, -0.8},
              {0.8, 0.8}, {-0.8, -0.8}, {0.8, -0.8}, {-0.8, 0.8}
      };

      for (double[] var5 : var2) {
         Vec3d var6 = new Vec3d(var1.x + var5[0], var1.y, var1.z + var5[1]);
         if (this.isSpotFree(var6)) {
            return var6;
         }
      }

      for (double var8 = 1.0; var8 <= 2.0; var8 += 1.0) {
         Vec3d var9 = new Vec3d(var1.x, var1.y + var8, var1.z);
         if (this.isSpotFree(var9)) {
            return var9;
         }
      }

      Vec3d var10 = this.entity.getEntityPos();
      return new Vec3d(var10.x, var10.y, var10.z);
   }

   private boolean isSpotFree(Vec3d var1) {
      return !this.isSolidBox(var1.x, var1.y + 0.05, var1.z, 0.28)
              && !this.isSolidBox(var1.x, var1.y + 1.0, var1.z, 0.28);
   }

   private void resolveStuck() {
      if (this.pos == null || MC.world == null) {
         return;
      }

      if (!this.isSolidBox(this.pos.x, this.pos.y + 0.05, this.pos.z, 0.28)) {
         return;
      }

      for (double var1 = 0.25; var1 <= 2.0; var1 += 0.25) {
         double var3 = this.pos.y + var1;
         if (!this.isSolidBox(this.pos.x, var3 + 0.05, this.pos.z, 0.28)
                 && !this.isSolidBox(this.pos.x, var3 + 1.0, this.pos.z, 0.28)) {
            this.pos = new Vec3d(this.pos.x, var3, this.pos.z);
            this.prevPos = this.pos;
            this.motion = new Vec3d(this.motion.x, 0.0, this.motion.z);
            return;
         }
      }
   }

   private void clearAttackTarget() {
      this.attackTarget = null;
      this.attackTargetId = -1;
      this.attackStrikeTarget = null;
      this.attackPhase = CatCompanionController.MoluchClient.RUNNING_FORWARD;
      this.jumpedThisPhase = false;
      this.resetPounce();
   }

   private void resetPounce() {
      this.pouncePhase = CatCompanionController.iiliilliliilliliilliliillilliililliililiililli.IDLE;
      this.pounceStrike = null;
      this.pounceTicks = 0;
      this.pounceCooldown = 0;
      this.pounceArmed = true;
      this.lastCooldownElapsed = 0L;
   }

   private void handleAttackMode(boolean var1) {
      Vec3d var2 = this.attackTarget.getEntityPos();
      if (this.attackStrikeTarget == null) {
         Vec3d var3 = var2.subtract(this.pos).normalize();
         this.attackStrikeTarget = this.attackPhase == CatCompanionController.MoluchClient.RUNNING_FORWARD
                 ? var2.add(var3.multiply(0.5))
                 : var2.subtract(var3.multiply(0.5));
      }

      if (!this.jumpedThisPhase && var1) {
         this.motion = new Vec3d(this.motion.x, 0.22, this.motion.z);
         this.jumpedThisPhase = true;
      }

      Vec3d var4 = this.attackStrikeTarget.subtract(this.pos);
      if (var4.horizontalLength() < 0.2) {
         this.attackPhase = this.attackPhase == CatCompanionController.MoluchClient.RUNNING_FORWARD
                 ? CatCompanionController.MoluchClient.RUNNING_BACK
                 : CatCompanionController.MoluchClient.RUNNING_FORWARD;
         this.jumpedThisPhase = false;
         this.attackStrikeTarget = null;
      } else {
         this.smoothVel = lerp(this.smoothVel, var4.normalize().multiply(0.46), 0.2);
         this.motion = new Vec3d(this.smoothVel.x, this.motion.y, this.smoothVel.z);
      }
   }

   private void handlePounceMode(boolean var1) {
      long var2 = (long)CombatUtils.msCooldownReach();
      if (var2 < this.lastCooldownElapsed - 100L) {
         this.pounceArmed = true;
      }

      this.lastCooldownElapsed = var2;
      if (this.pounceCooldown > 0) {
         this.pounceCooldown--;
      }

      switch (this.pouncePhase) {
         case IDLE:
            this.handleStay();
            if (var1 && this.pounceCooldown == 0 && this.pounceArmed && this.isCritIncoming()) {
               Vec3d var9 = this.attackTarget.getEntityPos();
               Vec3d var11 = var9.subtract(this.pos);
               double var6 = Math.hypot(var11.x, var11.z);
               var11 = var6 > 0.01
                       ? new Vec3d(var11.x / var6, 0.0, var11.z / var6)
                       : new Vec3d(-Math.sin(Math.toRadians((double)this.entity.getYaw())), 0.0, Math.cos(Math.toRadians((double)this.entity.getYaw())));
               this.pounceStrike = var9.subtract(var11.multiply(0.35));
               this.pounceTicks = 0;
               this.pouncePhase = CatCompanionController.iiliilliliilliliilliliillilliililliililiililli.LEAP_IN;
               this.pounceArmed = false;
               this.leapTowards(this.pounceStrike, var1);
            }
            break;
         case LEAP_IN:
            this.pounceTicks++;
            Vec3d var8 = this.pounceStrike.subtract(this.pos);
            double var10 = Math.hypot(var8.x, var8.z);
            if (var10 < 0.4) {
               this.pounceStrike = this.entity.getEntityPos();
               this.pounceTicks = 0;
               this.pouncePhase = CatCompanionController.iiliilliliilliliilliliillilliililliililiililli.LEAP_OUT;
               this.leapTowards(this.pounceStrike, var1);
            } else if (this.pounceTicks > 14) {
               this.pouncePhase = CatCompanionController.iiliilliliilliliilliliillilliililliililiililli.IDLE;
               this.pounceCooldown = 5;
            } else if (var1 && this.motion.y <= 0.0) {
               this.leapTowards(this.pounceStrike, true);
            }
            break;
         case LEAP_OUT:
            this.pounceTicks++;
            this.pounceStrike = this.entity.getEntityPos();
            Vec3d var4 = this.pounceStrike.subtract(this.pos);
            double var5 = Math.hypot(var4.x, var4.z);
            if (var5 < 0.5) {
               this.pouncePhase = CatCompanionController.iiliilliliilliliilliliillilliililliililiililli.IDLE;
               this.pounceCooldown = 5;
               this.smoothVel = Vec3d.ZERO;
            } else if (this.pounceTicks > 14) {
               this.pouncePhase = CatCompanionController.iiliilliliilliliilliliillilliililliililiililli.IDLE;
               this.pounceCooldown = 5;
            } else if (var1 && this.motion.y <= 0.0) {
               this.leapTowards(this.pounceStrike, true);
            }
      }
   }

   private void leapTowards(Vec3d var1, boolean var2) {
      Vec3d var3 = var1.subtract(this.pos);
      double var4 = Math.hypot(var3.x, var3.z);
      Vec3d var6 = var4 > 0.01 ? new Vec3d(var3.x / var4, 0.0, var3.z / var4) : Vec3d.ZERO;
      double var7 = MathHelper.clamp(0.3 + var4 * 0.14, 0.35, 0.85);
      double var9 = var2 ? 0.36 : Math.max(this.motion.y, 0.15);
      this.motion = new Vec3d(var6.x * var7, var9, var6.z * var7);
      this.smoothVel = new Vec3d(var6.x * var7, 0.0, var6.z * var7);
      this.lastMoveTime = System.currentTimeMillis();
      this.laying = false;
   }

   private boolean isCritIncoming() {
      if (MC.player == null) {
         return false;
      } else if (!CombatUtils.msCooldownReached(-400L)) {
         return false;
      } else if (PlayerState.isPlayerInCriticalState()) {
         return true;
      } else if (!this.entity.isOnGround()) {
         return false;
      } else {
         AttackAura var1 = AttackAura.get();
         if (var1 != null && var1.isEnabled() && Boolean.TRUE.equals(var1.others.getValue("Умные криты"))) {
            return true;
         } else {
            CriticalsModule var2 = CriticalsModule.getInstance();
            return var2 != null && var2.isEnabled();
         }
      }
   }

   private void handleHugMode() {
      Vec3d var1 = this.attackTarget.getEntityPos();
      double var2 = this.pos.distanceTo(var1);
      if (var2 > 0.3) {
         Vec3d var4 = var1.subtract(this.pos).normalize();
         this.pos = this.pos.add(var4.multiply(Math.min(var2, 0.55)));
      } else {
         this.pos = var1;
      }

      this.motion = Vec3d.ZERO;
      this.smoothVel = Vec3d.ZERO;
      this.smoothBody += 18.0F;
      this.smoothHeadYaw = this.smoothHeadYaw + (0.0F - this.smoothHeadYaw) * 0.3F;
      this.smoothHeadPitch = this.smoothHeadPitch + (0.0F - this.smoothHeadPitch) * 0.3F;
      this.limbSwingAmount = this.limbSwingAmount + (1.0F - this.limbSwingAmount) * 0.3F;
      this.limbSwing = this.limbSwing + this.limbSwingAmount;
      this.laying = false;
      this.lastMoveTime = System.currentTimeMillis();
   }

   private void handleOrbitMode() {
      Vec3d var1 = this.attackTarget.getEntityPos();
      double var2 = Math.max(1.3, (double)this.attackTarget.getWidth() * 1.7);
      double var4 = Math.hypot(var1.x - this.pos.x, var1.z - this.pos.z);
      if (var4 > var2 * 2.2) {
         this.orbitAngle = Math.toDegrees(Math.atan2(this.pos.z - var1.z, this.pos.x - var1.x));
         Vec3d var13 = new Vec3d(var1.x - this.pos.x, 0.0, var1.z - this.pos.z).normalize();
         this.smoothVel = lerp(this.smoothVel, var13.multiply(0.46), 0.2);
         this.motion = new Vec3d(this.smoothVel.x, this.motion.y, this.smoothVel.z);
      } else {
         this.orbitAngle = this.orbitAngle + 11.0 * (double)this.orbitDirection;
         double var6 = Math.toRadians(this.orbitAngle);
         Vec3d var8 = new Vec3d(var1.x + Math.cos(var6) * var2, var1.y, var1.z + Math.sin(var6) * var2);
         Vec3d var9 = var8.subtract(this.pos);
         double var10 = Math.hypot(var9.x, var9.z);
         if (var10 > 0.08) {
            Vec3d var12 = new Vec3d(var9.x / var10, 0.0, var9.z / var10).multiply(Math.min(0.55, 0.22 + var10 * 0.5));
            this.smoothVel = lerp(this.smoothVel, var12, 0.3);
         } else {
            Vec3d var14 = new Vec3d(-Math.sin(var6), 0.0, Math.cos(var6)).multiply(0.34 * (double)this.orbitDirection);
            this.smoothVel = lerp(this.smoothVel, var14, 0.3);
         }

         this.motion = new Vec3d(this.smoothVel.x, this.motion.y, this.smoothVel.z);
      }
   }

   private void resetOrbit() {
      this.orbitDirection = Math.random() < 0.5 ? 1 : -1;
      if (this.attackTarget != null && this.pos != null) {
         Vec3d var1 = this.attackTarget.getEntityPos();
         this.orbitAngle = Math.toDegrees(Math.atan2(this.pos.z - var1.z, this.pos.x - var1.x));
      } else {
         this.orbitAngle = 0.0;
      }
   }

   private void handleRotation() {
      float var1 = this.smoothBody;
      if (Math.hypot(this.motion.x, this.motion.z) > 0.08) {
         var1 = (float)Math.toDegrees(Math.atan2(-this.motion.x, this.motion.z));
      } else {
         Object var2 = this.attackTarget != null ? this.attackTarget : this.entity;
         if (var2 != null) {
            Vec3d var3 = ((net.minecraft.entity.Entity)var2).getEntityPos().subtract(this.pos);
            if (Math.hypot(var3.x, var3.z) > 0.01) {
               var1 = (float)Math.toDegrees(Math.atan2(-var3.x, var3.z));
            }
         }
      }

      this.smoothBody = this.smoothBody + MathHelper.wrapDegrees(var1 - this.smoothBody) * (this.attackTarget != null ? 0.35F : 0.2F);
      Vec3d var13 = this.attackTarget != null
              ? this.attackTarget.getEyePos()
              : (MC.player != null ? MC.player.getEyePos() : MC.gameRenderer.getCamera().getCameraPos());
      Vec3d var14 = this.pos.add(0.0, 0.55, 0.0);
      double var4 = var13.x - var14.x;
      double var6 = var13.y - var14.y;
      double var8 = var13.z - var14.z;
      float var10 = (float)Math.toDegrees(Math.atan2(-var4, var8));
      float var11 = (float)(-Math.toDegrees(Math.atan2(var6, Math.hypot(var4, var8))));
      float var12 = MathHelper.wrapDegrees(var10 - this.smoothBody);
      var12 = MathHelper.clamp(var12, this.laying ? -90.0F : -70.0F, this.laying ? 90.0F : 70.0F);
      var11 = MathHelper.clamp(var11, -30.0F, 30.0F);
      this.smoothHeadYaw = this.smoothHeadYaw + (var12 - this.smoothHeadYaw) * 0.18F;
      this.smoothHeadPitch = this.smoothHeadPitch + (var11 - this.smoothHeadPitch) * 0.18F;
   }

   private void updateLimbs() {
      float var1 = Math.min((float)this.motion.horizontalLength() * 4.0F, 1.0F);
      this.limbSwingAmount = this.limbSwingAmount + (var1 - this.limbSwingAmount) * 0.3F;
      this.limbSwing = this.limbSwing + this.limbSwingAmount;
   }

   private Vec3d moveWithCollision(Vec3d var1, Vec3d var2) {
      double var3 = var1.x;
      double var5 = var1.y + var2.y;
      double var7 = var1.z;
      if (var2.y < 0.0) {
         double var9 = this.findGroundBelow(var3, var1.y, var7);
         if (var9 != Double.NEGATIVE_INFINITY && var5 < var9) {
            var5 = var9;
            this.motion = new Vec3d(this.motion.x, 0.0, this.motion.z);
         }
      }

      double var15 = var3 + var2.x;
      if (this.isSolidBox(var15, var5 + 0.01, var7, 0.3)) {
         if (!this.isSolidBox(var15, var5 + 1.02, var7, 0.3) && !this.isSolidBox(var15, var5 + 1.5, var7, 0.3)) {
            this.motion = new Vec3d(this.motion.x, Math.max(this.motion.y, 0.18), this.motion.z);
         } else {
            var15 = var3;
            this.motion = new Vec3d(0.0, this.motion.y, this.motion.z);
         }
      }

      double var11 = var7 + var2.z;
      if (this.isSolidBox(var15, var5 + 0.01, var11, 0.3)) {
         if (!this.isSolidBox(var15, var5 + 1.02, var11, 0.3) && !this.isSolidBox(var15, var5 + 1.5, var11, 0.3)) {
            this.motion = new Vec3d(this.motion.x, Math.max(this.motion.y, 0.18), this.motion.z);
         } else {
            var11 = var7;
            this.motion = new Vec3d(this.motion.x, this.motion.y, 0.0);
         }
      }

      double var13 = this.findGroundBelow(var15, var5 + 0.3, var11);
      if (var13 != Double.NEGATIVE_INFINITY && var5 < var13) {
         var5 += Math.min(var13 - var5, 0.15);
         if (this.motion.y < 0.0) {
            this.motion = new Vec3d(this.motion.x, 0.0, this.motion.z);
         }
      }

      return new Vec3d(var15, var5, var11);
   }

   private double findGroundBelow(double var1, double var3, double var5) {
      if (MC.world == null) {
         return Double.NEGATIVE_INFINITY;
      } else {
         for (double var7 = 0.0; var7 <= 4.0; var7 += 0.5) {
            BlockPos var9 = BlockPos.ofFloored(var1, var3 - var7 - 0.1, var5);
            if (!MC.world.getBlockState(var9).getCollisionShape(MC.world, var9).isEmpty()) {
               return (double)var9.getY() + 1.0;
            }
         }

         return Double.NEGATIVE_INFINITY;
      }
   }

   private boolean isSolidBox(double var1, double var3, double var5, double var7) {
      if (MC.world == null) {
         return false;
      } else {
         for (double var12 : new double[]{-var7, 0.0, var7}) {
            for (double var17 : new double[]{-var7, 0.0, var7}) {
               BlockPos var19 = BlockPos.ofFloored(var1 + var12, var3, var5 + var17);
               if (!MC.world.getBlockState(var19).getCollisionShape(MC.world, var19).isEmpty()) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   private static Vec3d lerp(Vec3d var0, Vec3d var1, double var2) {
      return new Vec3d(
              MathHelper.lerp(var2, var0.x, var1.x),
              MathHelper.lerp(var2, var0.y, var1.y),
              MathHelper.lerp(var2, var0.z, var1.z)
      );
   }

   private static float lerpAngle(float var0, float var1, float var2) {
      return var0 + MathHelper.wrapDegrees(var1 - var0) * var2;
   }

   public Vec3d getPos(float var1) {
      return this.prevPos != null && this.pos != null ? lerp(this.prevPos, this.pos, (double)var1) : Vec3d.ZERO;
   }

   public float getBodyYaw(float var1) {
      return lerpAngle(this.prevBody, this.smoothBody, var1);
   }

   public float getHeadYaw(float var1) {
      return lerpAngle(this.prevHeadYaw, this.smoothHeadYaw, var1);
   }

   public float getHeadPitch(float var1) {
      return (float)MathHelper.lerp((double)var1, (double)this.prevHeadPitch, (double)this.smoothHeadPitch);
   }

   public float getLimbSwing(float var1) {
      return (float)MathHelper.lerp((double)var1, (double)this.prevLimbSwing, (double)this.limbSwing);
   }

   public float getLimbSwingAmount(float var1) {
      return (float)MathHelper.lerp((double)var1, (double)this.prevLimbSwingAmount, (double)this.limbSwingAmount);
   }

   public float getBodyYaw() {
      return this.smoothBody;
   }

   public float getHeadYaw() {
      return this.smoothHeadYaw;
   }

   public float getHeadPitch() {
      return this.smoothHeadPitch;
   }

   public boolean isLaying() {
      return this.laying;
   }

   public boolean isAirborne() {
      return this.pos != null && !this.isSolidBox(this.pos.x, this.pos.y - 0.12, this.pos.z, 0.25);
   }

   @Environment(EnvType.CLIENT)
   static enum iiliilliliilliliilliliillilliililliililiililli {
      IDLE,
      LEAP_IN,
      LEAP_OUT;
   }

   @Environment(EnvType.CLIENT)
   static enum MoluchClient {
      RUNNING_FORWARD,
      RUNNING_BACK;
   }
}