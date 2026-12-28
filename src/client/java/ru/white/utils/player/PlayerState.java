package ru.white.utils.player;

import ru.white.utils.MinecraftAccessor;
import ru.white.utils.math.RenderMathUtils;

import java.util.function.Predicate;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

@Environment(EnvType.CLIENT)
public final class PlayerState implements MinecraftAccessor {
   private static int count = 0;

   public static void attackEntity(Entity var0) {
      mc.interactionManager.attackEntity(mc.player, var0);
      mc.player.swingHand(Hand.MAIN_HAND);
      count++;
   }

   public static boolean hasMovementRestrictions() {
      return mc.player.hasStatusEffect(StatusEffects.BLINDNESS)
         || mc.player.hasStatusEffect(StatusEffects.LEVITATION)
         || isPlayerInBlock(Blocks.COBWEB)
         || mc.player.isSubmergedInWater()
         || mc.player.isInLava()
         || mc.player.isClimbing()
         || !canChangeIntoPose(EntityPose.STANDING) && mc.player.isInSneakingPose()
         || mc.player.getAbilities().flying;
   }

   public static boolean hasPreMovementRestrictions(PlayerSimulation var0) {
      return var0.hasStatusEffect(StatusEffects.BLINDNESS)
         || var0.hasStatusEffect(StatusEffects.LEVITATION)
         || isBoxInBlock(var0.boundingBox, Blocks.COBWEB)
         || var0.isSubmergedInWater()
         || var0.isInLava()
         || var0.isClimbing()
         || !canChangeIntoPose(EntityPose.STANDING) && mc.player.isInSneakingPose()
         || mc.player.getAbilities().flying;
   }

   public static boolean canChangeIntoPose(EntityPose var0) {
      return mc.player
         .getEntityWorld()
         .isSpaceEmpty(mc.player, mc.player.getDimensions(var0).getBoxAt(mc.player.getEntityPos()).contract(1.0E-7));
   }

   public static boolean isPlayerInBlock(Block var0) {
      return isBoxInBlock(mc.player.getBoundingBox().expand(-0.001), var0);
   }

   public static boolean isBoxInBlock(Box var0, Block var1) {
      return isBox(var0, var1x -> mc.world.getBlockState(var1x).getBlock().equals(var1));
   }

   public static boolean isBox(Box var0, Predicate<BlockPos> var1) {
      return BlockPos.stream(var0).anyMatch(var1);
   }

   public static boolean isPlayerInCriticalState() {
      boolean var0 = mc.player.fallDistance
            > (double)(
               !ServerInfoTracker.isCopyTime() && !ServerInfoTracker.isFunTime()
                  ? 0.0F
                  : RenderMathUtils.random(0.01F, 0.08F)
            )
         && (mc.player.fallDistance < 0.08 || !PlayerSimulation.simulateLocalPlayer(1).onGround);
      return !mc.player.isOnGround() && var0;
   }

   public static boolean isPrePlayerInCriticalState(PlayerSimulation var0) {
      boolean var1 = var0.fallDistance > 0.0F && ((double)var0.fallDistance < 0.08 || !PlayerSimulation.simulateLocalPlayer(2).onGround);
      return !var0.onGround && var1;
   }

      private PlayerState() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
