package ru.white.module.impl.player;

import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.RotationState;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ButtonSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.ChatMessageUtils;
import ru.white.utils.TargetESP;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

@ModuleInfoAnnotation(
   name = "FT BaseFinder",
   desc = "Ищет приват через туннель и проверочную руду",
   category = ModuleCategory.PLAYER
)
@Environment(EnvType.CLIENT)
public final class FTBaseFinder extends Module {
   private final ButtonSetting startButton = new ButtonSetting(
      this, "Включить работу", this::startWork
   );
   private final ButtonSetting stopButton = new ButtonSetting(
      this, "Выключить работу", this::stopWork
   );
   private final ModeSetting direction = new ModeSetting(this, "Направление копки", "Север", "Восток", "Юг", "Запад");
   private final FloatSetting targetY = new FloatSetting(this, "Высота", 15.0F, -60.0F, 60.0F, 1.0F);
   private final ModeSetting oreType = new ModeSetting(this, "Проверочная руда", "Алмазная руда", "Изумрудная руда");
   private final FloatSetting checkDistance = new FloatSetting(
      this, "Интервал проверки", 25.0F, 5.0F, 100.0F, 1.0F
   );
   private boolean descending;
   private BlockPos blockToBreak;
   private BlockPos pendingOrePos;
   private BlockPos lastCheckPos;
   private long lastDamageTime;
   private boolean working;

   @Override
   protected void onEnable() {
      this.startWork();
   }

   private void startWork() {
      if (mc.player != null && this.hasRequiredItems()) {
         this.descending = true;
         this.working = true;
         this.blockToBreak = null;
         this.pendingOrePos = null;
         this.lastCheckPos = mc.player.blockPosition();
         this.lastDamageTime = 0L;
         ChatMessageUtils.addChatMessage("§aFT BaseFinder запущен. Целевая высота: §f" + this.targetY.getValue().intValue());
      } else {
         ChatMessageUtils.addChatMessage("§cFT BaseFinder: нужна кирка с Шёлковым касанием и проверочная руда в хотбаре");
         this.working = false;
      }
   }

   private void stopWork() {
      this.working = false;
      this.releaseKeys();
      TargetESP.resetParentTimeout();
      ChatMessageUtils.addChatMessage("§eFT BaseFinder: работа остановлена");
   }

   @Override
   protected void onDisable() {
      this.releaseKeys();
      TargetESP.resetParentTimeout();
      this.blockToBreak = null;
      this.pendingOrePos = null;
      this.lastCheckPos = null;
      this.working = false;
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (mc.player != null && mc.level != null && mc.gameMode != null) {
         if (this.working) {
            if (mc.player.hurtTime > 0) {
               this.lastDamageTime = System.currentTimeMillis();
            }

            if (this.lastDamageTime != 0L
               && System.currentTimeMillis() - this.lastDamageTime < 5000L
               && !mc.level.getEntitiesOfClass(Monster.class, mc.player.getBoundingBox().inflate(5.0), var0 -> true).isEmpty()) {
               ChatMessageUtils.addChatMessage("§cFT BaseFinder остановлен: рядом обнаружен атакующий моб");
               this.setEnabled(false);
            } else {
               if (this.pendingOrePos != null && mc.level.isEmptyBlock(this.pendingOrePos)) {
                  if (!this.tryPlaceOre(this.pendingOrePos)) {
                     ChatMessageUtils.addChatMessage("§6Приват найден рядом с §a" + this.pendingOrePos.toShortString());
                     this.setEnabled(false);
                     return;
                  }

                  this.mineBackOre(this.pendingOrePos);
                  this.pendingOrePos = null;
               }

               if (this.blockToBreak != null) {
                  if (!mc.level.isEmptyBlock(this.blockToBreak)) {
                     this.processBlockMining(this.blockToBreak);
                     return;
                  }

                  this.blockToBreak = null;
               }

               if (this.descending) {
                  this.handleDescending();
               } else {
                  this.handleTunneling();
               }
            }
         }
      }
   }

   private void handleDescending() {
      BlockPos var1 = mc.player.blockPosition();
      BlockPos var2 = var1.below();
      if (this.isLiquidBelow(var2)) {
         BlockPos var3 = this.findBestSafePoint(var1);
         if (var3 == null) {
            ChatMessageUtils.addChatMessage("§cFT BaseFinder: безопасный обход не найден");
            this.setEnabled(false);
         } else {
            this.moveTowards(var3);
         }
      } else if (mc.player.getY() <= (double)this.targetY.getValue().floatValue()) {
         this.descending = false;
         this.releaseKeys();
         ChatMessageUtils.addChatMessage("§aЦелевая высота достигнута. Начинаю туннель");
      } else {
         if (!mc.level.isEmptyBlock(var2)) {
            this.blockToBreak = var2;
         }
      }
   }

