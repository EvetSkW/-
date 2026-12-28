package ru.white.module.impl.movement;

import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.SlowEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.math.SimpleTimer;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec2;

@ModuleInfoAnnotation(
   name = "No Slow",
   category = ModuleCategory.MOVEMENT,
   desc = "Позволяет использавать придметы без замедления"
)
@Environment(EnvType.CLIENT)
public class NoSlow extends Module {
   public ModeSetting type = new ModeSetting(this, "Режим", "ФанТайм", "Грим", "Тики", "Обычный");
   private int ticks = 0;
   private int cycleCounter = 0;
   private boolean crossbowSwapped = false;
   private int savedCrossbowSlot = -1;
   private boolean wasPressingUseWithFood = false;
   private final SimpleTimer swapWatch = new SimpleTimer();
   private boolean bypassActive = false;
   private boolean bypassSwapped = false;
   private int pendingSwapSlot = -1;
   private boolean pendingIsRestore = false;

   @Override
   public void onDisable() {
      if (this.crossbowSwapped && mc.player != null) {
         this.swapSlotWithOffhand(this.savedCrossbowSlot);
         mc.player.connection.send(new ServerboundContainerClosePacket(mc.player.containerMenu.containerId));
      }

      this.setKey(true);
      this.crossbowSwapped = false;
      this.savedCrossbowSlot = -1;
      this.wasPressingUseWithFood = false;
      this.bypassActive = false;
      this.bypassSwapped = false;
      this.pendingSwapSlot = -1;
   }

   private int findCrossbowInInventory() {
      for (int var1 = 0; var1 < 9; var1++) {
         if (((ItemStack)mc.player.getInventory().getNonEquipmentItems().get(var1)).getItem() instanceof CrossbowItem) {
            return var1;
         }
      }

      for (int var2 = 9; var2 < 36; var2++) {
         if (((ItemStack)mc.player.getInventory().getNonEquipmentItems().get(var2)).getItem() instanceof CrossbowItem) {
            return var2;
         }
      }

      return -1;
   }

   private void swapSlotWithOffhand(int var1) {
      int var2 = var1 < 9 ? 36 + var1 : var1;
      if (!mc.player.isSprinting()) {
         mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, var2, 40, ContainerInput.SWAP, mc.player);
      }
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

   private void triggerSwap(int var1, boolean var2) {
      this.pendingSwapSlot = var1;
      this.pendingIsRestore = var2;
      this.bypassActive = true;
      this.bypassSwapped = false;
      this.setKey(false);
      this.swapWatch.reset();
   }

   @PriorityAnnotation
   public void onSlow(SlowEvent var1) {
      InteractionHand var2 = mc.player.getUsedItemHand();
      InteractionHand var3 = var2.equals(InteractionHand.MAIN_HAND) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
      switch (var1.getType()) {
         case 1:
            if (this.type.is("Обычный")) {
               var1.cancel();
            }

            if (this.type.is("Тики")) {
               int[] var4 = new int[]{2, 2, 2};
               int var5 = var4[this.cycleCounter % 2];
               if (this.ticks >= var5) {
                  var1.cancel();
                  this.ticks = 0;
                  this.cycleCounter++;
               }
            }

            if (this.type.is("ФанТайм") && (float)this.ticks > 0.0F && (float)mc.player.getTicksUsingItem() > 1.0F) {
               boolean var9 = mc.player.getMainHandItem().getItem() instanceof CrossbowItem;
               boolean var10 = mc.player.getOffhandItem().getItem() instanceof CrossbowItem;
               BlockPos var6 = new BlockPos(
                  (int)Math.floor(mc.player.getX()), (int)Math.floor(mc.player.getY()), (int)Math.floor(mc.player.getZ())
               );
               BlockState var7 = mc.level.getBlockState(var6);
               Block var8 = var7.getBlock();
               if (var8 == Blocks.SNOW && mc.player.onGround()) {
                  var1.cancel();
               }

               if (var9 || var10) {
                  var1.cancel();
               }
            }

            if (this.type.is("Грим")
               && (
                  mc.player.getOffhandItem().getUseAnimation().equals(ItemUseAnimation.NONE)
                     || mc.player.getMainHandItem().getUseAnimation().equals(ItemUseAnimation.NONE)
               )) {
               this.interactItem(var2);
               this.interactItem(var3);
               var1.cancel();
            }
      }
   }

   public void sendSequencedPacket(PredictiveAction var1) {
      mc.gameMode.startPrediction(mc.level, var1);
   }

   public void interactItem(InteractionHand var1) {
      this.interactItem(var1, new Vec2(mc.player.getYRot(), mc.player.getXRot()));
   }

   public void interactItem(InteractionHand var1, Vec2 var2) {
      this.sendSequencedPacket(var2x -> new ServerboundUseItemPacket(var1, var2x, var2.x, var2.y));
   }

   @PriorityAnnotation
   public void onUpdate(CooldownTickEvent var1) {
      if (!mc.player.isAutoSpinAttack()) {
         if (mc.player.isUsingItem()) {
            this.ticks++;
         } else {
            this.ticks = 0;
            this.cycleCounter = 0;
         }
      }

      if (this.type.is("ФанТайм")) {
      }
   }
}
