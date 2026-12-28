package ru.white.module.impl.utils;

import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;

@ModuleInfoAnnotation(
   name = "SP Joiner",
   desc = "Автоматические заходит на дуэли SpookyTime",
   category = ModuleCategory.OTHER
)
@Environment(EnvType.CLIENT)
public class AutoJoinerModule extends Module {
   @PriorityAnnotation
   public void onEvent(TickEvent var1) {
      MinecraftClient var2 = MinecraftClient.getInstance();
      if (var2.player != null) {
         Screen var3 = var2.currentScreen;
         if (var2.player.getInventory().getSelectedSlot() == 0 && var2.player.getMainHandStack().getItem() == Items.COMPASS) {
            this.toggle();
         } else {
            if (var3 instanceof HandledScreen var4) {
               ScreenHandler var5 = var4.getScreenHandler();

               for (int var6 = 0; var6 < var5.slots.size(); var6++) {
                  Slot var7 = (Slot)var5.slots.get(var6);
                  ItemStack var8 = var7.getStack();
                  if (var8.isOf(Items.NETHERITE_SWORD)) {
                     var2.interactionManager.clickSlot(var5.syncId, var6, 0, SlotActionType.PICKUP, var2.player);
                     return;
                  }
               }
            } else {
               selectCompass();
            }
         }
      }
   }

   public static void selectCompass() {
      MinecraftClient var0 = MinecraftClient.getInstance();
      if (var0.player != null) {
         PlayerInventory var1 = var0.player.getInventory();
         int var2 = -1;

         for (int var3 = 0; var3 < 9; var3++) {
            if (var1.getStack(var3).isOf(Items.COMPASS)) {
               var2 = var3;
               break;
            }
         }

         if (var2 != -1) {
            var1.setSelectedSlot(var2);
            var0.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(var2));
            var0.interactionManager.interactItem(var0.player, Hand.MAIN_HAND);
         }
      }
   }
}