   private void handleTunneling() {
      Direction var1 = this.selectedDirection();
      BlockPos var2 = mc.player.blockPosition();
      BlockPos var3 = var2.relative(var1);
      BlockPos var4 = var3.above();
      BlockPos var5 = var3.below();
      if (mc.level.getBlockState(var3).liquid() || mc.level.getBlockState(var4).liquid()) {
         this.direction.set(directionName(var1.getClockWise()));
      } else if (mc.level.getBlockState(var5).isAir() || mc.level.getBlockState(var5).liquid()) {
         this.placeBridge(var5);
      } else if (this.isBlockPassable(var3) && this.isBlockPassable(var4)) {
         this.moveForward();
         if (this.lastCheckPos == null) {
            this.lastCheckPos = var2;
         }

         if (Math.sqrt(var2.distSqr(this.lastCheckPos)) >= (double)this.checkDistance.getValue().floatValue()) {
            this.releaseKeys();
            this.checkBaseWithOre(var1);
            this.lastCheckPos = var2;
         }
      } else {
         this.releaseKeys();
         this.blockToBreak = !this.isBlockPassable(var3) ? var3 : var4;
      }
   }

   private void processBlockMining(BlockPos var1) {
      if (mc.level.getBlockState(var1).liquid()) {
         ChatMessageUtils.addChatMessage("§cFT BaseFinder остановлен: впереди жидкость");
         this.setEnabled(false);
      } else {
         this.selectBestTool(mc.level.getBlockState(var1));
         this.rotateTo(var1);
         if (mc.gameMode.continueDestroyBlock(var1, Direction.UP)) {
            mc.player.swingAndResetAttackStrength(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
         }
      }
   }

   private void checkBaseWithOre(Direction var1) {
      BlockPos var2 = mc.player.blockPosition().relative(var1.getClockWise()).above();
      if (!mc.level.isEmptyBlock(var2)) {
         this.blockToBreak = var2;
         this.pendingOrePos = var2;
      }
   }

   private void placeBridge(BlockPos var1) {
      int var2 = this.findFillerBlock();
      if (var2 == -1) {
         ChatMessageUtils.addChatMessage("§cFT BaseFinder: нет блоков для моста");
         this.setEnabled(false);
      } else {
         this.releaseKeys();
         mc.player.getInventory().setSelectedSlot(var2);
         BlockPos var3 = var1.below();
         this.rotateTo(var1);
         BlockHitResult var4 = new BlockHitResult(Vec3.atCenterOf(var3), Direction.UP, var3, false);
         mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, var4);
         mc.player.swingAndResetAttackStrength(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
      }
   }

   private boolean tryPlaceOre(BlockPos var1) {
      int var2 = this.findOreSlot();
      if (var2 == -1) {
         return false;
      } else {
         int var3 = mc.player.getInventory().getSelectedSlot();
         mc.player.getInventory().setSelectedSlot(var2);
         BlockPos var4 = var1.below();
         this.rotateTo(var1);
         mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(var4), Direction.UP, var4, false));
         mc.player.swingAndResetAttackStrength(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
         boolean var5 = !mc.level.isEmptyBlock(var1);
         mc.player.getInventory().setSelectedSlot(var3);
         return var5;
      }
   }

