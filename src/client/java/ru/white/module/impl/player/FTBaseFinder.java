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
import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.component.type.ToolComponent;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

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
         this.lastCheckPos = mc.player.getBlockPos();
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
      if (mc.player != null && mc.world != null && mc.interactionManager != null) {
         if (this.working) {
            if (mc.player.hurtTime > 0) {
               this.lastDamageTime = System.currentTimeMillis();
            }

            if (this.lastDamageTime != 0L
               && System.currentTimeMillis() - this.lastDamageTime < 5000L
               && !mc.world.getEntitiesByClass(HostileEntity.class, mc.player.getBoundingBox().expand(5.0), var0 -> true).isEmpty()) {
               ChatMessageUtils.addChatMessage("§cFT BaseFinder остановлен: рядом обнаружен атакующий моб");
               this.setEnabled(false);
            } else {
               if (this.pendingOrePos != null && mc.world.isAir(this.pendingOrePos)) {
                  if (!this.tryPlaceOre(this.pendingOrePos)) {
                     ChatMessageUtils.addChatMessage("§6Приват найден рядом с §a" + this.pendingOrePos.toShortString());
                     this.setEnabled(false);
                     return;
                  }

                  this.mineBackOre(this.pendingOrePos);
                  this.pendingOrePos = null;
               }

               if (this.blockToBreak != null) {
                  if (!mc.world.isAir(this.blockToBreak)) {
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
      BlockPos var1 = mc.player.getBlockPos();
      BlockPos var2 = var1.down();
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
         if (!mc.world.isAir(var2)) {
            this.blockToBreak = var2;
         }
      }
   }

   private void handleTunneling() {
      Direction var1 = this.selectedDirection();
      BlockPos var2 = mc.player.getBlockPos();
      BlockPos var3 = var2.offset(var1);
      BlockPos var4 = var3.up();
      BlockPos var5 = var3.down();
      if (mc.world.getBlockState(var3).isLiquid() || mc.world.getBlockState(var4).isLiquid()) {
         this.direction.set(directionName(var1.rotateYClockwise()));
      } else if (mc.world.getBlockState(var5).isAir() || mc.world.getBlockState(var5).isLiquid()) {
         this.placeBridge(var5);
      } else if (this.isBlockPassable(var3) && this.isBlockPassable(var4)) {
         this.moveForward();
         if (this.lastCheckPos == null) {
            this.lastCheckPos = var2;
         }

         if (Math.sqrt(var2.getSquaredDistance(this.lastCheckPos)) >= (double)this.checkDistance.getValue().floatValue()) {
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
      if (mc.world.getBlockState(var1).isLiquid()) {
         ChatMessageUtils.addChatMessage("§cFT BaseFinder остановлен: впереди жидкость");
         this.setEnabled(false);
      } else {
         this.selectBestTool(mc.world.getBlockState(var1));
         this.rotateTo(var1);
         if (mc.interactionManager.updateBlockBreakingProgress(var1, Direction.UP)) {
            mc.player.swingHand(Hand.MAIN_HAND);
         }
      }
   }

   private void checkBaseWithOre(Direction var1) {
      BlockPos var2 = mc.player.getBlockPos().offset(var1.rotateYClockwise()).up();
      if (!mc.world.isAir(var2)) {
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
         BlockPos var3 = var1.down();
         this.rotateTo(var1);
         BlockHitResult var4 = new BlockHitResult(var3.toCenterPos(), Direction.UP, var3, false);
         mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, var4);
         mc.player.swingHand(Hand.MAIN_HAND);
      }
   }

   private boolean tryPlaceOre(BlockPos var1) {
      int var2 = this.findOreSlot();
      if (var2 == -1) {
         return false;
      } else {
         int var3 = mc.player.getInventory().getSelectedSlot();
         mc.player.getInventory().setSelectedSlot(var2);
         BlockPos var4 = var1.down();
         this.rotateTo(var1);
         mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, new BlockHitResult(var4.toCenterPos(), Direction.UP, var4, false));
         mc.player.swingHand(Hand.MAIN_HAND);
         boolean var5 = !mc.world.isAir(var1);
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
         mc.interactionManager.updateBlockBreakingProgress(var1, Direction.UP);
         mc.player.swingHand(Hand.MAIN_HAND);
         mc.player.getInventory().setSelectedSlot(var3);
      }
   }

   private void moveTowards(BlockPos var1) {
      this.rotateTo(var1);
      double var2 = (double)var1.getX() + 0.5 - mc.player.getX();
      double var4 = (double)var1.getZ() + 0.5 - mc.player.getZ();
      if (Math.sqrt(var2 * var2 + var4 * var4) > 0.35) {
         mc.options.forwardKey.setPressed(true);
         mc.options.jumpKey.setPressed(mc.player.horizontalCollision);
      } else {
         mc.options.forwardKey.setPressed(false);
         mc.options.jumpKey.setPressed(false);
      }
   }

   private void moveForward() {
      mc.options.forwardKey.setPressed(true);
      mc.options.sneakKey.setPressed(false);
   }

   private void releaseKeys() {
      mc.options.forwardKey.setPressed(false);
      mc.options.jumpKey.setPressed(false);
      mc.options.sneakKey.setPressed(false);
   }

   private void rotateTo(BlockPos var1) {
      Vec3d var2 = var1.toCenterPos();
      Vec3d var3 = mc.player.getEyePos();
      double var4 = var2.x - var3.x;
      double var6 = var2.y - var3.y;
      double var8 = var2.z - var3.z;
      float var10 = (float)Math.toDegrees(Math.atan2(var8, var4)) - 90.0F;
      float var11 = (float)(-Math.toDegrees(Math.atan2(var6, Math.sqrt(var4 * var4 + var8 * var8))));
      TargetESP.update(new RotationState(var10, MathHelper.clamp(var11, -90.0F, 90.0F)), 140.0F, 140.0F, 6, 1);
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
         if (mc.world.getBlockState(var1.down(var2)).isLiquid()) {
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
            BlockPos var7 = var1.add(var5, 0, var6);
            if (this.isValidSafeSpot(var7) && var1.getSquaredDistance(var7) < var3) {
               var2 = var7;
               var3 = var1.getSquaredDistance(var7);
            }
         }
      }

      return var2;
   }

   private boolean isValidSafeSpot(BlockPos var1) {
      if (mc.world.getBlockState(var1).isAir() && mc.world.getBlockState(var1.up()).isAir()) {
         for (int var2 = 0; var2 <= 5; var2++) {
            if (mc.world.getBlockState(var1.down(var2)).isLiquid()) {
               return false;
            }
         }

         return !mc.world.getBlockState(var1.down()).isAir();
      } else {
         return false;
      }
   }

   private boolean isBlockPassable(BlockPos var1) {
      return !mc.world.getBlockState(var1).isOpaque();
   }

   private int findFillerBlock() {
      for (int var1 = 0; var1 < 9; var1++) {
         String var2 = mc.player.getInventory().getStack(var1).getItem().toString();
         if (var2.contains("stone") || var2.contains("dirt") || var2.contains("cobble") || var2.contains("deepslate") || var2.contains("netherrack")) {
            return var1;
         }
      }

      return -1;
   }

   private int findOreSlot() {
      for (int var1 = 0; var1 < 9; var1++) {
         ItemStack var2 = mc.player.getInventory().getStack(var1);
         if (this.oreType.is("Алмазная руда") && var2.isOf(Items.DIAMOND_ORE)) {
            return var1;
         }

         if (this.oreType.is("Изумрудная руда") && var2.isOf(Items.EMERALD_ORE)) {
            return var1;
         }
      }

      return -1;
   }

   private int findSilkTouchPickaxe() {
      for (int var1 = 0; var1 < 9; var1++) {
         ItemStack var2 = mc.player.getInventory().getStack(var1);
         if (isPickaxe(var2)) {
            ItemEnchantmentsComponent var3 = (ItemEnchantmentsComponent)var2.get(DataComponentTypes.ENCHANTMENTS);
            if (var3 != null) {
               for (RegistryEntry var5 : var3.getEnchantments()) {
                  if (var5.matchesKey(Enchantments.SILK_TOUCH)) {
                     return var1;
                  }
               }
            }
         }
      }

      return -1;
   }

   private static boolean isPickaxe(ItemStack var0) {
      return var0.isOf(Items.WOODEN_PICKAXE)
         || var0.isOf(Items.STONE_PICKAXE)
         || var0.isOf(Items.COPPER_PICKAXE)
         || var0.isOf(Items.IRON_PICKAXE)
         || var0.isOf(Items.GOLDEN_PICKAXE)
         || var0.isOf(Items.DIAMOND_PICKAXE)
         || var0.isOf(Items.NETHERITE_PICKAXE);
   }

   private void selectBestTool(BlockState var1) {
      int var2 = -1;
      float var3 = 0.0F;

      for (int var4 = 0; var4 < 9; var4++) {
         ItemStack var5 = mc.player.getInventory().getStack(var4);
         ToolComponent var6 = (ToolComponent)var5.get(DataComponentTypes.TOOL);
         float var7 = var6 == null ? 1.0F : var6.getSpeed(var1);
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
