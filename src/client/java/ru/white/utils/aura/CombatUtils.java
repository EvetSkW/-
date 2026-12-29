package ru.white.utils.aura;

import ru.white.module.impl.combat.AttackAura;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.other.TimerUtil;
import ru.white.utils.player.PlayerState;
import ru.white.utils.player.PlayerUtil;

import java.security.SecureRandom;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

@Environment(EnvType.CLIENT)
public final class CombatUtils implements MinecraftAccessor {
   private static final SecureRandom secureRandom = new SecureRandom();
   private static final Minecraft mc = Minecraft.getInstance();
   public static long hitCounterCPSBypass;
   private static final TimerUtil cooldownTimer = new TimerUtil();
   private static boolean missDetected;
   private static int counterTo0PostMissHits;

   public static void hitCounterCPSBypassNext() {
      hitCounterCPSBypass++;
   }

   public static void hitCounterCPSBypassReset() {
      hitCounterCPSBypass = 0L;
   }

   public static boolean cpsBypassTrigger() {
      return hitCounterCPSBypass % 7L == 3L;
   }

   public static Player getSelf() {
      return mc.player;
   }

   public static Level getWorld() {
      return mc.level;
   }

   public static float applyGaussianJitter(float var0) {
      float var1 = 0.2F;
      return (float)((double)var0 + (secureRandom.nextGaussian() * 0.2F * 2.0 - 0.2F));
   }

   public static boolean randomBoolean(int var0) {
      return (float)secureRandom.nextInt(var0 + 1) >= 1.0F * (1.0F / Math.max((float)var0, 1.0F));
   }

   public static boolean randomBoolean() {
      return secureRandom.nextInt(2) == 1;
   }

   public static float randomFloat(float var0, float var1) {
      return secureRandom.nextFloat(var0, var1);
   }

   public static float randomFloat() {
      return randomFloat(0.0F, 1.0F);
   }

   public static int randomInt1PosibleOrNot() {
      return randomBoolean() ? 1 : -1;
   }

   public static int getAxeSlot() {
      if (mc.player == null) {
         return -1;
      } else {
         for (int var0 = 0; var0 < 9; var0++) {
            if (mc.player.getInventory().getItem(var0).is(net.minecraft.tags.ItemTags.AXES)) {
               return var0;
            }
         }

         return -1;
      }
   }

   public static Runnable[] hitShieldBreakTaskForUse(LivingEntity var0, boolean var1) {
      Runnable[] var2 = new Runnable[]{() -> {
      }, () -> {
      }};
      if (var1 && mc.player != null) {
         if (var0 instanceof Player var3) {
            if (!var3.isBlocking()) {
               return var2;
            }

            ItemStack var4 = var3.getMainHandItem();
            ItemStack var5 = var3.getOffhandItem();
            Item var6 = var4.isEmpty() ? null : var4.getItem();
            Item var7 = var5.isEmpty() ? null : var5.getItem();
            if (var6 == Items.SHIELD || var7 == Items.SHIELD) {
               int var8 = getAxeSlot();
               int var9 = mc.player.getInventory().getSelectedSlot();
               if (var8 != -1 && var8 != var9) {
                  var2[0] = () -> {
                     if (mc.getConnection() != null) {
                        mc.getConnection().send(new ServerboundSetCarriedItemPacket(var8));
                     }
                  };
                  var2[1] = () -> {
                     if (mc.getConnection() != null) {
                        mc.getConnection().send(new ServerboundSetCarriedItemPacket(var9));
                     }
                  };
               }
            }
         }

         return var2;
      } else {
         return var2;
      }
   }

   public static Runnable[] resetShieldSilentTaskForUse(boolean var0) {
      Runnable[] var1 = new Runnable[]{() -> {
      }, () -> {
      }};
      if (var0 && mc.player != null) {
         if (mc.player.isBlocking()) {
            InteractionHand var2 = mc.player.getUsedItemHand();
            if (var2 == null) {
               return var1;
            }

            var1[0] = () -> mc.getConnection().send(new ServerboundPlayerActionPacket(Action.RELEASE_USE_ITEM, BlockPos.ZERO, Direction.DOWN));
            var1[1] = () -> mc.getConnection().send(new ServerboundUseItemPacket(var2, 0, mc.player.getYRot(), mc.player.getXRot()));
         }

         return var1;
      } else {
         return var1;
      }
   }

   public static Runnable[] skipSilentSprintingTaskForUse(boolean var0) {
      Runnable[] var1 = new Runnable[]{() -> {
      }, () -> {
      }};
      if (var0 && mc.player != null) {
         if (mc.player.isSprinting() && !mc.player.onGround() && !PlayerState.hasMovementRestrictions()) {
            var1[0] = () -> {
               if (AttackAura.get().typeSprint.is("Silent")) {
                  mc.options.keySprint.setDown(false);
               } else {
                  mc.options.keySprint.setDown(false);
                  mc.player.setSprinting(false);
               }
            };
            var1[1] = () -> {
               mc.options.keySprint.setDown(true);
               mc.player.setSprinting(true);
            };
         }

         return var1;
      } else {
         return var1;
      }
   }

   public static boolean isBestMomentToHit(boolean var0) {
      if (mc.player == null) {
         return true;
      } else if (mc.player.getMainHandItem().getItem() == Items.MACE) {
         return true;
      } else if (!var0) {
         return true;
      } else if (PlayerState.isPlayerInCriticalState()) {
         return true;
      } else {
         boolean var1 = PlayerState.isPlayerInCriticalState();
         boolean var2 = AttackAura.get().others.getValue("Умные криты") && !mc.options.keyJump.isDown();
         return var2 || var1 || PlayerState.hasMovementRestrictions();
      }
   }

