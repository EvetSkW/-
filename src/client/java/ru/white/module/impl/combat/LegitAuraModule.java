package ru.white.module.impl.combat;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.MultiBoolSetting;
import ru.white.module.api.settings.impl.ButtonSetting;
import ru.white.module.impl.render.ClickGuiScreen;
import ru.white.utils.aura.RayTraceUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@ModuleInfoAnnotation(
   name = "Legit Aura",
   desc = "Легитная AttackAura для серверов с хорошим античитом",
   category = ModuleCategory.COMBAT,
   key = 71
)
@Environment(EnvType.CLIENT)
public class LegitAuraModule extends Module {
   private static final Random RANDOM = new Random();
   public static LivingEntity target;
   public final FloatSetting shakeMultiplier = new FloatSetting(
      this, "Тряска прицела", 1.0F, 0.0F, 10.0F, 0.1F
   );
   public final FloatSetting yawAssist = new FloatSetting(
      this, "Скорость по горизонтали", 60.0F, 5.0F, 360.0F, 5.0F
   );
   public final FloatSetting pitchAssist = new FloatSetting(
      this, "Скорость по вертикали", 40.0F, 5.0F, 360.0F, 5.0F
   );
   public final FloatSetting pitchOffset = new FloatSetting(
      this, "Высота наведения", 0.6F, 0.1F, 1.0F, 0.01F
   );
   public final FloatSetting attackRange = new FloatSetting(
      this, "Дистанция атаки", 3.0F, 3.0F, 6.0F, 0.1F
   );
   public final FloatSetting rotationRange = new FloatSetting(
      this, "Дистанция наведения", 3.0F, 3.0F, 12.0F, 0.1F
   );
   public final FloatSetting aimStrength = new FloatSetting(
      this, "Сила наведения", 0.4F, 0.0F, 1.0F, 0.05F
   );
   public final FloatSetting springStiffness = new FloatSetting(
      this, "Плавность", 8.0F, 1.0F, 30.0F, 0.5F
   );
   public final MultiBoolSetting targetType = new MultiBoolSetting(
      this,
      "Цели",
      new BoolSetting("Игроки", true),
      new BoolSetting("Голые (без брони)", true),
      new BoolSetting("Мобы", true),
      new BoolSetting("Животные", false),
      new BoolSetting("Невидимки", false)
   );
   public final MultiBoolSetting attackSettings = new MultiBoolSetting(
      this,
      "Атака",
      new BoolSetting("Через стены", false),
      new BoolSetting("Через игроков", false),
      new BoolSetting("Во время еды", false),
      new BoolSetting("Только оружие", false),
      new BoolSetting("Только криты", true)
   );
   public final BoolSetting smartCrits = new BoolSetting(this, "Умные криты", true)
      .setVisible(() -> this.attackSettings.getValue("Только криты"));
   public final BoolSetting noAttackInGui = new BoolSetting(this, "Не атаковать в GUI", true);
   public final BoolSetting focusOne = new BoolSetting(this, "Фокус на одной цели", true);
   public final BoolSetting sortTargets = new BoolSetting(this, "Сортировать цели", true);
   public final BoolSetting checkHitbox = new BoolSetting(this, "Атаковать только в хитбокс", true);
   public final ButtonSetting iiliilliliiliilSettings = new ButtonSetting(
      this, "Настроить Target ESP", () -> {
         if (mc.currentScreen instanceof ClickGuiScreen var0) {
            var0.openModuleSettings(AttackAura.class);
         }
      }
   );
   public final MultiBoolSetting sort = new MultiBoolSetting(
      this,
      "Сортировка по",
      new BoolSetting("Здоровью", true),
      new BoolSetting("Броне", true),
      new BoolSetting("Дистанции", true),
      new BoolSetting("Эффектам", false)
   );
   private LivingEntity currentTarget;
   private int smoothTargetId = -1;
   private float targetYaw;
   private float targetPitch;
   private Vec3d targetPos;
   private long lastShakeTime;
   private float targetVectorOffsetX;
   private float targetVectorOffsetZ;
   private float currentVectorOffsetX;
   private float currentVectorOffsetZ;
   private float assistYawVel;
   private float assistPitchVel;
   private long lastFrameNanos;

   public static LegitAuraModule get() {
      return ModuleRegistry.get(LegitAuraModule.class);
   }

   public LegitAuraModule() {
      this.sort.setVisible(() -> this.sortTargets.getValue());
   }

   @Override
   public void onEnable() {
      this.resetState();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.resetState();
      super.onDisable();
   }

