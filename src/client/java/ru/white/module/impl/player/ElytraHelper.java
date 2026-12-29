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
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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
         && (!mc.player.isUsingItem() || mc.player.getOffhandItem().getItem() == Items.SHIELD)) {
         ItemStack var2 = mc.player.getItemBySlot(EquipmentSlot.CHEST);
         int var3 = var2.getItem() == Items.ELYTRA ? this.getChestPlateSlot() : this.getItemSlot(Items.ELYTRA);
         if (var3 >= 0 && this.chestSwapState == ElytraHelper.MoluchClient.IDLE) {
            this.chestSwapState = ElytraHelper.MoluchClient.SWAPPING;
            this.currentStack = var2;
            this.chestTimer.reset();
            stopWatch.reset();
         }
      } else if (this.use.get() != -1
         && var1.getKey() == this.use.get()
         && !mc.player.onGround()
         && this.currentState == ElytraHelper.iiliilliliilliliilliliillilliililliililiililli.IDLE) {
         this.startPearlSwap();
      }
   }

   @PriorityAnnotation
   private void onUpdate(TickEvent var1) {
      ItemStack var2 = mc.player.getItemBySlot(EquipmentSlot.CHEST);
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
         && mc.player.getItemBySlot(EquipmentSlot.CHEST).getItem() == Items.ELYTRA) {
         boolean var5 = false;
         if (ServerInfoTracker.isPvp()) {
            var5 = true;
         }

         if (!var5) {
            for (Player var7 : mc.level.players()) {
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
            if (var10 >= 0 && (!mc.player.isUsingItem() || mc.player.getOffhandItem().getItem() == Items.SHIELD)) {
               this.chestSwapState = ElytraHelper.MoluchClient.SWAPPING;
               this.currentStack = mc.player.getItemBySlot(EquipmentSlot.CHEST);
               this.chestTimer.reset();
               stopWatch.reset();
            }
         }
      }

      this.handleChestSwap();
      if (this.pendingFly && this.flyTimer.hasTimePassed(400L)) {
         if (this.autoFly.getValue()) {
            mc.player.connection.sendCommand("fly");
         }

         this.pendingFly = false;
      }

      if (mc.gameMode != null && this.currentState != ElytraHelper.iiliilliliilliliilliliillilliililliililiililli.IDLE) {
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
                  mc.gameMode.ensureHasSentCarriedItem();
               } else if (!mc.player.isSprinting()) {
                  mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, this.pearlSlot, this.oldSlot, ContainerInput.SWAP, mc.player);
               }

               if (this.timer.hasTimePassed(30L)) {
                  this.timer.reset();
                  this.currentState = ElytraHelper.iiliilliliilliliilliliillilliililliililiililli.THROW;
               }
               break;
            case THROW:
               SwingAnimationModule.interactItem(InteractionHand.MAIN_HAND);
               if (this.timer.hasTimePassed(30L)) {
                  this.timer.reset();
                  this.currentState = ElytraHelper.iiliilliliilliliilliliillilliililliililiililli.RESTORE;
               }
               break;
            case RESTORE:
               if (this.pearlSlot < 9) {
                  mc.player.getInventory().setSelectedSlot(this.oldSlot);
                  mc.gameMode.ensureHasSentCarriedItem();
               } else {
                  if (!mc.player.isSprinting()) {
                     mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, this.pearlSlot, this.oldSlot, ContainerInput.SWAP, mc.player);
                  }

                  mc.player.connection.send(new ServerboundContainerClosePacket(mc.player.inventoryMenu.containerId));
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
            ItemStack var2 = mc.player.getInventory().getItem(var1);
            if (var2.getItem() == Items.FIREWORK_ROCKET) {
               this.pearlSlot = var1;
               break;
            }
         }

         if (this.pearlSlot == -1) {
            mc.player.sendOverlayMessage(Component.literal("Фейерверк не найден!").withStyle(ChatFormatting.RED));
         } else {
            this.oldSlot = mc.player.getInventory().getSelectedSlot();
            this.timer.reset();
            this.currentState = ElytraHelper.iiliilliliilliliilliliillilliililliililiililli.PREPARE;
         }
      }
   }

   private void handleChestSwap() {
      if (this.chestSwapState != ElytraHelper.MoluchClient.IDLE) {
         if (mc.gui.screen() != null) {
            this.chestSwapState = ElytraHelper.MoluchClient.IDLE;
            this.setKey(true);
         } else {
            this.setKey(false);
            switch (this.chestSwapState) {
               case SWAPPING:
                  if (!this.chestTimer.hasTimePassed(50L)) {
                     return;
                  }

                  ItemStack var1 = mc.player.getItemBySlot(EquipmentSlot.CHEST);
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

                  mc.player.connection.send(new ServerboundContainerClosePacket(mc.player.inventoryMenu.containerId));
                  if (mc.player.getItemBySlot(EquipmentSlot.CHEST).getItem() == Items.ELYTRA) {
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
      if (mc.gui.screen() == null) {
         int var3 = mc.player.getInventory().getSelectedSlot();
         if (var1 >= 36 && var1 <= 44) {
            mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, var2, var1 % 9, ContainerInput.SWAP, mc.player);
         } else {
            mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, var1, var3, ContainerInput.SWAP, mc.player);
            mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, var2, var3, ContainerInput.SWAP, mc.player);
            mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, var1, var3, ContainerInput.SWAP, mc.player);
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
               Item var7 = mc.player.getInventory().getItem(var6).getItem();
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
      KeyMapping[] var2 = new KeyMapping[]{
         mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keyJump
      };
      long var3 = mc.getWindow().handle();

      for (KeyMapping var8 : var2) {
         boolean var9 = var1 && InputConstants.isKeyDown(var8.getDefaultKey().getValue());
         var8.setDown(var9);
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

