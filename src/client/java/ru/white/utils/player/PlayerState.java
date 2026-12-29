package ru.white.utils.player;

import ru.white.utils.MinecraftAccessor;
import ru.white.utils.math.RenderMathUtils;

import java.util.function.Predicate;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

@Environment(EnvType.CLIENT)
public final class PlayerState implements MinecraftAccessor {
   private static int count = 0;

   public static void attackEntity(Entity var0) {
      mc.gameMode.attack(mc.player, var0);
      mc.player.swingAndResetAttackStrength(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
      count++;
   }

   public static boolean hasMovementRestrictions() {
      return mc.player.hasEffect(MobEffects.BLINDNESS)
         || mc.player.hasEffect(MobEffects.LEVITATION)
         || isPlayerInBlock(Blocks.COBWEB)
         || mc.player.isUnderWater()
         || mc.player.isInLava()
         || mc.player.onClimbable()
         || !canChangeIntoPose(Pose.STANDING) && mc.player.isCrouching()
         || mc.player.getAbilities().flying;
   }

   public static boolean hasPreMovementRestrictions(PlayerSimulation var0) {
      return var0.hasStatusEffect(MobEffects.BLINDNESS)
         || var0.hasStatusEffect(MobEffects.LEVITATION)
         || isBoxInBlock(var0.boundingBox, Blocks.COBWEB)
         || var0.isSubmergedInWater()
         || var0.isInLava()
         || var0.isClimbing()
         || !canChangeIntoPose(Pose.STANDING) && mc.player.isCrouching()
         || mc.player.getAbilities().flying;
   }

   public static boolean canChangeIntoPose(Pose var0) {
      return mc.player
         .level()
         .noCollision(mc.player, mc.player.getDimensions(var0).makeBoundingBox(mc.player.position()).deflate(1.0E-7));
   }

   public static boolean isPlayerInBlock(Block var0) {
      return isBoxInBlock(mc.player.getBoundingBox().inflate(-0.001), var0);
   }

   public static boolean isBoxInBlock(AABB var0, Block var1) {
      return isBox(var0, var1x -> mc.level.getBlockState(var1x).getBlock().equals(var1));
   }

   public static boolean isBox(AABB var0, Predicate<BlockPos> var1) {
      return BlockPos.betweenClosedStream(var0).anyMatch(var1);
   }

   public static boolean isPlayerInCriticalState() {
      boolean var0 = mc.player.fallDistance
            > (double)(
               !ServerInfoTracker.isCopyTime() && !ServerInfoTracker.isFunTime()
                  ? 0.0F
                  : RenderMathUtils.random(0.01F, 0.08F)
            )
         && (mc.player.fallDistance < 0.08 || !PlayerSimulation.simulateLocalPlayer(1).onGround);
      return !mc.player.onGround() && var0;
   }

   public static boolean isPrePlayerInCriticalState(PlayerSimulation var0) {
      boolean var1 = var0.fallDistance > 0.0F && ((double)var0.fallDistance < 0.08 || !PlayerSimulation.simulateLocalPlayer(2).onGround);
      return !var0.onGround && var1;
   }

      private PlayerState() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
