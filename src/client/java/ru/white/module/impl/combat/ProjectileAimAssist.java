package ru.white.module.impl.combat;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.RotationState;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.MultiBoolSetting;
import ru.white.module.api.settings.impl.ButtonSetting;
import ru.white.module.impl.render.ClickGuiScreen;
import ru.white.module.impl.render.TargetEspModule;
import ru.white.utils.TargetESP;

import java.util.Arrays;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

@ModuleInfoAnnotation(
   name = "Projectile Helper",
   desc = "Помогает целиться из лука и трезубца с учётом движения цели",
   category = ModuleCategory.COMBAT
)
@Environment(EnvType.CLIENT)
public class ProjectileAimAssist extends Module {
   public final FloatSetting range;
   public final BoolSetting throughWalls;
   public final MultiBoolSetting targetType;
   public final BoolSetting friendsSet;
   public final BoolSetting onlyWhenUsing;
   public final FloatSetting smoothH;
   public final FloatSetting smoothV;
   public final FloatSetting predictMult;
   public final ButtonSetting iiliilliliiliilSettings;
   private final Vec3[] motionSamples = new Vec3[5];
   private LivingEntity target;
   private LivingEntity candidate;
   private int candidateTicks;
   private int sampleIndex;
   public static LivingEntity publicTarget;

   public ProjectileAimAssist() {
      this.range = new FloatSetting(this, "Дальность", 80.0F, 10.0F, 120.0F, 5.0F);
      this.throughWalls = new BoolSetting(this, "Наводить за стеной", false);
      this.targetType = new MultiBoolSetting(
         this,
         "Цели",
         new BoolSetting("Игроки", true),
         new BoolSetting("Голые (без брони)", true),
         new BoolSetting("Мобы", false),
         new BoolSetting("Животные", false),
         new BoolSetting("Невидимки", false)
      );
      this.friendsSet = new BoolSetting(this, "Атаковать друзей", false);
      this.onlyWhenUsing = new BoolSetting(this, "Только при зарядке", true);
      this.smoothH = new FloatSetting(this, "Плавность горизонталь", 0.15F, 0.01F, 1.0F, 0.01F);
      this.smoothV = new FloatSetting(this, "Плавность вертикаль", 0.15F, 0.01F, 1.0F, 0.01F);
      this.predictMult = new FloatSetting(this, "Сила предикта", 1.0F, 0.0F, 2.0F, 0.05F);
      this.iiliilliliiliilSettings = new ButtonSetting(this, "Настроить Target ESP", () -> {
         TargetEspModule var0 = MoluchClient.get().moduleManager().get(TargetEspModule.class);
         if (var0 != null && !var0.isEnabled()) {
            var0.setEnabled(true);
         }

         if (mc.gui.screen() instanceof ClickGuiScreen var1) {
            var1.openModuleSettings(TargetEspModule.class);
         }
      });
   }

