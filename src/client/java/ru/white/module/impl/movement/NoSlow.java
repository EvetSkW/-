package ru.white.module.impl.movement;

import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.SlowEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.math.SimpleTimer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.network.SequencedPacketCreator;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.consume.UseAction;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec2f;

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
         mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(mc.player.currentScreenHandler.syncId));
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
         if (((ItemStack)mc.player.getInventory().getMainStacks().get(var1)).getItem() instanceof CrossbowItem) {
            return var1;
         }
      }

      for (int var2 = 9; var2 < 36; var2++) {
         if (((ItemStack)mc.player.getInventory().getMainStacks().get(var2)).getItem() instanceof CrossbowItem) {
            return var2;
         }
      }

      return -1;
   }

   private void swapSlotWithOffhand(int var1) {
      int var2 = var1 < 9 ? 36 + var1 : var1;
      if (!mc.player.isSprinting()) {
         mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, var2, 40, SlotActionType.SWAP, mc.player);
      }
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
      Hand var2 = mc.player.getActiveHand();
      Hand var3 = var2.equals(Hand.MAIN_HAND) ? Hand.OFF_HAND : Hand.MAIN_HAND;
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

            if (this.type.is("ФанТайм") && (float)this.ticks > 0.0F && (float)mc.player.getItemUseTime() > 1.0F) {
               boolean var9 = mc.player.getMainHandStack().getItem() instanceof CrossbowItem;
               boolean var10 = mc.player.getOffHandStack().getItem() instanceof CrossbowItem;
               BlockPos var6 = new BlockPos(
                  (int)Math.floor(mc.player.getX()), (int)Math.floor(mc.player.getY()), (int)Math.floor(mc.player.getZ())
               );
               BlockState var7 = mc.world.getBlockState(var6);
               Block var8 = var7.getBlock();
               if (var8 == Blocks.SNOW && mc.player.isOnGround()) {
                  var1.cancel();
               }

               if (var9 || var10) {
                  var1.cancel();
               }
            }

            if (this.type.is("Грим")
               && (
                  mc.player.getOffHandStack().getUseAction().equals(UseAction.NONE)
                     || mc.player.getMainHandStack().getUseAction().equals(UseAction.NONE)
               )) {
               this.interactItem(var2);
               this.interactItem(var3);
               var1.cancel();
            }
      }
   }

   public void sendSequencedPacket(SequencedPacketCreator var1) {
      mc.interactionManager.sendSequencedPacket(mc.world, var1);
   }

   public void interactItem(Hand var1) {
      this.interactItem(var1, new Vec2f(mc.player.getYaw(), mc.player.getPitch()));
   }

   public void interactItem(Hand var1, Vec2f var2) {
      this.sendSequencedPacket(var2x -> new PlayerInteractItemC2SPacket(var1, var2x, var2.x, var2.y));
   }

   @PriorityAnnotation
   public void onUpdate(CooldownTickEvent var1) {
      if (!mc.player.isUsingRiptide()) {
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
