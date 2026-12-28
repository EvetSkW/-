package ru.white.module.impl.player;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.utils.math.StopwatchTimer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;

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
      if (mc.player == null || mc.world == null || mc.interactionManager == null) {
         this.state = AutoTool.MoluchClient.IDLE;
         this.toolSlot = -1;
         this.previousHotbarSlot = -1;
      } else if (mc.currentScreen == null) {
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
      if (var1 != null && mc.options.attackKey.isPressed()) {
         int var2 = this.findBestTool(var1);
         int var3 = mc.player.getInventory().getSelectedSlot();
         if (var2 != -1 && var2 != var3) {
            this.toolSlot = var2;
            this.previousHotbarSlot = var3;
            if (var2 < 9) {
               mc.player.getInventory().setSelectedSlot(var2);
               mc.interactionManager.syncSelectedSlot();
               this.state = AutoTool.MoluchClient.MINING;
            } else {
               this.timer.reset();
               this.state = AutoTool.MoluchClient.PREPARE_SWAP;
            }
         }
      }
   }

   private void prepareSwap() {
      if (mc.options.attackKey.isPressed() && this.getTargetState() != null) {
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
      if (mc.options.attackKey.isPressed() && var1 != null) {
         if (this.toolSlot < 9) {
            int var2 = this.findBestTool(var1);
            if (var2 != -1 && var2 < 9 && var2 != mc.player.getInventory().getSelectedSlot()) {
               this.toolSlot = var2;
               mc.player.getInventory().setSelectedSlot(var2);
               mc.interactionManager.syncSelectedSlot();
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
         mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, this.toolSlot, this.previousHotbarSlot, SlotActionType.SWAP, mc.player);
      }
   }

   private void closeInventorySilent() {
      mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(mc.player.playerScreenHandler.syncId));
      mc.player.closeHandledScreen();
   }

   private void restoreSelectedSlot() {
      if (this.previousHotbarSlot >= 0 && this.previousHotbarSlot <= 8) {
         mc.player.getInventory().setSelectedSlot(this.previousHotbarSlot);
         mc.interactionManager.syncSelectedSlot();
      }
   }

   private BlockState getTargetState() {
      if (mc.crosshairTarget instanceof BlockHitResult var1 && var1.getType() == Type.BLOCK) {
         return mc.world.getBlockState(var1.getBlockPos());
      }

      return null;
   }

   private int findBestTool(BlockState var1) {
      int var2 = mc.player.getInventory().getSelectedSlot();
      int var3 = this.isUsable(mc.player.getInventory().getStack(var2)) ? var2 : -1;
      float var4 = var3 == -1 ? 1.0F : mc.player.getInventory().getStack(var3).getMiningSpeedMultiplier(var1);
      boolean var5 = var3 != -1 && (!var1.isToolRequired() || mc.player.getInventory().getStack(var3).isSuitableFor(var1));

      for (int var6 = 0; var6 < 36; var6++) {
         ItemStack var7 = mc.player.getInventory().getStack(var6);
         if (this.isUsable(var7)) {
            float var8 = var7.getMiningSpeedMultiplier(var1);
            boolean var9 = !var1.isToolRequired() || var7.isSuitableFor(var1);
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
      return !var1.isEmpty() && (!var1.isDamageable() || var1.getMaxDamage() - var1.getDamage() > 1);
   }

   private void reset() {
      this.setKey(true);
      this.state = AutoTool.MoluchClient.IDLE;
      this.toolSlot = -1;
      this.previousHotbarSlot = -1;
   }

   private void abort() {
      if (mc.player != null && mc.interactionManager != null) {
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
      KeyBinding[] var2 = new KeyBinding[]{
         mc.options.forwardKey, mc.options.backKey, mc.options.leftKey, mc.options.rightKey, mc.options.jumpKey
      };

      for (KeyBinding var6 : var2) {
         boolean var7 = var1 && InputUtil.isKeyPressed(mc.getWindow(), var6.getDefaultKey().getCode());
         var6.setPressed(var7);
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

