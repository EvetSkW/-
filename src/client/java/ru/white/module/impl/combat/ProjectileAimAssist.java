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
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.TridentItem;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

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
   private final Vec3d[] motionSamples = new Vec3d[5];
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

         if (mc.currentScreen instanceof ClickGuiScreen var1) {
            var1.openModuleSettings(TargetEspModule.class);
         }
      });
   }

   @PriorityAnnotation
   public void onUpdate(TickEvent var1) {
      if (mc.player != null && mc.world != null) {
         ItemStack var2 = mc.player.getMainHandStack();
         if (!(var2.getItem() instanceof BowItem) && !(var2.getItem() instanceof TridentItem)) {
            this.resetState();
         } else {
            this.updateTarget(this.findBestTarget());
            publicTarget = this.target;
            if (this.target != null) {
               Vec3d var3 = this.target.getVelocity();
               this.motionSamples[this.sampleIndex++ % this.motionSamples.length] = new Vec3d(var3.x, 0.0, var3.z);
               if (!this.onlyWhenUsing.getValue() || this.isChargingProjectile()) {
                  if (mc.player.isUsingItem()) {
                     RotationState var4 = this.calculateAimRotation(var2);
                     if (var4 != null) {
                        float var5 = mc.player.getYaw()
                           + MathHelper.wrapDegrees(var4.getYaw() - mc.player.getYaw()) * this.smoothH.getValue();
                        float var6 = mc.player.getPitch() + (var4.getPitch() - mc.player.getPitch()) * this.smoothV.getValue();
                        TargetESP.update(
                           new RotationState(MathHelper.wrapDegrees(var5), MathHelper.clamp(var6, -90.0F, 90.0F)), 180.0F, 180.0F, 1, 1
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
         ItemStack var1 = mc.player.getActiveItem();
         return var1.getItem().getMaxUseTime(var1, mc.player) - mc.player.getItemUseTimeLeft() > 2;
      }
   }

   private LivingEntity findBestTarget() {
      Vec3d var1 = mc.player.getEyePos();
      Vec3d var2 = Vec3d.fromPolar(mc.player.getPitch(), mc.player.getYaw());
      LivingEntity var3 = null;
      double var4 = Double.MAX_VALUE;

      for (Entity var7 : mc.world.getEntities()) {
         if (var7 instanceof LivingEntity) {
            LivingEntity var8 = (LivingEntity)var7;
            if (this.isValid(var8)) {
               Vec3d var9 = var8.getBoundingBox().getCenter().subtract(var1).normalize();
               double var10 = -var2.dotProduct(var9);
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

   private Vec3d averageMotion() {
      Vec3d var1 = Vec3d.ZERO;
      int var2 = 0;

      for (Vec3d var6 : this.motionSamples) {
         if (var6 != null && var6.horizontalLengthSquared() > 1.0E-6) {
            var1 = var1.add(var6);
            var2++;
         }
      }

      return var2 == 0 ? Vec3d.ZERO : var1.multiply(1.0 / (double)var2);
   }

   private RotationState calculateAimRotation(ItemStack var1) {
      Vec3d var2 = this.getShooterVelocity();
      Vec3d var3 = mc.player.getEyePos().add(0.0, -0.1, 0.0);
      double var4 = var1.getItem() instanceof BowItem ? this.getBowSpeed(var1) : 2.5;
      Vec3d var6 = this.averageMotion();
      Vec3d var7 = this.target.getBoundingBox().getCenter();
      float var8 = 0.0F;
      float var9 = 0.0F;

      for (int var10 = 0; var10 < 6; var10++) {
         var8 = this.calculateYaw(var3, var7);
         var9 = this.calculatePitch(var3, var7, var2, var4);
         double[] var11 = this.simulateProjectile(
            var3,
            Vec3d.fromPolar(var9, var8).multiply(var4).add(var2),
            Math.hypot(var7.x - var3.x, var7.z - var3.z),
            true
         );
         if (var11 == null) {
            return null;
         }

         Vec3d var12 = this.target
            .getBoundingBox()
            .getCenter()
            .add(var6.multiply(Math.min(var11[1] + 6.0, 13.0) * (double)this.predictMult.getValue().floatValue()));
         if (var12.squaredDistanceTo(var7) < 1.0E-4) {
            break;
         }

         var7 = var12;
      }

      float var14 = (float)mc.player.age + mc.getRenderTickCounter().getTickProgress(false);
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
      boolean var13 = var1.getItem() instanceof TridentItem && var1.getItem().getMaxUseTime(var1, mc.player) - mc.player.getItemUseTimeLeft() < 9;
      if (!var13) {
         var15 = MathHelper.clamp(var15, -0.3F, 0.3F);
         var16 = MathHelper.clamp(var16, -0.3F, 0.3F);
      }

      return new RotationState(MathHelper.wrapDegrees(var8 + var15), MathHelper.clamp(var9 + var16, -90.0F, 90.0F));
   }

   private float calculatePitch(Vec3d var1, Vec3d var2, Vec3d var3, double var4) {
      float var6 = -90.0F;
      float var7 = 90.0F;
      float var8 = this.calculateYaw(var1, var2);
      double var9 = Math.hypot(var2.x - var1.x, var2.z - var1.z);
      double var11 = var2.y - var1.y;

      for (int var13 = 0; var13 < 24; var13++) {
         float var14 = (var6 + var7) * 0.5F;
         double[] var15 = this.simulateProjectile(var1, Vec3d.fromPolar(var14, var8).multiply(var4).add(var3), var9, false);
         if (var15 != null && !(var15[0] >= var11)) {
            var7 = var14;
         } else {
            var6 = var14;
         }
      }

      return (var6 + var7) * 0.5F;
   }

   private double[] simulateProjectile(Vec3d var1, Vec3d var2, double var3, boolean var5) {
      Vec3d var6 = var1;
      Vec3d var7 = var2;
      double var8 = 0.0;

      for (int var10 = 1; var10 <= 100; var10++) {
         Vec3d var11 = var6.add(var7);
         if (var5
            && !this.throughWalls.getValue()
            && mc.world.raycast(new RaycastContext(var6, var11, ShapeType.COLLIDER, FluidHandling.NONE, mc.player)).getType()
               != Type.MISS) {
            return null;
         }

         double var12 = Math.hypot(var11.x - var1.x, var11.z - var1.z);
         if (var12 >= var3) {
            double var16 = var12 == var8 ? 1.0 : (var3 - var8) / (var12 - var8);
            return new double[]{MathHelper.lerp(var16, var6.y, var11.y) - var1.y, (double)(var10 - 1) + var16};
         }

         var6 = var11;
         var8 = var12;
         double var14 = this.isInWater(var11) ? 0.6 : 0.99;
         var7 = var7.multiply(var14).add(0.0, -0.05, 0.0);
      }

      return null;
   }

   private boolean isInWater(Vec3d var1) {
      return mc.world.getBlockState(BlockPos.ofFloored(var1)).getFluidState().isIn(FluidTags.WATER);
   }

   private Vec3d getShooterVelocity() {
      Vec3d var1 = mc.player.getVelocity();
      return new Vec3d(var1.x, mc.player.isOnGround() ? 0.0 : var1.y, var1.z);
   }

   private double getBowSpeed(ItemStack var1) {
      float var2 = ((float)(var1.getItem().getMaxUseTime(var1, mc.player) - mc.player.getItemUseTimeLeft()) + 1.5F) / 20.0F;
      float var3 = Math.min((var2 * var2 + var2 * 2.0F) / 3.0F, 1.0F);
      return (double)var3 * 3.0;
   }

   private float calculateYaw(Vec3d var1, Vec3d var2) {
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
         if (var1.squaredDistanceTo(mc.player) > (double)(this.range.getValue() * this.range.getValue())) {
            return false;
         } else if (!this.throughWalls.getValue() && !mc.player.canSee(var1)) {
            return false;
         } else if (var1 instanceof PlayerEntity var2) {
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
         } else if (var1 instanceof Monster || var1 instanceof SlimeEntity) {
            return this.targetType.getValue("Мобы");
         } else {
            return var1 instanceof AnimalEntity ? this.targetType.getValue("Животные") : false;
         }
      } else {
         return false;
      }
   }

   private boolean isNakedPlayer(PlayerEntity var1) {
      return var1.getEquippedStack(EquipmentSlot.HEAD).isEmpty()
         && var1.getEquippedStack(EquipmentSlot.CHEST).isEmpty()
         && var1.getEquippedStack(EquipmentSlot.LEGS).isEmpty()
         && var1.getEquippedStack(EquipmentSlot.FEET).isEmpty();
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

