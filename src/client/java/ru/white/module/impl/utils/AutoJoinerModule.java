package ru.white.module.impl.utils;

import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@ModuleInfoAnnotation(
   name = "SP Joiner",
   desc = "Автоматические заходит на дуэли SpookyTime",
   category = ModuleCategory.OTHER
)
@Environment(EnvType.CLIENT)
public class AutoJoinerModule extends Module {
   @PriorityAnnotation
   public void onEvent(TickEvent var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var2.player != null) {
         Screen var3 = var2.gui.screen();
         if (var2.player.getInventory().getSelectedSlot() == 0 && var2.player.getMainHandItem().getItem() == Items.COMPASS) {
            this.toggle();
         } else {
            if (var3 instanceof AbstractContainerScreen var4) {
               AbstractContainerMenu var5 = var4.getMenu();

               for (int var6 = 0; var6 < var5.slots.size(); var6++) {
                  Slot var7 = (Slot)var5.slots.get(var6);
                  ItemStack var8 = var7.getItem();
                  if (var8.is(Items.NETHERITE_SWORD)) {
                     var2.gameMode.handleContainerInput(var5.containerId, var6, 0, ContainerInput.PICKUP, var2.player);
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
      Minecraft var0 = Minecraft.getInstance();
      if (var0.player != null) {
         Inventory var1 = var0.player.getInventory();
         int var2 = -1;

         for (int var3 = 0; var3 < 9; var3++) {
            if (var1.getItem(var3).is(Items.COMPASS)) {
               var2 = var3;
               break;
            }
         }

         if (var2 != -1) {
            var1.setSelectedSlot(var2);
            var0.getConnection().send(new ServerboundSetCarriedItemPacket(var2));
            var0.gameMode.useItem(var0.player, InteractionHand.MAIN_HAND);
         }
      }
   }
}
