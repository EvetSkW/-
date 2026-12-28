package ru.white.module.impl.player;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.KeyPressEvent;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.KeybindSetting;
import ru.white.module.impl.render.SwingAnimationModule;
import ru.white.utils.InventoryUtils;
import ru.white.utils.math.StopwatchTimer;
import ru.white.utils.math.Timer;
import ru.white.utils.player.ServerInfoTracker;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;

@ModuleInfoAnnotation(
   name = "Elytra Helper",
   desc = "Помощник элитры: авто-свап и полёт",
   category = ModuleCategory.PLAYER
)
@Environment(EnvType.CLIENT)
public class ElytraHelper extends Module {
   public final KeybindSetting swapChestKey = new KeybindSetting(this, "Свап");
   public final KeybindSetting use = new KeybindSetting(this, "Исп. фейерверк");
   public final BoolSetting autoFly = new BoolSetting(this, "AutoFly", true);
   public final BoolSetting autoPvpSwap = new BoolSetting(this, "AutoPvpSwap", false);
   private ElytraHelper.MoluchClient chestSwapState = ElytraHelper.MoluchClient.IDLE;
   private final StopwatchTimer chestTimer = new StopwatchTimer();
   public static Timer stopWatch = new Timer();
   private ItemStack currentStack = ItemStack.EMPTY;
   private boolean pendingFly = false;
   private final StopwatchTimer flyTimer = new StopwatchTimer();
   private Item prevChestItem = Items.AIR;
   private boolean wasPvp = false;
   private boolean pvpJustEnded = false;
   private long pvpEndTime = 0L;
   private int pearlSlot = -1;
   private int oldSlot = -1;
   private ElytraHelper.iiliilliliilliliilliliillilliililliililiililli currentState = ElytraHelper.iiliilliliilliliilliliillilliililliililiililli.IDLE;
   private final StopwatchTimer timer = new StopwatchTimer();

   public boolean isPvpJustEnded() {
      if (this.pvpJustEnded && System.currentTimeMillis() - this.pvpEndTime < 3000L) {
         return true;
      } else {
         this.pvpJustEnded = false;
         return false;
      }
   }

   public void clearPvpEnded() {
      this.pvpJustEnded = false;
   }

   @PriorityAnnotation
   private void onEventKey(KeyPressEvent var1) {
      if (this.swapChestKey.get() != -1
         && var1.getKey() == this.swapChestKey.get()
         && (!mc.player.isUsingItem() || mc.player.getOffHandStack().getItem() == Items.SHIELD)) {
         ItemStack var2 = mc.player.getEquippedStack(EquipmentSlot.CHEST);
         int var3 = var2.getItem() == Items.ELYTRA ? this.getChestPlateSlot() : this.getItemSlot(Items.ELYTRA);
         if (var3 >= 0 && this.chestSwapState == ElytraHelper.MoluchClient.IDLE) {
            this.chestSwapState = ElytraHelper.MoluchClient.SWAPPING;
            this.currentStack = var2;
            this.chestTimer.reset();
            stopWatch.reset();
         }
      } else if (this.use.get() != -1
         && var1.getKey() == this.use.get()
         && !mc.player.isOnGround()
         && this.currentState == ElytraHelper.iiliilliliilliliilliliillilliililliililiililli.IDLE) {
         this.startPearlSwap();
      }
   }