   private void mineBackOre(BlockPos var1) {
      int var2 = this.findSilkTouchPickaxe();
      if (var2 != -1) {
         int var3 = mc.player.getInventory().getSelectedSlot();
         mc.player.getInventory().setSelectedSlot(var2);
         this.rotateTo(var1);
         mc.gameMode.continueDestroyBlock(var1, Direction.UP);
         mc.player.swingAndResetAttackStrength(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
         mc.player.getInventory().setSelectedSlot(var3);
      }
   }

   private void moveTowards(BlockPos var1) {
      this.rotateTo(var1);
      double var2 = (double)var1.getX() + 0.5 - mc.player.getX();
      double var4 = (double)var1.getZ() + 0.5 - mc.player.getZ();
      if (Math.sqrt(var2 * var2 + var4 * var4) > 0.35) {
         mc.options.keyUp.setDown(true);
         mc.options.keyJump.setDown(mc.player.horizontalCollision);
      } else {
         mc.options.keyUp.setDown(false);
         mc.options.keyJump.setDown(false);
      }
   }

   private void moveForward() {
      mc.options.keyUp.setDown(true);
      mc.options.keyShift.setDown(false);
   }

   private void releaseKeys() {
      mc.options.keyUp.setDown(false);
      mc.options.keyJump.setDown(false);
      mc.options.keyShift.setDown(false);
   }

   private void rotateTo(BlockPos var1) {
      Vec3 var2 = Vec3.atCenterOf(var1);
      Vec3 var3 = mc.player.getEyePosition();
      double var4 = var2.x - var3.x;
      double var6 = var2.y - var3.y;
      double var8 = var2.z - var3.z;
      float var10 = (float)Math.toDegrees(Math.atan2(var8, var4)) - 90.0F;
      float var11 = (float)(-Math.toDegrees(Math.atan2(var6, Math.sqrt(var4 * var4 + var8 * var8))));
      TargetESP.update(new RotationState(var10, Mth.clamp(var11, -90.0F, 90.0F)), 140.0F, 140.0F, 6, 1);
   }

   private Direction selectedDirection() {
      String var1 = this.direction.getValue();

      return switch (var1) {
         case "Восток" -> Direction.EAST;
         case "Юг" -> Direction.SOUTH;
         case "Запад" -> Direction.WEST;
         default -> Direction.NORTH;
      };
   }

   private boolean isLiquidBelow(BlockPos var1) {
      for (int var2 = 0; var2 < 5; var2++) {
         if (mc.level.getBlockState(var1.below(var2)).liquid()) {
            return true;
         }
      }

      return false;
   }

   private BlockPos findBestSafePoint(BlockPos var1) {
      BlockPos var2 = null;
      double var3 = Double.MAX_VALUE;

      for (int var5 = -10; var5 <= 10; var5++) {
         for (int var6 = -10; var6 <= 10; var6++) {
            BlockPos var7 = var1.offset(var5, 0, var6);
            if (this.isValidSafeSpot(var7) && var1.distSqr(var7) < var3) {
               var2 = var7;
               var3 = var1.distSqr(var7);
            }
         }
      }

      return var2;
   }

   private boolean isValidSafeSpot(BlockPos var1) {
      if (mc.level.getBlockState(var1).isAir() && mc.level.getBlockState(var1.above()).isAir()) {
         for (int var2 = 0; var2 <= 5; var2++) {
            if (mc.level.getBlockState(var1.below(var2)).liquid()) {
               return false;
            }
         }

         return !mc.level.getBlockState(var1.below()).isAir();
      } else {
         return false;
      }
   }

   private boolean isBlockPassable(BlockPos var1) {
      return !mc.level.getBlockState(var1).canOcclude();
   }

   private int findFillerBlock() {
      for (int var1 = 0; var1 < 9; var1++) {
         String var2 = mc.player.getInventory().getItem(var1).getItem().toString();
         if (var2.contains("stone") || var2.contains("dirt") || var2.contains("cobble") || var2.contains("deepslate") || var2.contains("netherrack")) {
            return var1;
         }
      }

      return -1;
   }

   private int findOreSlot() {
      for (int var1 = 0; var1 < 9; var1++) {
         ItemStack var2 = mc.player.getInventory().getItem(var1);
         if (this.oreType.is("Алмазная руда") && var2.is(Items.DIAMOND_ORE)) {
            return var1;
         }

         if (this.oreType.is("Изумрудная руда") && var2.is(Items.EMERALD_ORE)) {
            return var1;
         }
      }

      return -1;
   }

   private int findSilkTouchPickaxe() {
      for (int var1 = 0; var1 < 9; var1++) {
         ItemStack var2 = mc.player.getInventory().getItem(var1);
         if (isPickaxe(var2)) {
            ItemEnchantments var3 = (ItemEnchantments)var2.get(DataComponents.ENCHANTMENTS);
            if (var3 != null) {
               for (Holder var5 : var3.keySet()) {
                  if (var5.is(Enchantments.SILK_TOUCH)) {
                     return var1;
                  }
               }
            }
         }
      }

      return -1;
   }

   private static boolean isPickaxe(ItemStack var0) {
      return var0.is(Items.WOODEN_PICKAXE)
         || var0.is(Items.STONE_PICKAXE)
         || var0.is(Items.COPPER_PICKAXE)
         || var0.is(Items.IRON_PICKAXE)
         || var0.is(Items.GOLDEN_PICKAXE)
         || var0.is(Items.DIAMOND_PICKAXE)
         || var0.is(Items.NETHERITE_PICKAXE);
   }

   private void selectBestTool(BlockState var1) {
      int var2 = -1;
      float var3 = 0.0F;

      for (int var4 = 0; var4 < 9; var4++) {
         ItemStack var5 = mc.player.getInventory().getItem(var4);
         Tool var6 = (Tool)var5.get(DataComponents.TOOL);
         float var7 = var6 == null ? 1.0F : var6.getMiningSpeed(var1);
         if (var7 > var3) {
            var3 = var7;
            var2 = var4;
         }
      }

      if (var2 >= 0) {
         mc.player.getInventory().setSelectedSlot(var2);
      }
   }

   private static String directionName(Direction var0) {
      return switch (var0) {
         case EAST -> "Восток";
         case SOUTH -> "Юг";
         case WEST -> "Запад";
         default -> "Север";
      };
   }

   private boolean hasRequiredItems() {
      return this.findSilkTouchPickaxe() != -1 && this.findOreSlot() != -1;
   }
}
