package ru.white.module.impl.utils;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.RotationState;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.FloatSetting;
import ru.white.utils.ChatMessageUtils;
import ru.white.utils.FreeLookController;
import ru.white.utils.TargetESP;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

@ModuleInfoAnnotation(
   name = "Apple Farmer",
   category = ModuleCategory.OTHER
)
@Environment(EnvType.CLIENT)
public class AppleFarmerModule extends Module {
   public final FloatSetting range = new FloatSetting(this, "Дистанция", 4.5F, 3.0F, 4.5F, 0.1F);
   private AppleFarmerModule.MoluchClient currentState = AppleFarmerModule.MoluchClient.FIND_SPOT;
   private BlockPos targetPos = null;
   private final List<BlockPos> blocksToMine = new ArrayList<>();
   private static final int PLANT_DISTANCE = 2;
   private static final int TREE_SCAN_RADIUS = 4;
   private static final int TREE_SCAN_HEIGHT = 8;
   private Direction farmFacing = Direction.NORTH;
   private BlockPos breakingBlock = null;
   private int timer = 0;
   private int refillTimer = 0;

   @Override
   public void onEnable() {
      super.onEnable();
      this.currentState = AppleFarmerModule.MoluchClient.FIND_SPOT;
      this.targetPos = null;
      this.blocksToMine.clear();
      this.breakingBlock = null;
      this.refillTimer = 0;
      if (mc.player != null) {
         this.farmFacing = mc.player.getDirection();
      }

      this.timer = 0;
   }

   @Override
   public void onDisable() {
      TargetESP.currentTask = TargetESP.iiliilliliilliliilliliillilliililliililiililli.IDLE;
      TargetESP.currentPriority = 0;
      TargetESP.targetRotation = null;
      FreeLookController.active = false;
      this.breakingBlock = null;
      super.onDisable();
   }

   @PriorityAnnotation
   public void onUpdate(TickEvent var1) {
      if (mc.player != null && mc.level != null) {
         this.refillTimer++;
         if (this.refillTimer > 4) {
            this.handleAutoRefill();
            this.refillTimer = 0;
         }

         this.timer++;
         if (this.currentState == AppleFarmerModule.MoluchClient.BREAKING || this.timer >= 2) {
            switch (this.currentState) {
               case FIND_SPOT:
                  this.handleFindSpot();
                  break;
               case PLACE:
                  this.handlePlace();
                  break;
               case BONEMEAL:
                  this.handleBonemeal();
                  break;
               case SCAN_TREE:
                  this.handleScanTree();
                  break;
               case BREAKING:
                  this.handleBreaking();
            }
         }
      }
   }

   private void handleFindSpot() {
      this.farmFacing = mc.player.getDirection();
      BlockPos var1 = mc.player.blockPosition();
      BlockPos var2 = var1.relative(this.farmFacing);
      BlockPos var3 = var1.relative(this.farmFacing, 2);
      BlockState var4 = mc.level.getBlockState(var3);
      if (this.isSpaceClear(var2) && this.isSpaceClear(var2.above())) {
         if (var4.getBlock() == Blocks.OAK_SAPLING) {
            this.targetPos = var3;
            this.currentState = AppleFarmerModule.MoluchClient.BONEMEAL;
            this.timer = 0;
         } else if (this.isFarmLog(var4)) {
            this.targetPos = var3;
            this.currentState = AppleFarmerModule.MoluchClient.SCAN_TREE;
            this.timer = 0;
         } else {
            BlockPos var5 = var3.below();
            if (this.isValidSoil(var5) && var4.canBeReplaced()) {
               this.targetPos = var5.above();
               this.currentState = AppleFarmerModule.MoluchClient.PLACE;
            } else {
               ChatMessageUtils.addChatMessage(
                  "§c[AppleFarmer] §fВстаньте напротив места посадки: земля должна быть через один блок перед вами"
               );
               this.toggle();
            }

            this.timer = 0;
         }
      } else {
         ChatMessageUtils.addChatMessage("§c[AppleFarmer] §fМежду вами и местом посадки должен быть свободный блок");
         this.toggle();
         this.timer = 0;
      }
   }