   @PriorityAnnotation
   private void onUpdate(TickEvent var1) {
      ItemStack var2 = mc.player.getEquippedStack(EquipmentSlot.CHEST);
      Item var3 = var2.getItem();
      if (var3 == Items.ELYTRA && this.prevChestItem != Items.ELYTRA && this.autoFly.getValue()) {
         this.pendingFly = true;
         this.flyTimer.reset();
      }

      this.prevChestItem = var3;
      boolean var4 = ServerInfoTracker.isPvp();
      if (this.wasPvp && !var4) {
         this.pvpJustEnded = true;
         this.pvpEndTime = System.currentTimeMillis();
      }

      this.wasPvp = var4;
      if (this.autoPvpSwap.getValue()
         && this.chestSwapState == ElytraHelper.MoluchClient.IDLE
         && mc.player.getEquippedStack(EquipmentSlot.CHEST).getItem() == Items.ELYTRA) {
         boolean var5 = false;
         if (ServerInfoTracker.isPvp()) {
            var5 = true;
         }

         if (!var5) {
            for (PlayerEntity var7 : mc.world.getPlayers()) {
               if (var7 != mc.player
                  && var7.isAlive()
                  && !ru.white.MoluchClient.get().friendManager().isFriend(var7.getName().getString())) {
                  double var8 = (double)mc.player.distanceTo(var7);
                  if (var8 <= 5.0) {
                     var5 = true;
                     break;
                  }
               }
            }
         }

         if (var5) {
            int var10 = this.getChestPlateSlot();
            if (var10 >= 0 && (!mc.player.isUsingItem() || mc.player.getOffHandStack().getItem() == Items.SHIELD)) {
               this.chestSwapState = ElytraHelper.MoluchClient.SWAPPING;
               this.currentStack = mc.player.getEquippedStack(EquipmentSlot.CHEST);
               this.chestTimer.reset();
               stopWatch.reset();
            }
         }
      }

      this.handleChestSwap();
      if (this.pendingFly && this.flyTimer.hasTimePassed(400L)) {
         if (this.autoFly.getValue()) {
            mc.player.networkHandler.sendChatCommand("fly");
         }

         this.pendingFly = false;
      }

      if (mc.interactionManager != null && this.currentState != ElytraHelper.iiliilliliilliliilliliillilliililliililiililli.IDLE) {
         this.setKey(false);
         switch (this.currentState) {
            case PREPARE:
               if (this.timer.hasTimePassed(50L)) {
                  this.timer.reset();
                  this.currentState = ElytraHelper.iiliilliliilliliilliliillilliililliililiililli.SWAP;
               }
               break;
            case SWAP:
               if (this.pearlSlot < 9) {
                  mc.player.getInventory().setSelectedSlot(this.pearlSlot);
                  mc.interactionManager.syncSelectedSlot();
               } else if (!mc.player.isSprinting()) {
                  mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, this.pearlSlot, this.oldSlot, SlotActionType.SWAP, mc.player);
               }

               if (this.timer.hasTimePassed(30L)) {
                  this.timer.reset();
                  this.currentState = ElytraHelper.iiliilliliilliliilliliillilliililliililiililli.THROW;
               }
               break;
            case THROW:
               SwingAnimationModule.interactItem(Hand.MAIN_HAND);
               if (this.timer.hasTimePassed(30L)) {
                  this.timer.reset();
                  this.currentState = ElytraHelper.iiliilliliilliliilliliillilliililliililiililli.RESTORE;
               }
               break;
            case RESTORE:
               if (this.pearlSlot < 9) {
                  mc.player.getInventory().setSelectedSlot(this.oldSlot);
                  mc.interactionManager.syncSelectedSlot();
               } else {
                  if (!mc.player.isSprinting()) {
                     mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, this.pearlSlot, this.oldSlot, SlotActionType.SWAP, mc.player);
                  }

                  mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(mc.player.playerScreenHandler.syncId));
               }