   @PriorityAnnotation
   public void onUpdate(TickEvent var1) {
      if (mc.player != null && mc.level != null) {
         ItemStack var2 = mc.player.getMainHandItem();
         if (!(var2.getItem() instanceof BowItem) && !(var2.getItem() instanceof TridentItem)) {
            this.resetState();
         } else {
            this.updateTarget(this.findBestTarget());
            publicTarget = this.target;
            if (this.target != null) {
               Vec3 var3 = this.target.getDeltaMovement();
               this.motionSamples[this.sampleIndex++ % this.motionSamples.length] = new Vec3(var3.x, 0.0, var3.z);
               if (!this.onlyWhenUsing.getValue() || this.isChargingProjectile()) {
                  if (mc.player.isUsingItem()) {
                     RotationState var4 = this.calculateAimRotation(var2);
                     if (var4 != null) {
                        float var5 = mc.player.getYRot()
                           + Mth.wrapDegrees(var4.getYaw() - mc.player.getYRot()) * this.smoothH.getValue();
                        float var6 = mc.player.getXRot() + (var4.getPitch() - mc.player.getXRot()) * this.smoothV.getValue();
                        TargetESP.update(
                           new RotationState(Mth.wrapDegrees(var5), Mth.clamp(var6, -90.0F, 90.0F)), 180.0F, 180.0F, 1, 1
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private boolean isChargingProjectile() {
      if (!mc.player.isUsingItem()) {
         return false;
      } else {
         ItemStack var1 = mc.player.getUseItem();
         return var1.getItem().getUseDuration(var1, mc.player) - mc.player.getUseItemRemainingTicks() > 2;
      }
   }

   private LivingEntity findBestTarget() {
      Vec3 var1 = mc.player.getEyePosition();
      Vec3 var2 = Vec3.directionFromRotation(mc.player.getXRot(), mc.player.getYRot());
      LivingEntity var3 = null;
      double var4 = Double.MAX_VALUE;

      for (Entity var7 : mc.level.entitiesForRendering()) {
         if (var7 instanceof LivingEntity) {
            LivingEntity var8 = (LivingEntity)var7;
            if (this.isValid(var8)) {
               Vec3 var9 = var8.getBoundingBox().getCenter().subtract(var1).normalize();
               double var10 = -var2.dot(var9);
               if (var10 < var4) {
                  var4 = var10;
                  var3 = var8;
               }
            }
         }
      }

      return var3;
   }

   private void updateTarget(LivingEntity var1) {
      if (var1 != this.candidate) {
         this.candidate = var1;
         this.candidateTicks = 0;
      } else {
         this.candidateTicks++;
      }

      if (this.target != this.candidate && (this.target == null || this.candidateTicks >= 4)) {
         this.target = this.candidate;
         this.sampleIndex = 0;
         Arrays.fill(this.motionSamples, null);
      }
   }

   private Vec3 averageMotion() {
      Vec3 var1 = Vec3.ZERO;
      int var2 = 0;

      for (Vec3 var6 : this.motionSamples) {
         if (var6 != null && var6.horizontalDistanceSqr() > 1.0E-6) {
            var1 = var1.add(var6);
            var2++;
         }
      }

      return var2 == 0 ? Vec3.ZERO : var1.scale(1.0 / (double)var2);
   }

   private RotationState calculateAimRotation(ItemStack var1) {
      Vec3 var2 = this.getShooterVelocity();
      Vec3 var3 = mc.player.getEyePosition().add(0.0, -0.1, 0.0);
      double var4 = var1.getItem() instanceof BowItem ? this.getBowSpeed(var1) : 2.5;
      Vec3 var6 = this.averageMotion();
      Vec3 var7 = this.target.getBoundingBox().getCenter();
      float var8 = 0.0F;
      float var9 = 0.0F;

      for (int var10 = 0; var10 < 6; var10++) {
         var8 = this.calculateYaw(var3, var7);
         var9 = this.calculatePitch(var3, var7, var2, var4);
         double[] var11 = this.simulateProjectile(
            var3,
            Vec3.directionFromRotation(var9, var8).scale(var4).add(var2),
            Math.hypot(var7.x - var3.x, var7.z - var3.z),
            true
         );
         if (var11 == null) {
            return null;
         }

         Vec3 var12 = this.target
            .getBoundingBox()
            .getCenter()
            .add(var6.scale(Math.min(var11[1] + 6.0, 13.0) * (double)this.predictMult.getValue().floatValue()));
         if (var12.distanceToSqr(var7) < 1.0E-4) {
            break;
         }

         var7 = var12;
      }

      float var14 = (float)mc.player.tickCount + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
      float var15 = (float)(
         (
               Math.sin((double)(var14 * 0.8F)) * 11.0
                  + Math.sin((double)var14 * 0.04 + 17.2) * 1.5
                  + Math.sin((double)var14 * 0.11 + 5.8) * 3.0
                  + Math.sin((double)var14 * 0.07 + 12.3)
            )
            / 4.0
      );
      float var16 = (float)((Math.sin((double)var14 * 0.1) + Math.sin((double)var14 * 0.03 + 54.1) * 0.5) / 2.0);
      boolean var13 = var1.getItem() instanceof TridentItem && var1.getItem().getUseDuration(var1, mc.player) - mc.player.getUseItemRemainingTicks() < 9;
      if (!var13) {
         var15 = Mth.clamp(var15, -0.3F, 0.3F);
         var16 = Mth.clamp(var16, -0.3F, 0.3F);
      }

      return new RotationState(Mth.wrapDegrees(var8 + var15), Mth.clamp(var9 + var16, -90.0F, 90.0F));
   }

   private float calculatePitch(Vec3 var1, Vec3 var2, Vec3 var3, double var4) {
      float var6 = -90.0F;
      float var7 = 90.0F;
      float var8 = this.calculateYaw(var1, var2);
      double var9 = Math.hypot(var2.x - var1.x, var2.z - var1.z);
      double var11 = var2.y - var1.y;

      for (int var13 = 0; var13 < 24; var13++) {
         float var14 = (var6 + var7) * 0.5F;
         double[] var15 = this.simulateProjectile(var1, Vec3.directionFromRotation(var14, var8).scale(var4).add(var3), var9, false);
         if (var15 != null && !(var15[0] >= var11)) {
            var7 = var14;
         } else {
            var6 = var14;
         }
      }

      return (var6 + var7) * 0.5F;
   }

   private double[] simulateProjectile(Vec3 var1, Vec3 var2, double var3, boolean var5) {
      Vec3 var6 = var1;
      Vec3 var7 = var2;
      double var8 = 0.0;

      for (int var10 = 1; var10 <= 100; var10++) {
         Vec3 var11 = var6.add(var7);
         if (var5
            && !this.throughWalls.getValue()
            && mc.level.clip(new ClipContext(var6, var11, Block.COLLIDER, Fluid.NONE, mc.player)).getType()
               != Type.MISS) {
            return null;
         }

         double var12 = Math.hypot(var11.x - var1.x, var11.z - var1.z);
         if (var12 >= var3) {
            double var16 = var12 == var8 ? 1.0 : (var3 - var8) / (var12 - var8);
            return new double[]{Mth.lerp(var16, var6.y, var11.y) - var1.y, (double)(var10 - 1) + var16};
         }

         var6 = var11;
         var8 = var12;
         double var14 = this.isInWater(var11) ? 0.6 : 0.99;
         var7 = var7.scale(var14).add(0.0, -0.05, 0.0);
      }

      return null;
   }

   private boolean isInWater(Vec3 var1) {
      return mc.level.getBlockState(BlockPos.containing(var1)).getFluidState().is(FluidTags.WATER);
   }

   private Vec3 getShooterVelocity() {
      Vec3 var1 = mc.player.getDeltaMovement();
      return new Vec3(var1.x, mc.player.onGround() ? 0.0 : var1.y, var1.z);
   }

   private double getBowSpeed(ItemStack var1) {
      float var2 = ((float)(var1.getItem().getUseDuration(var1, mc.player) - mc.player.getUseItemRemainingTicks()) + 1.5F) / 20.0F;
      float var3 = Math.min((var2 * var2 + var2 * 2.0F) / 3.0F, 1.0F);
      return (double)var3 * 3.0;
   }

   private float calculateYaw(Vec3 var1, Vec3 var2) {
      return (float)Math.toDegrees(Math.atan2(-(var2.x - var1.x), var2.z - var1.z));
   }

   private void resetState() {
      this.target = null;
      this.candidate = null;
      this.candidateTicks = 0;
      this.sampleIndex = 0;
      publicTarget = null;
      Arrays.fill(this.motionSamples, null);
   }

   private boolean isValid(LivingEntity var1) {
      if (var1 != mc.player && var1.isAlive() && !var1.isInvulnerable()) {
         if (var1.distanceToSqr(mc.player) > (double)(this.range.getValue() * this.range.getValue())) {
            return false;
         } else if (!this.throughWalls.getValue() && !mc.player.hasLineOfSight(var1)) {
            return false;
         } else if (var1 instanceof Player var2) {
            if (!this.targetType.getValue("Игроки")) {
               return false;
            } else if (var2.isCreative() || var2.isSpectator()) {
               return false;
            } else if (!this.targetType.getValue("Голые (без брони)") && this.isNakedPlayer(var2)) {
               return false;
            } else {
               return var2.isInvisible() && !this.targetType.getValue("Невидимки")
                  ? false
                  : this.friendsSet.getValue() || !MoluchClient.get().friendManager().isFriend(var2.getName().getString());
            }
         } else if (var1 instanceof Enemy || var1 instanceof Slime) {
            return this.targetType.getValue("Мобы");
         } else {
            return var1 instanceof Animal ? this.targetType.getValue("Животные") : false;
         }
      } else {
         return false;
      }
   }

   private boolean isNakedPlayer(Player var1) {
      return var1.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
         && var1.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
         && var1.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
         && var1.getItemBySlot(EquipmentSlot.FEET).isEmpty();
   }

   @Override
   protected void onDisable() {
      this.resetState();
      super.onDisable();
   }

   public LivingEntity getTarget() {
      return this.target;
   }

   public static LivingEntity getPublicTarget() {
      return publicTarget;
   }
}