   @PriorityAnnotation
   public void onUpdate(TickEvent var1) {
      if (mc.player != null && mc.world != null) {
         if (!mc.player.isAlive()) {
            this.setEnabled(false);
         } else {
            this.updateTarget();
            if (this.shouldTryAttack()) {
               this.performAttack();
            }
         }
      }
   }

   @PriorityAnnotation
   public void onDisplay(RenderContextEvent var1) {
      if (mc.player != null && mc.world != null) {
         this.applyAssist();
      }
   }

   private void updateTarget() {
      if (this.noAttackInGui.getValue() && this.isBlockedScreen()) {
         this.setTarget(null);
      } else if (this.focusOne.getValue() && this.isValidTarget(this.currentTarget)) {
         target = this.currentTarget;
      } else {
         List var1 = this.collectTargets();
         if (var1.isEmpty()) {
            this.setTarget(null);
         } else {
            if (this.sortTargets.getValue()) {
               var1.sort(Comparator.comparingDouble(this::getTargetScore));
            } else {
               var1.sort(Comparator.comparingDouble(var0 -> (double)((net.minecraft.entity.Entity)var0).distanceTo(mc.player)));
            }

            this.setTarget((LivingEntity)var1.getFirst());
         }
      }
   }

   private void setTarget(LivingEntity var1) {
      this.currentTarget = var1;
      target = var1;
   }

   private List<LivingEntity> collectTargets() {
      ArrayList var1 = new ArrayList();
      double var2 = (double)(this.rotationRange.getValue() + 0.1F);
      Box var4 = mc.player.getBoundingBox().expand(var2);

      for (LivingEntity var6 : mc.world.getEntitiesByClass(LivingEntity.class, var4, var0 -> true)) {
         if (this.isValidTarget(var6)) {
            var1.add(var6);
         }
      }

      return var1;
   }

   private boolean isValidTarget(LivingEntity var1) {
      if (var1 != null && var1 != mc.player && var1.isAlive() && var1.age >= 3 && !var1.isInvulnerable()) {
         if (var1.distanceTo(mc.player) > this.rotationRange.getValue()) {
            return false;
         } else if (!this.attackSettings.getValue("Через стены") && !this.canSee(var1)) {
            return false;
         } else {
            if (var1 instanceof TameableEntity var2
               && var2.isTamed()
               && var2.getOwner() != null
               && var2.getOwner().getUuid().equals(mc.player.getUuid())) {
               return false;
            }

            if (var1 instanceof PlayerEntity var3) {
               if (MoluchClient.get().friendManager().isFriend(var3.getName().getString())) {
                  return false;
               } else if (!this.targetType.getValue("Игроки")) {
                  return false;
               } else {
                  return !this.targetType.getValue("Голые (без брони)") && this.isNakedPlayer(var3)
                     ? false
                     : !var3.isInvisible() || this.targetType.getValue("Невидимки");
               }
            } else if (var1 instanceof AnimalEntity) {
               return this.targetType.getValue("Животные");
            } else {
               return var1 instanceof MobEntity ? this.targetType.getValue("Мобы") : false;
            }
         }
      } else {
         return false;
      }
   }

   private double getTargetScore(LivingEntity var1) {
      double var2 = 1.0;
      if (this.sort.getValue("Здоровью")) {
         var2 += (double)(var1.getHealth() + var1.getAbsorptionAmount());
      }

      if (this.sort.getValue("Броне") && var1 instanceof PlayerEntity var4) {
         var2 += (double)var4.getArmor();
      }

      if (this.sort.getValue("Дистанции")) {
         var2 += (double)var1.distanceTo(mc.player) / Math.max((double)this.rotationRange.getValue().floatValue(), 1.0);
      }

      if (this.sort.getValue("Эффектам")) {
         var2 += (double)var1.getStatusEffects().size() * 0.1;
      }

      return var2;
   }

   private boolean isNakedPlayer(PlayerEntity var1) {
      return this.isEmptyOrElytra(var1.getEquippedStack(EquipmentSlot.HEAD))
         && this.isEmptyOrElytra(var1.getEquippedStack(EquipmentSlot.CHEST))
         && this.isEmptyOrElytra(var1.getEquippedStack(EquipmentSlot.LEGS))
         && this.isEmptyOrElytra(var1.getEquippedStack(EquipmentSlot.FEET));
   }

   private boolean isEmptyOrElytra(ItemStack var1) {
      return var1.isEmpty() || var1.getItem() == Items.ELYTRA;
   }

   private boolean canSee(LivingEntity var1) {
      return mc.world
            .raycast(new RaycastContext(mc.player.getEyePos(), var1.getEyePos(), ShapeType.COLLIDER, FluidHandling.NONE, mc.player))
            .getType()
         == Type.MISS;
   }