   public static boolean isBestMomentToHitNeuro(boolean var0) {
      if (mc.player != null && mc.player.getMainHandItem().getItem() != Items.MACE && var0) {
         boolean var1 = AttackAura.get().others.getValue("Умные криты") && !mc.options.keyJump.isDown();
         boolean var2 = !mc.player.onGround() && mc.player.fallDistance > 0.0;
         return var1 || var2 || PlayerState.hasMovementRestrictions();
      } else {
         return true;
      }
   }

   public static boolean useEntity(LivingEntity var0, Runnable var1, Runnable var2, InteractionHand var3, boolean var4) {
      if (var1 != null) {
         var1.run();
      }

      if (var0 != null && mc.gameMode != null && mc.player != null) {
         mc.gameMode.attack(mc.player, var0);
         if (var3 != null) {
            mc.player.swingAndResetAttackStrength(var3, SwingAnimation.DEFAULT, true);
         }

         if (var4) {
            hitCounterCPSBypassNext();
         } else {
            hitCounterCPSBypassReset();
         }

         cooldownTimer.reset();
      }

      if (var2 != null) {
         var2.run();
      }

      return var0 != null;
   }

   public static long getMsCooldown() {
      if (mc.player == null) {
         return 500L;
      } else {
         double var0 = mc.player.getAttributeValue(Attributes.ATTACK_SPEED);
         float var4 = 0.2F;
         long var2 = (long)(1.0 / var0 * 1000.0 * (double)(1.0F - Math.min(var4, 1.0F)));
         if (var0 == 4.0 || var0 == 4.4000000059604645 || var0 == 4.800000011920929) {
            var2 = 450L;
         }

         return Math.max(var2, 450L);
      }
   }

   public static boolean msCooldownReached(long var0) {
      return cooldownTimer.finished((double)(getMsCooldown() + var0));
   }

   public static boolean msCooldownReached() {
      return msCooldownReached(0L);
   }

   public static boolean msCooldownHasMs(long var0) {
      return cooldownTimer.finished((double)var0);
   }

   public static float msCooldownPC01() {
      return Math.min((float)cooldownTimer.elapsedTime() / (float)getMsCooldown(), 1.0F);
   }

   public static float msCooldownReach() {
      return (float)cooldownTimer.elapsedTime();
   }

   public static boolean anyEntityOnRay(LivingEntity var0, double var1) {
      return var0 != null
         && RayTraceUtil.rayTraceEntity(
            Mth.wrapDegrees(mc.player.getYRot()), mc.player.getXRot(), (double)((float)var1), var0
         );
   }

   public static boolean shouldAttack(LivingEntity var0, boolean var1, boolean var2, boolean var3, long var4, float[] var6) {
      if (var2 && var0 != null && !PlayerUtil.validDistance(var0, var6[0], true)) {
         return false;
      } else if (!msCooldownReached(var4)) {
         return false;
      } else {
         boolean var7 = isBestMomentToHit(var3);
         if (var7 && var1 && !anyEntityOnRay(var0, (double)var6[0])) {
            var7 = false;
         }

         return var7;
      }
   }

   public static boolean shouldAttackNeuro(LivingEntity var0, boolean var1, boolean var2, boolean var3, long var4, float[] var6) {
      if (var2 && var0 != null && !PlayerUtil.validDistance(var0, var6[0], true)) {
         return false;
      } else if (!msCooldownReached(var4)) {
         return false;
      } else {
         boolean var7 = isBestMomentToHitNeuro(var3);
         return var7 && (!var1 || anyEntityOnRay(var0, (double)var6[0]));
      }
   }

   public static boolean shouldAttack(LivingEntity var0, boolean var1, boolean var2, long var3, float[] var5) {
      return shouldAttack(var0, var1, true, var2, var3, var5);
   }

   public static boolean resetSprintTickP(LivingEntity var0, float[] var1) {
      return var0 != null
         && shouldAttack(var0, false, false, -20L, var1)
         && !mc.player.onGround()
         && !mc.player.isEyeInFluid(FluidTags.WATER)
         && mc.player.getDeltaMovement().y <= 0.0030162615090425808;
   }

   public static boolean resetSprintTick(LivingEntity var0, float[] var1) {
      return var0 != null
         && shouldAttack(var0, false, false, -50L, var1)
         && !mc.player.onGround()
         && !mc.player.isEyeInFluid(FluidTags.WATER)
         && mc.player.getDeltaMovement().y <= 0.0030162615090425808;
   }

   private static int maxHitsCountOnMiss() {
      return 3;
   }

   public static void antiMissesHittingReset() {
      missDetected = false;
      counterTo0PostMissHits = 0;
   }

   public static void antiMissesHittingUpdate(LivingEntity var0, boolean var1, boolean var2, boolean var3) {
      if (var0 == null || counterTo0PostMissHits == 0 || !var3 || var0.hurtTime != 0) {
         antiMissesHittingReset();
      }

      if (var3 && var0 != null && msCooldownHasMs(cpsBypassTrigger() ? 250L : 150L) && mc.player.isSwinging()) {
         if (!missDetected && counterTo0PostMissHits == 0 && var0.hurtTime == 0) {
            missDetected = true;
            counterTo0PostMissHits = maxHitsCountOnMiss();
         }

         if (missDetected && counterTo0PostMissHits > 0 && var0 != null && (!var2 || anyEntityOnRay(var0, 6.0)) && useEntity(var0, () -> {
         }, () -> {
         }, InteractionHand.MAIN_HAND, var1)) {
            counterTo0PostMissHits--;
         }
      }
   }

      private CombatUtils() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

      public static TimerUtil getCooldownTimer() {
      return cooldownTimer;
   }
}
