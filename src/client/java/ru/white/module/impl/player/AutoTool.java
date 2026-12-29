package ru.white.module.impl.player;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.utils.math.StopwatchTimer;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;

@ModuleInfoAnnotation(
   name = "Auto Tool",
   desc = "Автоматически выбирает лучший инструмент",
   category = ModuleCategory.PLAYER
)
@Environment(EnvType.CLIENT)
public class AutoTool extends Module {
   private static final long SWAP_STOP_MS = 60L;
   private AutoTool.MoluchClient state = AutoTool.MoluchClient.IDLE;
   private final StopwatchTimer timer = new StopwatchTimer();
   private int toolSlot = -1;
   private int previousHotbarSlot = -1;

   @PriorityAnnotation
   public void onUpdate(TickEvent var1) {
      if (mc.player == null || mc.level == null || mc.gameMode == null) {
         this.state = AutoTool.MoluchClient.IDLE;
         this.toolSlot = -1;
         this.previousHotbarSlot = -1;
      } else if (mc.gui.screen() == null) {
         switch (this.state) {
            case IDLE:
               this.tryStart();
               break;
            case PREPARE_SWAP:
               this.prepareSwap();
               break;
            case MINING:
               this.continueMining();
               break;
            case PREPARE_RESTORE:
               this.prepareRestore();
         }
      }
   }

   @Override
   public void onDisable() {
      this.abort();
      super.onDisable();
   }

   private void tryStart() {
      BlockState var1 = this.getTargetState();
      if (var1 != null && mc.options.keyAttack.isDown()) {
         int var2 = this.findBestTool(var1);
         int var3 = mc.player.getInventory().getSelectedSlot();
         if (var2 != -1 && var2 != var3) {
            this.toolSlot = var2;
            this.previousHotbarSlot = var3;
            if (var2 < 9) {
               mc.player.getInventory().setSelectedSlot(var2);
               mc.gameMode.ensureHasSentCarriedItem();
               this.state = AutoTool.MoluchClient.MINING;
            } else {
               this.timer.reset();
               this.state = AutoTool.MoluchClient.PREPARE_SWAP;
            }
         }
      }
   }

   private void prepareSwap() {
      if (mc.options.keyAttack.isDown() && this.getTargetState() != null) {
         this.setKey(false);
         if (this.timer.hasTimePassed(60L)) {
            this.setKey(true);
            this.swapInventoryTool();
            this.state = AutoTool.MoluchClient.MINING;
         }
      } else {
         this.reset();
      }
   }

   private void continueMining() {
      BlockState var1 = this.getTargetState();
      if (mc.options.keyAttack.isDown() && var1 != null) {
         if (this.toolSlot < 9) {
            int var2 = this.findBestTool(var1);
            if (var2 != -1 && var2 < 9 && var2 != mc.player.getInventory().getSelectedSlot()) {
               this.toolSlot = var2;
               mc.player.getInventory().setSelectedSlot(var2);
               mc.gameMode.ensureHasSentCarriedItem();
            }
         }
      } else {
         if (this.toolSlot < 9) {
            this.restoreSelectedSlot();
            this.reset();
         } else {
            this.timer.reset();
            this.state = AutoTool.MoluchClient.PREPARE_RESTORE;
         }
      }
   }

   private void prepareRestore() {
      this.setKey(false);
      if (this.timer.hasTimePassed(60L)) {
         this.swapInventoryTool();
         this.closeInventorySilent();
         this.reset();
      }
   }

   private void swapInventoryTool() {
      if (this.toolSlot >= 9 && this.previousHotbarSlot >= 0 && this.previousHotbarSlot <= 8) {
         mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, this.toolSlot, this.previousHotbarSlot, ContainerInput.SWAP, mc.player);
      }
   }

   private void closeInventorySilent() {
      mc.player.connection.send(new ServerboundContainerClosePacket(mc.player.inventoryMenu.containerId));
      mc.player.closeContainer();
   }

   private void restoreSelectedSlot() {
      if (this.previousHotbarSlot >= 0 && this.previousHotbarSlot <= 8) {
         mc.player.getInventory().setSelectedSlot(this.previousHotbarSlot);
         mc.gameMode.ensureHasSentCarriedItem();
      }
   }

   private BlockState getTargetState() {
      if (mc.hitResult instanceof BlockHitResult var1 && var1.getType() == Type.BLOCK) {
         return mc.level.getBlockState(var1.getBlockPos());
      }

      return null;
   }

   private int findBestTool(BlockState var1) {
      int var2 = mc.player.getInventory().getSelectedSlot();
      int var3 = this.isUsable(mc.player.getInventory().getItem(var2)) ? var2 : -1;
      float var4 = var3 == -1 ? 1.0F : mc.player.getInventory().getItem(var3).getDestroySpeed(var1);
      boolean var5 = var3 != -1 && (!var1.requiresCorrectToolForDrops() || mc.player.getInventory().getItem(var3).isCorrectToolForDrops(var1));

      for (int var6 = 0; var6 < 36; var6++) {
         ItemStack var7 = mc.player.getInventory().getItem(var6);
         if (this.isUsable(var7)) {
            float var8 = var7.getDestroySpeed(var1);
            boolean var9 = !var1.requiresCorrectToolForDrops() || var7.isCorrectToolForDrops(var1);
            if (var9 && !var5 || var9 == var5 && var8 > var4) {
               var3 = var6;
               var4 = var8;
               var5 = var9;
            }
         }
      }

      return var3;
   }

   private boolean isUsable(ItemStack var1) {
      return !var1.isEmpty() && (!var1.isDamageableItem() || var1.getMaxDamage() - var1.getDamageValue() > 1);
   }

   private void reset() {
      this.setKey(true);
      this.state = AutoTool.MoluchClient.IDLE;
      this.toolSlot = -1;
      this.previousHotbarSlot = -1;
   }

   private void abort() {
      if (mc.player != null && mc.gameMode != null) {
         if (this.state == AutoTool.MoluchClient.MINING
            || this.state == AutoTool.MoluchClient.PREPARE_RESTORE) {
            if (this.toolSlot >= 9) {
               this.swapInventoryTool();
               this.closeInventorySilent();
            } else {
               this.restoreSelectedSlot();
            }
         }

         this.setKey(true);
      }

      this.state = AutoTool.MoluchClient.IDLE;
      this.toolSlot = -1;
      this.previousHotbarSlot = -1;
   }

   private void setKey(boolean var1) {
      KeyMapping[] var2 = new KeyMapping[]{
         mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keyJump
      };

      for (KeyMapping var6 : var2) {
         boolean var7 = var1 && InputConstants.isKeyDown(var6.getDefaultKey().getValue());
         var6.setDown(var7);
      }
   }

   @Environment(EnvType.CLIENT)
   static enum MoluchClient {
      IDLE,
      PREPARE_SWAP,
      MINING,
      PREPARE_RESTORE;
   }
}

