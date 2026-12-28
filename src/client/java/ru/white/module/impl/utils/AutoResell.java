package ru.white.module.impl.utils;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

@ModuleInfoAnnotation(
   name = "Auto Resell",
   desc = "модуль перевыставляет предметы на /ah",
   category = ModuleCategory.OTHER
)
@Environment(EnvType.CLIENT)
public class AutoResell extends Module {
   private static final int PERIOD_TICKS = 1200;
   private static final int OPEN_TIMEOUT_TICKS = 100;
   private static final int TICK_DELAY = 6;
   private AutoResell.MoluchClient state = AutoResell.MoluchClient.IDLE;
   private int cooldownTicks;
   private int waitTicks;
   private int noScreenTicks;

   @Override
   protected void onEnable() {
      this.resetCycle();
   }

   @Override
   protected void onDisable() {
      this.state = AutoResell.MoluchClient.IDLE;
      this.cooldownTicks = 0;
      this.waitTicks = 0;
      this.noScreenTicks = 0;
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (mc.player != null && mc.world != null && mc.interactionManager != null) {
         if (this.waitTicks > 0) {
            this.waitTicks--;
         } else {
            switch (this.state) {
               case IDLE:
                  this.tickIdle();
                  break;
               case OPEN_AH:
                  this.tickOpenAh();
                  break;
               case CLICK_STORAGE:
                  this.tickClickStorage();
                  break;
               case CLICK_RELIST:
                  this.tickClickRelist();
                  break;
               case CLOSE:
                  this.finishCycle();
            }
         }
      }
   }

   private void tickIdle() {
      if (this.cooldownTicks > 0) {
         this.cooldownTicks--;
      } else {
         this.resetCycle();
      }
   }

   private void resetCycle() {
      if (mc.player == null) {
         this.state = AutoResell.MoluchClient.IDLE;
      } else {
         if (mc.currentScreen != null) {
            mc.player.closeHandledScreen();
         }

         this.sendCommand("ah");
         this.state = AutoResell.MoluchClient.OPEN_AH;
         this.noScreenTicks = 0;
         this.waitTicks = 20;
      }
   }

   private void tickOpenAh() {
      if (mc.currentScreen instanceof GenericContainerScreen) {
         this.noScreenTicks = 0;
         this.state = AutoResell.MoluchClient.CLICK_STORAGE;
         this.waitTicks = 2;
      } else if (++this.noScreenTicks >= 100) {
         this.sendCommand("ah");
         this.noScreenTicks = 0;
         this.waitTicks = 20;
      } else {
         this.waitTicks = 6;
      }
   }

   private void tickClickStorage() {
      if (mc.currentScreen instanceof GenericContainerScreen var1) {
         GenericContainerScreenHandler var4 = (GenericContainerScreenHandler)var1.getScreenHandler();
         if (this.findRelistSlot(var4) >= 0) {
            this.state = AutoResell.MoluchClient.CLICK_RELIST;
            this.waitTicks = 2;
         } else {
            int var3 = this.findStorageSlot(var4);
            if (var3 < 0) {
               this.waitTicks = 6;
            } else {
               mc.interactionManager.clickSlot(var4.syncId, var3, 0, SlotActionType.PICKUP, mc.player);
               this.state = AutoResell.MoluchClient.CLICK_RELIST;
               this.waitTicks = 8;
            }
         }
      } else {
         this.state = AutoResell.MoluchClient.OPEN_AH;
         this.waitTicks = 6;
      }
   }

   private void tickClickRelist() {
      if (mc.currentScreen instanceof GenericContainerScreen var1) {
         GenericContainerScreenHandler var4 = (GenericContainerScreenHandler)var1.getScreenHandler();
         int var3 = this.findRelistSlot(var4);
         if (var3 < 0) {
            this.waitTicks = 6;
         } else {
            mc.interactionManager.clickSlot(var4.syncId, var3, 0, SlotActionType.PICKUP, mc.player);
            this.state = AutoResell.MoluchClient.CLOSE;
            this.waitTicks = 6;
         }
      } else {
         this.state = AutoResell.MoluchClient.OPEN_AH;
         this.waitTicks = 6;
      }
   }

   private void finishCycle() {
      if (mc.currentScreen != null) {
         mc.player.closeHandledScreen();
      }

      this.state = AutoResell.MoluchClient.IDLE;
      this.cooldownTicks = 1200;
      this.waitTicks = 0;
      this.noScreenTicks = 0;
   }

   private int findStorageSlot(GenericContainerScreenHandler var1) {
      int var2 = var1.getRows() * 9;

      for (int var3 = 0; var3 < var2; var3++) {
         Slot var4 = var1.getSlot(var3);
         if (var4.hasStack() && var4.getStack().getItem() == Items.ENDER_CHEST) {
            return var3;
         }
      }

      return this.findTextSlot(var1, "хранилище");
   }

   private int findRelistSlot(GenericContainerScreenHandler var1) {
      int var2 = var1.getRows() * 9;

      for (int var3 = 0; var3 < var2; var3++) {
         Slot var4 = var1.getSlot(var3);
         if (var4.hasStack()) {
            ItemStack var5 = var4.getStack();
            String var6 = this.stackText(var5);
            if (var5.getItem() == Items.CLOCK && var6.contains("перевыстав")) {
               return var3;
            }
         }
      }

      return this.findTextSlot(var1, "перевыставить предметы");
   }

   private int findTextSlot(GenericContainerScreenHandler var1, String var2) {
      int var3 = var1.getRows() * 9;

      for (int var4 = 0; var4 < var3; var4++) {
         Slot var5 = var1.getSlot(var4);
         if (var5.hasStack() && this.stackText(var5.getStack()).contains(var2)) {
            return var4;
         }
      }

      return -1;
   }

   private String stackText(ItemStack var1) {
      StringBuilder var2 = new StringBuilder(this.clean(var1.getName().getString()));
      LoreComponent var3 = (LoreComponent)var1.getComponents().get(DataComponentTypes.LORE);
      if (var3 != null) {
         for (Text var5 : var3.lines()) {
            var2.append(' ').append(this.clean(var5.getString()));
         }
      }

      return var2.toString();
   }

   private String clean(String var1) {
      return var1 == null ? "" : var1.replaceAll("§.", "").trim().toLowerCase();
   }

   private void sendCommand(String var1) {
      mc.player.networkHandler.sendChatCommand(var1.startsWith("/") ? var1.substring(1) : var1);
   }

   @Environment(EnvType.CLIENT)
   static enum MoluchClient {
      IDLE,
      OPEN_AH,
      CLICK_STORAGE,
      CLICK_RELIST,
      CLOSE;
   }
}