               this.timer.reset();
               this.currentState = ElytraHelper.iiliilliliilliliilliliillilliililliililiililli.COOLDOWN;
               break;
            case COOLDOWN:
               if (this.timer.hasTimePassed(70L)) {
                  this.setKey(true);
                  this.currentState = ElytraHelper.iiliilliliilliliilliliillilliililliililiililli.IDLE;
               }
         }
      }
   }

   private void startPearlSwap() {
      if (mc.player != null) {
         this.pearlSlot = -1;

         for (int var1 = 0; var1 < 36; var1++) {
            ItemStack var2 = mc.player.getInventory().getStack(var1);
            if (var2.getItem() == Items.FIREWORK_ROCKET) {
               this.pearlSlot = var1;
               break;
            }
         }

         if (this.pearlSlot == -1) {
            mc.player.sendMessage(Text.literal("Фейерверк не найден!").formatted(Formatting.RED), true);
         } else {
            this.oldSlot = mc.player.getInventory().getSelectedSlot();
            this.timer.reset();
            this.currentState = ElytraHelper.iiliilliliilliliilliliillilliililliililiililli.PREPARE;
         }
      }
   }

   private void handleChestSwap() {
      if (this.chestSwapState != ElytraHelper.MoluchClient.IDLE) {
         if (mc.currentScreen != null) {
            this.chestSwapState = ElytraHelper.MoluchClient.IDLE;
            this.setKey(true);
         } else {
            this.setKey(false);
            switch (this.chestSwapState) {
               case SWAPPING:
                  if (!this.chestTimer.hasTimePassed(50L)) {
                     return;
                  }

                  ItemStack var1 = mc.player.getEquippedStack(EquipmentSlot.CHEST);
                  int var2 = this.getItemSlot(Items.ELYTRA);
                  int var3 = this.getChestPlateSlot();
                  if (var1.getItem() != Items.ELYTRA && var2 >= 0) {
                     this.swapToChestSlot(var2, 6);
                     this.chestTimer.reset();
                     this.chestSwapState = ElytraHelper.MoluchClient.CLOSING;
                  } else if (var1.getItem() == Items.ELYTRA && var3 >= 0) {
                     this.swapToChestSlot(var3, 6);
                     this.chestTimer.reset();
                     this.chestSwapState = ElytraHelper.MoluchClient.CLOSING;
                  } else {
                     this.chestSwapState = ElytraHelper.MoluchClient.IDLE;
                     this.setKey(true);
                  }
                  break;
               case CLOSING:
                  if (!this.chestTimer.hasTimePassed(70L)) {
                     return;
                  }

                  mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(mc.player.playerScreenHandler.syncId));
                  if (mc.player.getEquippedStack(EquipmentSlot.CHEST).getItem() == Items.ELYTRA) {
                     this.pendingFly = true;
                     this.flyTimer.reset();
                  }

                  this.chestSwapState = ElytraHelper.MoluchClient.IDLE;
                  this.setKey(true);
            }
         }
      }
   }

   private void swapToChestSlot(int var1, int var2) {
      if (mc.currentScreen == null) {
         int var3 = mc.player.getInventory().getSelectedSlot();
         if (var1 >= 36 && var1 <= 44) {
            mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, var2, var1 % 9, SlotActionType.SWAP, mc.player);
         } else {
            mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, var1, var3, SlotActionType.SWAP, mc.player);
            mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, var2, var3, SlotActionType.SWAP, mc.player);
            mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, var1, var3, SlotActionType.SWAP, mc.player);
         }
      }
   }

   private int getChestPlateSlot() {
      if (mc.player == null) {
         return -1;
      } else {
         Item[] var1 = new Item[]{Items.NETHERITE_CHESTPLATE, Items.DIAMOND_CHESTPLATE, Items.CHAINMAIL_CHESTPLATE, Items.GOLDEN_CHESTPLATE, Items.IRON_CHESTPLATE, Items.LEATHER_CHESTPLATE};

         for (Item var5 : var1) {
            for (int var6 = 0; var6 < 36; var6++) {
               Item var7 = mc.player.getInventory().getStack(var6).getItem();
               if (var7 == var5) {
                  return var6 < 9 ? var6 + 36 : var6;
               }
            }
         }

         return -1;
      }
   }

   private int getItemSlot(Item var1) {
      return InventoryUtils.find(var1);
   }

   private void setKey(boolean var1) {
      KeyBinding[] var2 = new KeyBinding[]{
         mc.options.forwardKey, mc.options.backKey, mc.options.leftKey, mc.options.rightKey, mc.options.jumpKey
      };
      long var3 = mc.getWindow().getHandle();

      for (KeyBinding var8 : var2) {
         boolean var9 = var1 && InputUtil.isKeyPressed(mc.getWindow(), var8.getDefaultKey().getCode());
         var8.setPressed(var9);
      }
   }

   @Override
   public void onDisable() {
      stopWatch.reset();
      if (this.currentState != ElytraHelper.iiliilliliilliliilliliillilliililliililiililli.IDLE
         || this.chestSwapState != ElytraHelper.MoluchClient.IDLE) {
         this.setKey(true);
      }

      this.currentState = ElytraHelper.iiliilliliilliliilliliillilliililliililiililli.IDLE;
      this.chestSwapState = ElytraHelper.MoluchClient.IDLE;
      super.onDisable();
   }

   @Environment(EnvType.CLIENT)
   static enum iiliilliliilliliilliliillilliililliililiililli {
      IDLE,
      PREPARE,
      SWAP,
      THROW,
      RESTORE,
      COOLDOWN;
   }

   @Environment(EnvType.CLIENT)
   public static enum MoluchClient {
      IDLE,
      SWAPPING,
      SWAPPED,
      USING,
      RETURNING,
      CLOSING;
   }
}

