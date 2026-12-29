package ru.white.mixin;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.module.impl.utils.UnHookModule;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.inventorypreset.InventoryPreset;
import ru.white.inventorypreset.InventoryPresetManager;
import ru.white.module.impl.player.AuctionHelper;

@Environment(EnvType.CLIENT)
@Mixin({AbstractContainerScreen.class})
public abstract class HandledScreenMixin {
   @Shadow
   @Final
   protected AbstractContainerMenu menu;
   @Unique
   @Mutable
   private Slot ahSlot1 = null;
   @Unique
   @Mutable
   private Slot ahSlot2 = null;
   @Unique
   @Mutable
   private Slot ahSlot3 = null;

   @Shadow
   public abstract AbstractContainerMenu getMenu();

   @Inject(
           method = {"tick"},
           at = {@At("HEAD")}
   )
   private void onTick(CallbackInfo var1) {
      AuctionHelper var2 = AuctionHelper.get();
      if (var2 != null && var2.isEnabled()) {
         Minecraft var3 = Minecraft.getInstance();
         if (var3.gui.screen() != null) {
            String var4 = var3.gui.screen().getTitle().getString();
            if (!AuctionHelper.isAuctionScreen(var4)) {
               this.ahSlot1 = this.ahSlot2 = this.ahSlot3 = null;
            } else {
               this.ahSlot1 = this.ahSlot2 = this.ahSlot3 = null;
               long var5 = Long.MAX_VALUE;
               long var7 = Long.MAX_VALUE;
               long var9 = Long.MAX_VALUE;

               for (Slot var12 : this.getMenu().slots) {
                  if (var12.hasItem()) {
                     int var13 = AuctionHelper.getPrice(var12);
                     if (var13 > 0) {
                        long var14 = (long)var13 / (long)Math.max(var12.getItem().getCount(), 1);
                        if (var14 < var5) {
                           var9 = var7;
                           this.ahSlot3 = this.ahSlot2;
                           var7 = var5;
                           this.ahSlot2 = this.ahSlot1;
                           var5 = var14;
                           this.ahSlot1 = var12;
                        } else if (var14 < var7) {
                           var9 = var7;
                           this.ahSlot3 = this.ahSlot2;
                           var7 = var14;
                           this.ahSlot2 = var12;
                        } else if (var14 < var9) {
                           var9 = var14;
                           this.ahSlot3 = var12;
                        }
                     }
                  }
               }
            }
         }
      } else {
         this.ahSlot1 = this.ahSlot2 = this.ahSlot3 = null;
      }
   }

   @Inject(
           method = {"extractSlot"},
           at = {@At("HEAD")},
           cancellable = true
   )
   private void onDrawSlot(GuiGraphicsExtractor var1, Slot var2, int var3, int var4, CallbackInfo var5) {
      AuctionHelper var6 = AuctionHelper.get();
      if (var6 != null && var6.isEnabled()) {
         byte var7;
         if (var2 == this.ahSlot1) {
            var7 = 1;
         } else if (var2 == this.ahSlot2) {
            var7 = 2;
         } else if (var2 == this.ahSlot3) {
            var7 = 3;
         } else {
            var7 = 0;
         }

         Minecraft var8 = Minecraft.getInstance();
         if (var8.gui.screen() != null && AuctionHelper.isAuctionScreen(var8.gui.screen().getTitle().getString())) {
            var6.prepareLotAnimation(var8.gui.screen(), this.getMenu());
            Float var9 = var6.lotProgress(var2);
            if (var9 != null && var9 < 1.0F) {
               var6.drawAnimatedLot(var1, var2, var7, var9);
               var5.cancel();
               return;
            }
         }

         if (var7 == 1) {
            var6.renderSlot(var1, var2, 1);
         } else if (var7 == 2) {
            var6.renderSlot(var1, var2, 2);
         } else if (var7 == 3) {
            var6.renderSlot(var1, var2, 3);
         }
      }
   }

   @Inject(
           method = {"extractSlot"},
           at = {@At("TAIL")}
   )
   private void onDrawPresetSlot(GuiGraphicsExtractor var1, Slot var2, int var3, int var4, CallbackInfo var5) {
      if (UnHookModule.unhooked) return;

      if (((Object)this) instanceof InventoryScreen
              && MoluchClient.get() != null
              && MoluchClient.get().inventoryPresetManager() != null) {
         InventoryPresetManager var6 = MoluchClient.get().inventoryPresetManager();
         InventoryPreset var7 = var6.activePreset().orElse(null);
         if (var7 != null) {
            int var8 = InventoryPresetManager.screenToLogicalSlot(var2.index);
            if (var8 >= 0) {
               InventoryPreset.MoluchClient var9 = var7.slot(var8);
               if (!var9.isEmpty()) {
                  InventoryPresetManager.AccountData var10 = var6.stateFor(var8);

                  int var11 = switch (var10) {
                     case CORRECT -> -12400277;
                     case WRONG_SLOT -> -1787569;
                     case MISSING -> -2073503;
                     default -> 0;
                  };
                  if (var10 != InventoryPresetManager.AccountData.CORRECT) {
                     ItemStack var12 = var9.toStack();
                     if (!var12.isEmpty()) {
                        var1.item(var12, var2.x, var2.y);
                        var1.fill(var2.x, var2.y, var2.x + 16, var2.y + 16, 1695156746);
                        var1.itemDecorations(Minecraft.getInstance().font, var12, var2.x, var2.y);
                     }
                  }

                  if (var11 != 0) {
                     var1.fill(var2.x, var2.y, var2.x + 16, var2.y + 1, var11);
                     var1.fill(var2.x, var2.y + 15, var2.x + 16, var2.y + 16, var11);
                     var1.fill(var2.x, var2.y, var2.x + 1, var2.y + 16, var11);
                     var1.fill(var2.x + 15, var2.y, var2.x + 16, var2.y + 16, var11);
                  }
               }
            }
         }
      }
   }
}