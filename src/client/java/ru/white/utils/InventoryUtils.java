package ru.white.utils;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.stream.IntStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

@Environment(EnvType.CLIENT)
public final class InventoryUtils implements MinecraftAccessor {
   public static int getItemInHotBar(Item var0) {
      return IntStream.range(0, 9).filter(var1 -> mc.player.getInventory().getItem(var1).getItem().equals(var0)).findFirst().orElse(-1);
   }

   public static int getItemIndex(Item var0) {
      if (mc.player == null) {
         return -1;
      } else {
         for (int var1 = 0; var1 < mc.player.getInventory().getContainerSize(); var1++) {
            if (mc.player.getInventory().getItem(var1).getItem() == var0) {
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
      KeyMapping[] var1 = new KeyMapping[]{
         mc.options.keyUp,
         mc.options.keyDown,
         mc.options.keyLeft,
         mc.options.keyRight,
         mc.options.keyJump,
         mc.options.keySprint
      };
      long var2 = mc.getWindow().handle();

      for (KeyMapping var7 : var1) {
         boolean var8 = var0 && InputConstants.isKeyDown(var7.getDefaultKey().getValue());
         var7.setDown(var8);
      }
   }

   public static boolean doesHotbarHaveItem(Item var0) {
      if (mc.player == null) {
         return false;
      } else {
         for (int var1 = 0; var1 < 9; var1++) {
            if (mc.player.getInventory().getItem(var1).getItem() == var0) {
               return true;
            }
         }

         return false;
      }
   }

   public static void inventorySwapClick(Item var0, boolean var1) {
      if (mc.player != null && mc.gameMode != null) {
         int var2 = getItemIndex(var0);
         if (var2 != -1) {
            int var3 = mc.player.getInventory().getSelectedSlot();
            if (var2 < 9) {
               if (var2 != var3) {
                  mc.player.connection.send(new ServerboundSetCarriedItemPacket(var2));
               }

               mc.player
                  .connection
                  .send(new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, 0, mc.player.getYRot(), mc.player.getXRot()));
               if (var2 != var3) {
                  mc.player.connection.send(new ServerboundSetCarriedItemPacket(var3));
               }
            } else {
               mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, var2, var3, ContainerInput.SWAP, mc.player);
               mc.player.connection.send(new ServerboundSetCarriedItemPacket(var3));
               mc.player
                  .connection
                  .send(new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, 0, mc.player.getYRot(), mc.player.getXRot()));
               mc.player.connection.send(new ServerboundSetCarriedItemPacket(var3));
               mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, var2, var3, ContainerInput.SWAP, mc.player);
            }
         }
      }
   }

   public static int find(Item var0) {
      int var1 = -1;

      for (int var2 = 0; var2 < 36; var2++) {
         ItemStack var3 = mc.player.getInventory().getItem(var2);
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
            ItemStack var5 = mc.player.getInventory().getItem(var4);
            if (!var5.isEmpty() && var5.getItem() == var0 && var5.isEnchanted()) {
               var3 = var4;
               break;
            }
         }
      } else {
         for (int var6 = 0; var6 < 36; var6++) {
            ItemStack var8 = mc.player.getInventory().getItem(var6);
            if (!var8.isEmpty() && var8.getItem() == var0 && !var8.isEnchanted()) {
               var3 = var6;
               break;
            }
         }

         if (var3 == -1 && !var1) {
            for (int var7 = 0; var7 < 36; var7++) {
               ItemStack var9 = mc.player.getInventory().getItem(var7);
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
