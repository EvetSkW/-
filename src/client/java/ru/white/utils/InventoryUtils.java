package ru.white.utils;

import java.util.stream.IntStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;

@Environment(EnvType.CLIENT)
public final class InventoryUtils implements MinecraftAccessor {
   public static int getItemInHotBar(Item var0) {
      return IntStream.range(0, 9).filter(var1 -> mc.player.getInventory().getStack(var1).getItem().equals(var0)).findFirst().orElse(-1);
   }

   public static int getItemIndex(Item var0) {
      if (mc.player == null) {
         return -1;
      } else {
         for (int var1 = 0; var1 < mc.player.getInventory().size(); var1++) {
            if (mc.player.getInventory().getStack(var1).getItem() == var0) {
               return var1;
            }
         }

         return -1;
      }
   }

   public static void addTaskWithLock(Runnable var0, long var1) {
      if (mc.player != null) {
         setMovementKeys(false);
         new Thread(() -> {
            try {
               Thread.sleep(30L);
               mc.execute(() -> {
                  if (var0 != null) {
                     var0.run();
                  }
               });
               Thread.sleep(var1);
               mc.execute(() -> setMovementKeys(true));
            } catch (InterruptedException var4) {
               var4.printStackTrace();
               mc.execute(() -> setMovementKeys(true));
            }
         }).start();
      }
   }

   private static void setMovementKeys(boolean var0) {
      KeyBinding[] var1 = new KeyBinding[]{
         mc.options.forwardKey,
         mc.options.backKey,
         mc.options.leftKey,
         mc.options.rightKey,
         mc.options.jumpKey,
         mc.options.sprintKey
      };
      long var2 = mc.getWindow().getHandle();

      for (KeyBinding var7 : var1) {
         boolean var8 = var0 && InputUtil.isKeyPressed(mc.getWindow(), var7.getDefaultKey().getCode());
         var7.setPressed(var8);
      }
   }

   public static boolean doesHotbarHaveItem(Item var0) {
      if (mc.player == null) {
         return false;
      } else {
         for (int var1 = 0; var1 < 9; var1++) {
            if (mc.player.getInventory().getStack(var1).getItem() == var0) {
               return true;
            }
         }

         return false;
      }
   }

   public static void inventorySwapClick(Item var0, boolean var1) {
      if (mc.player != null && mc.interactionManager != null) {
         int var2 = getItemIndex(var0);
         if (var2 != -1) {
            int var3 = mc.player.getInventory().getSelectedSlot();
            if (var2 < 9) {
               if (var2 != var3) {
                  mc.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(var2));
               }

               mc.player
                  .networkHandler
                  .sendPacket(new PlayerInteractItemC2SPacket(Hand.MAIN_HAND, 0, mc.player.getYaw(), mc.player.getPitch()));
               if (var2 != var3) {
                  mc.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(var3));
               }
            } else {
               mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, var2, var3, SlotActionType.SWAP, mc.player);
               mc.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(var3));
               mc.player
                  .networkHandler
                  .sendPacket(new PlayerInteractItemC2SPacket(Hand.MAIN_HAND, 0, mc.player.getYaw(), mc.player.getPitch()));
               mc.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(var3));
               mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, var2, var3, SlotActionType.SWAP, mc.player);
            }
         }
      }
   }

   public static int find(Item var0) {
      int var1 = -1;

      for (int var2 = 0; var2 < 36; var2++) {
         ItemStack var3 = mc.player.getInventory().getStack(var2);
         if (!var3.isEmpty() && var3.getItem() == var0) {
            var1 = var2;
            break;
         }
      }

      if (var1 < 9 && var1 != -1) {
         var1 += 36;
      }

      return var1;
   }

   public static int find(Item var0, boolean var1) {
      return find(var0, var1, false);
   }

   public static int find(Item var0, boolean var1, boolean var2) {
      int var3 = -1;
      if (var2) {
         for (int var4 = 0; var4 < 36; var4++) {
            ItemStack var5 = mc.player.getInventory().getStack(var4);
            if (!var5.isEmpty() && var5.getItem() == var0 && var5.hasEnchantments()) {
               var3 = var4;
               break;
            }
         }
      } else {
         for (int var6 = 0; var6 < 36; var6++) {
            ItemStack var8 = mc.player.getInventory().getStack(var6);
            if (!var8.isEmpty() && var8.getItem() == var0 && !var8.hasEnchantments()) {
               var3 = var6;
               break;
            }
         }

         if (var3 == -1 && !var1) {
            for (int var7 = 0; var7 < 36; var7++) {
               ItemStack var9 = mc.player.getInventory().getStack(var7);
               if (!var9.isEmpty() && var9.getItem() == var0) {
                  var3 = var7;
                  break;
               }
            }
         }
      }

      if (var3 < 9 && var3 != -1) {
         var3 += 36;
      }

      return var3;
   }

      private InventoryUtils() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