   private void applyAssist() {
      float var1 = mc.player.getYaw();
      float var2 = mc.player.getPitch();
      if (this.currentTarget == null) {
         this.targetPos = null;
      } else {
         this.updateShakeOffsets();
         Vec3d var3 = this.currentTarget.getEntityPos().add(0.0, (double)(this.currentTarget.getHeight() * this.pitchOffset.getValue()), 0.0);
         if (this.smoothTargetId != this.currentTarget.getId()) {
            this.smoothTargetId = this.currentTarget.getId();
            this.targetPos = var3;
         } else {
            this.targetPos = this.targetPos == null ? var3 : this.targetPos.lerp(var3, 0.2000000448441151);
         }

         Vec3d var4 = mc.player.getEyePos();
         Vec3d var5 = this.targetPos.subtract(var4).add((double)this.currentVectorOffsetX, 0.0, (double)this.currentVectorOffsetZ);
         float var6 = (float)MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(var5.z, var5.x)) - 90.0);
         float var7 = (float)(-Math.toDegrees(Math.atan2(var5.y, Math.sqrt(var5.x * var5.x + var5.z * var5.z))));
         Box var8 = this.currentTarget.getBoundingBox();
         double var9 = Math.sqrt(var5.x * var5.x + var5.z * var5.z);
         float var11 = (float)(-Math.toDegrees(Math.atan2(var8.getMax(Axis.Y) - var4.y - 0.2, var9)));
         float var12 = (float)(-Math.toDegrees(Math.atan2(var8.getMin(Axis.Y) - var4.y - 0.2, var9)));
         var7 = MathHelper.clamp(var7, var11, var12);
         float var13 = MathHelper.wrapDegrees(var6 - var1);
         float var14 = MathHelper.wrapDegrees(var7 - var2);
         float var15 = this.getDeltaTime() * 20.0F;
         float var16 = MathHelper.clamp((float)Math.hypot((double)var13, (double)var14) / 4.0F, 0.0F, 1.0F);
         float var17 = this.aimStrength.getValue();
         float var18 = this.springStiffness.getValue() * var15 * var16 * var17;
         if (!(var18 <= 0.0F)) {
            float var19 = Math.max(Math.abs(var13), Math.abs(var14) * 2.0F);
            float var20 = Math.min(1.0F, var18 / Math.max(var19, 0.001F));
            var20 = Math.min(var20, Math.min(this.yawAssist.getValue(), this.pitchAssist.getValue()) * var15 / 20.0F);
            float var21 = var1 + var13 * var20;
            float var22 = var2 + var14 * var20;
            float var23 = (float)mc.player.age;
            var21 += (float)Math.sin((double)(var23 * 0.5F)) * this.shakeMultiplier.getValue() * 0.15F * var17;
            var22 += (float)Math.sin((double)(var23 * 0.4F)) * this.shakeMultiplier.getValue() * 0.08F * var17;
            var22 = MathHelper.clamp(var22, -90.0F, 90.0F);
            this.applyGcd(var1, var2, var21, var22);
            this.targetYaw = mc.player.getYaw();
            this.targetPitch = mc.player.getPitch();
         }
      }
   }

   private void applyGcd(float var1, float var2, float var3, float var4) {
      float var5 = ((Double)mc.options.getMouseSensitivity().getValue()).floatValue();
      float var6 = var5 * 0.6F + 0.2F;
      var6 = var6 * var6 * var6 * 8.0F * 0.15F;
      var6 = Math.max(var6, 0.001F);
      var3 -= (var3 - var1) % var6;
      var4 -= (var4 - var2) % var6;
      var4 = MathHelper.clamp(var4, -90.0F, 90.0F);
      mc.player.setYaw(var3);
      mc.player.setPitch(var4);
   }

   private float getDeltaTime() {
      long var1 = System.nanoTime();
      float var3;
      if (this.lastFrameNanos == 0L) {
         var3 = 0.016666668F;
      } else {
         var3 = (float)((double)(var1 - this.lastFrameNanos) / 1.0E9);
         var3 = Math.min(var3, 0.05F);
      }

      this.lastFrameNanos = var1;
      return var3;
   }

   private static float expDecay(float var0, float var1, float var2, float var3) {
      return var1 + (var0 - var1) * (float)Math.exp((double)(-var2 * var3));
   }

   private void updateShakeOffsets() {
      float var1 = 0.0F;
      float var2 = 0.33F;
      long var3 = ThreadLocalRandom.current().nextLong(60L, 180L);
      long var5 = System.currentTimeMillis();
      if ((float)(var5 - this.lastShakeTime) >= (float)var3 + (RANDOM.nextFloat() * 2.0F - 1.0F)) {
         this.targetVectorOffsetX = generateRandomOffset(0.0F);
         this.targetVectorOffsetZ = generateRandomOffset(0.0F);
         this.lastShakeTime = var5;
      }

      this.currentVectorOffsetX = MathHelper.lerp(0.33F, this.currentVectorOffsetX, this.targetVectorOffsetX);
      this.currentVectorOffsetZ = MathHelper.lerp(0.33F, this.currentVectorOffsetZ, this.targetVectorOffsetZ);
   }

   private static float generateRandomOffset(float var0) {
      return (RANDOM.nextFloat() * 2.0F - 1.0F) * var0;
   }

   private boolean shouldTryAttack() {
      if (this.currentTarget == null || !this.isValidTarget(this.currentTarget)) {
         return false;
      } else if (this.noAttackInGui.getValue() && this.isBlockedScreen()) {
         return false;
      } else if (mc.player.distanceTo(this.currentTarget) > this.attackRange.getValue()) {
         return false;
      } else if (this.attackSettings.getValue("Только оружие") && !this.isHoldingWeapon()) {
         return false;
      } else if (!this.attackSettings.getValue("Во время еды") && mc.player.isUsingItem() && mc.player.getActiveItem().getItem() != Items.SHIELD) {
         return false;
      } else {
         return mc.player.getAttackCooldownProgress(0.5F) < 1.0F ? false : !this.checkHitbox.getValue() || this.isAimingAtTarget();
      }
   }

   private boolean isAimingAtTarget() {
      if (this.currentTarget == null) {
         return false;
      } else {
         boolean var1 = RayTraceUtil.rayTraceEntity(
            mc.player.getYaw(), mc.player.getPitch(), (double)this.attackRange.getValue().floatValue(), this.currentTarget
         );
         if (var1) {
            return true;
         } else {
            Vec3d var2 = mc.player.getEyePos();
            Vec3d var3 = mc.player.getRotationVec(1.0F);
            Box var4 = this.currentTarget.getBoundingBox().expand(0.2);
            double var5 = 0.0;
            double var7 = (double)this.attackRange.getValue().floatValue();
            double[] var9 = new double[]{var2.x, var2.y, var2.z};
            double[] var10 = new double[]{var3.x, var3.y, var3.z};
            double[] var11 = new double[]{var4.minX, var4.minY, var4.minZ};
            double[] var12 = new double[]{var4.maxX, var4.maxY, var4.maxZ};

            for (int var13 = 0; var13 < 3; var13++) {
               if (Math.abs(var10[var13]) < 1.0E-6) {
                  if (var9[var13] < var11[var13] || var9[var13] > var12[var13]) {
                     return false;
                  }
               } else {
                  double var14 = (var11[var13] - var9[var13]) / var10[var13];
                  double var16 = (var12[var13] - var9[var13]) / var10[var13];
                  if (var14 > var16) {
                     double var18 = var14;
                     var14 = var16;
                     var16 = var18;
                  }

                  var5 = Math.max(var5, var14);
                  var7 = Math.min(var7, var16);
                  if (var5 > var7) {
                     return false;
                  }
               }
            }

            return var5 <= (double)this.attackRange.getValue().floatValue() && var7 >= 0.0;
         }
      }
   }

   private void performAttack() {
      if (!this.attackSettings.getValue("Только криты") || !this.smartCrits.getValue() || !mc.player.isOnGround() && !(mc.player.fallDistance <= 0.0)) {
         mc.interactionManager.attackEntity(mc.player, this.currentTarget);
         mc.player.swingHand(Hand.MAIN_HAND);
      }
   }

   private boolean isHoldingWeapon() {
      return mc.player.getMainHandStack().get(DataComponentTypes.WEAPON) != null;
   }

   private boolean isBlockedScreen() {
      return mc.currentScreen != null && !(mc.currentScreen instanceof ClickGuiScreen);
   }

   private void resetState() {
      this.currentTarget = null;
      target = null;
      this.smoothTargetId = -1;
      this.targetPos = null;
      this.lastShakeTime = 0L;
      this.lastFrameNanos = 0L;
      this.targetVectorOffsetX = 0.0F;
      this.targetVectorOffsetZ = 0.0F;
      this.currentVectorOffsetX = 0.0F;
      this.currentVectorOffsetZ = 0.0F;
      this.assistYawVel = 0.0F;
      this.assistPitchVel = 0.0F;
      if (mc.player != null) {
         this.targetYaw = mc.player.getYaw();
         this.targetPitch = mc.player.getPitch();
      }
   }

   public LivingEntity getCurrentTarget() {
      return this.currentTarget;
   }

   public float getTargetYaw() {
      return this.targetYaw;
   }

   public float getTargetPitch() {
      return this.targetPitch;
   }
}