   private void handlePlace() {
      if (this.targetPos == null) {
         this.currentState = AppleFarmerModule.MoluchClient.FIND_SPOT;
      } else {
         BlockState var1 = mc.level.getBlockState(this.targetPos);
         if (var1.getBlock() == Blocks.OAK_SAPLING) {
            this.currentState = AppleFarmerModule.MoluchClient.BONEMEAL;
            this.timer = 0;
         } else if (!var1.canBeReplaced()) {
            this.currentState = AppleFarmerModule.MoluchClient.FIND_SPOT;
            this.timer = 0;
         } else {
            int var2 = this.findItemSlot(Items.OAK_SAPLING);
            if (var2 == -1) {
               ChatMessageUtils.addChatMessage("§c[AppleFarmer] §fНет саженцев");
               this.toggle();
            } else if (this.rotateTo(this.targetPos.below())) {
               int var3 = mc.player.getInventory().getSelectedSlot();
               mc.player.getInventory().setSelectedSlot(var2);
               this.interactBlock(this.targetPos.below());
               mc.player.getInventory().setSelectedSlot(var3);
               this.currentState = AppleFarmerModule.MoluchClient.BONEMEAL;
               this.timer = 0;
            }
         }
      }
   }

   private void handleBonemeal() {
      if (this.targetPos != null) {
         BlockState var1 = mc.level.getBlockState(this.targetPos);
         if (this.isFarmLog(var1)) {
            this.currentState = AppleFarmerModule.MoluchClient.SCAN_TREE;
         } else if (var1.canBeReplaced()) {
            this.currentState = AppleFarmerModule.MoluchClient.PLACE;
         } else if (var1.getBlock() != Blocks.OAK_SAPLING) {
            this.currentState = AppleFarmerModule.MoluchClient.FIND_SPOT;
         } else {
            int var2 = this.findItemSlot(Items.BONE_MEAL);
            if (var2 == -1) {
               if (!this.pullBoneMealFromInventory()) {
                  ChatMessageUtils.addChatMessage("§c[AppleFarmer] §fНет костной муки");
                  this.toggle();
                  return;
               }

               var2 = mc.player.getInventory().getSelectedSlot();
            }

            if (this.rotateTo(this.targetPos)) {
               int var3 = mc.player.getInventory().getSelectedSlot();
               mc.player.getInventory().setSelectedSlot(var2);
               this.interactBlock(this.targetPos);
               mc.player.getInventory().setSelectedSlot(var3);
               this.timer = 0;
            }
         }
      }
   }

   private void handleScanTree() {
      this.blocksToMine.clear();
      BlockPos var1 = this.targetPos;

      for (int var2 = -4; var2 <= 4; var2++) {
         for (int var3 = 0; var3 <= 8; var3++) {
            for (int var4 = -4; var4 <= 4; var4++) {
               BlockPos var5 = var1.offset(var2, var3, var4);
               BlockState var6 = mc.level.getBlockState(var5);
               if (this.isFarmTreeBlock(var6) && this.isWithinReach(var5)) {
                  this.blocksToMine.add(var5);
               }
            }
         }
      }

      if (this.blocksToMine.isEmpty()) {
         this.currentState = AppleFarmerModule.MoluchClient.PLACE;
      } else {
         this.blocksToMine.sort(this::compareTreeBlocks);
         this.breakingBlock = null;
         this.currentState = AppleFarmerModule.MoluchClient.BREAKING;
      }
   }

   private void handleBreaking() {
      this.blocksToMine.removeIf(var1x -> !this.isFarmTreeBlock(mc.level.getBlockState(var1x)) || !this.isWithinReach(var1x));
      if (this.blocksToMine.isEmpty()) {
         this.currentState = AppleFarmerModule.MoluchClient.PLACE;
         this.breakingBlock = null;
      } else {
         BlockPos var1 = this.findNextMineableBlock();
         if (var1 == null) {
            this.currentState = AppleFarmerModule.MoluchClient.SCAN_TREE;
            this.breakingBlock = null;
            this.timer = 0;
         } else {
            BlockState var2 = mc.level.getBlockState(var1);
            BlockHitResult var3 = this.raycastTarget(var1);
            if (var3 == null) {
               this.breakingBlock = null;
            } else {
               boolean var4 = this.isFarmLeaf(var2);
               boolean var5 = this.isFarmLog(var2);
               if (var5) {
                  this.switchToBestTool(true);
               } else if (var4) {
                  this.switchToBestTool(false);
               }

               RotationState var6 = this.calculateRotation(var3.getLocation());
               TargetESP.update(var6, 65.0F, 65.0F, 65.0F, 65.0F, 2, 20, false);
               if (!(new RotationState(mc.player).getDelta(var6) > 6.0F)) {
                  if (!var1.equals(this.breakingBlock)) {
                     mc.gameMode.startDestroyBlock(var1, var3.getDirection());
                     this.breakingBlock = var1;
                  } else {
                     mc.gameMode.continueDestroyBlock(var1, var3.getDirection());
                  }

                  mc.player.swingAndResetAttackStrength(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
               }
            }
         }
      }
   }

   private void interactBlock(BlockPos var1) {
      Vec3 var2 = this.getHitVec(var1, Direction.UP);
      BlockHitResult var3 = new BlockHitResult(var2, Direction.UP, var1, false);
      mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, var3);
      mc.player.swingAndResetAttackStrength(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
   }

   private boolean rotateTo(BlockPos var1) {
      RotationState var2 = this.calculateRotation(this.getHitVec(var1, Direction.UP));
      TargetESP.update(var2, 65.0F, 65.0F, 65.0F, 65.0F, 2, 20, false);
      return new RotationState(mc.player).getDelta(var2) <= 6.0F;
   }

   private Vec3 getHitVec(BlockPos var1, Direction var2) {
      return new Vec3(
         (double)var1.getX() + 0.5 + (double)var2.getStepX() * 0.5,
         (double)var1.getY() + 0.5 + (double)var2.getStepY() * 0.5,
         (double)var1.getZ() + 0.5 + (double)var2.getStepZ() * 0.5
      );
   }

   private RotationState calculateRotation(BlockPos var1) {
      return this.calculateRotation(new Vec3((double)var1.getX() + 0.5, (double)var1.getY() + 0.5, (double)var1.getZ() + 0.5));
   }

   private RotationState calculateRotation(Vec3 var1) {
      if (mc.player == null) {
         return new RotationState(0.0F, 0.0F);
      } else {
         Vec3 var2 = mc.player.getEyePosition();
         double var3 = var1.x - var2.x;
         double var5 = var1.y - var2.y;
         double var7 = var1.z - var2.z;
         double var9 = Math.sqrt(var3 * var3 + var7 * var7);
         float var11 = (float)Math.toDegrees(Math.atan2(-var3, var7));
         float var12 = (float)(-Math.toDegrees(Math.atan2(var5, var9)));
         return new RotationState(var11, var12);
      }
   }

   private boolean isValidSoil(BlockPos var1) {
      Block var2 = mc.level.getBlockState(var1).getBlock();
      return var2 == Blocks.GRASS_BLOCK || var2 == Blocks.DIRT || var2 == Blocks.COARSE_DIRT || var2 == Blocks.PODZOL;
   }

   private boolean isSpaceClear(BlockPos var1) {
      BlockState var2 = mc.level.getBlockState(var1);
      return var2.isAir() || var2.canBeReplaced();
   }

   private boolean isFarmTreeBlock(BlockState var1) {
      return this.isFarmLog(var1) || this.isFarmLeaf(var1);
   }

   private boolean isFarmLog(BlockState var1) {
      return var1.getBlock() == Blocks.OAK_LOG;
   }

   private boolean isFarmLeaf(BlockState var1) {
      return var1.getBlock() == Blocks.OAK_LEAVES;
   }

   private boolean isWithinReach(BlockPos var1) {
      double var2 = (double)Math.min(this.range.getValue(), 4.5F);
      return mc.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(var1)) <= var2 * var2;
   }

   private int compareTreeBlocks(BlockPos var1, BlockPos var2) {
      BlockState var3 = mc.level.getBlockState(var1);
      BlockState var4 = mc.level.getBlockState(var2);
      int var5 = this.getBreakGroup(var1, var3);
      int var6 = this.getBreakGroup(var2, var4);
      if (var5 != var6) {
         return Integer.compare(var5, var6);
      } else if (this.isFarmLog(var3) && this.isFarmLog(var4)) {
         return Integer.compare(var1.getY(), var2.getY());
      } else {
         int var7 = this.getDepthFromPlayerSide(var1);
         int var8 = this.getDepthFromPlayerSide(var2);
         if (var7 != var8) {
            return Integer.compare(var8, var7);
         } else {
            int var9 = Integer.compare(var1.getY(), var2.getY());
            if (var9 != 0) {
               return var9;
            } else {
               double var10 = var1.distToCenterSqr(mc.player.position());
               double var12 = var2.distToCenterSqr(mc.player.position());
               return Double.compare(var10, var12);
            }
         }
      }
   }

   private int getBreakGroup(BlockPos var1, BlockState var2) {
      if (this.isFarmLog(var2)) {
         return 3;
      } else {
         int var3 = this.getDepthFromPlayerSide(var1);
         if (var3 > 0) {
            return 0;
         } else {
            return var3 == 0 ? 1 : 2;
         }
      }
   }

   private int getDepthFromPlayerSide(BlockPos var1) {
      if (this.targetPos == null) {
         return 0;
      } else {
         Direction var2 = this.farmFacing.getOpposite();
         int var3 = var1.getX() - this.targetPos.getX();
         int var4 = var1.getZ() - this.targetPos.getZ();
         return var3 * var2.getStepX() + var4 * var2.getStepZ();
      }
   }

   private BlockPos findNextMineableBlock() {
      for (BlockPos var2 : this.blocksToMine) {
         if (this.raycastTarget(var2) != null) {
            return var2;
         }
      }

      return null;
   }

   private BlockHitResult raycastTarget(BlockPos var1) {
      Vec3 var2 = mc.player.getEyePosition();
      double[] var3 = new double[]{0.5, 0.2, 0.8};

      for (double var7 : var3) {
         for (double var12 : var3) {
            for (double var17 : var3) {
               Vec3 var19 = new Vec3((double)var1.getX() + var7, (double)var1.getY() + var12, (double)var1.getZ() + var17);
               BlockHitResult var20 = mc.level
                  .clip(new ClipContext(var2, var19, net.minecraft.world.level.ClipContext.Block.OUTLINE, Fluid.NONE, mc.player));
               if (var20.getType() == Type.BLOCK && var20.getBlockPos().equals(var1)) {
                  return var20;
               }
            }
         }
      }

      return null;
   }

   private int findItemSlot(Item var1) {
      for (int var2 = 0; var2 < 9; var2++) {
         if (mc.player.getInventory().getItem(var2).getItem() == var1) {
            return var2;
         }
      }

      return -1;
   }

   private void switchToBestTool(boolean var1) {
      int var2 = -1;
      ItemStack var3 = mc.player.getMainHandItem();
      if (!var1 || !(var3.is(net.minecraft.tags.ItemTags.AXES))) {
         if (var1 || !(var3.is(net.minecraft.tags.ItemTags.HOES))) {
            for (int var4 = 0; var4 < 9; var4++) {
               ItemStack var5 = mc.player.getInventory().getItem(var4);
               if (!var5.isEmpty()) {
                  if (var1 && var5.is(net.minecraft.tags.ItemTags.AXES)) {
                     var2 = var4;
                     break;
                  }

                  if (!var1 && var5.is(net.minecraft.tags.ItemTags.HOES)) {
                     var2 = var4;
                     break;
                  }
               }
            }

            if (var2 != -1) {
               mc.player.getInventory().setSelectedSlot(var2);
            }
         }
      }
   }

   private boolean pullBoneMealFromInventory() {
      for (int var1 = 9; var1 < 36; var1++) {
         ItemStack var2 = mc.player.getInventory().getItem(var1);
         if (var2.getItem() == Items.BONE_MEAL) {
            mc.gameMode
               .handleContainerInput(mc.player.inventoryMenu.containerId, var1, mc.player.getInventory().getSelectedSlot(), ContainerInput.SWAP, mc.player);
            return true;
         }
      }

      return false;
   }

   private void handleAutoRefill() {
      for (int var1 = 0; var1 < 9; var1++) {
         ItemStack var2 = mc.player.getInventory().getItem(var1);
         boolean var3 = var2.getItem() == Items.BONE_MEAL || var2.getItem() == Items.OAK_SAPLING;
         if (var3 && var2.getCount() < 64) {
            int var4 = -1;
            int var5 = var2.getCount();

            for (int var6 = 9; var6 < 36; var6++) {
               ItemStack var7 = mc.player.getInventory().getItem(var6);
               if (var7.getItem() == var2.getItem() && var7.getCount() > var5) {
                  var4 = var6;
                  var5 = var7.getCount();
                  if (var5 == 64) {
                     break;
                  }
               }
            }

            if (var4 != -1) {
               mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, var4, var1, ContainerInput.SWAP, mc.player);
               this.refillTimer = 0;
               return;
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static enum MoluchClient {
      FIND_SPOT,
      PLACE,
      BONEMEAL,
      SCAN_TREE,
      BREAKING;
   }
}

