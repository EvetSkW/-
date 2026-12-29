package ru.white.module.impl.combat;

import ru.white.manager.ToastManager;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.KeyPressEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.KeybindSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.screen.AutoSwapItemScreen;
import ru.white.screen.AutoSwapRadialMenu;
import ru.white.utils.InventoryUtils;
import ru.white.utils.KeyCodeConverter;
import ru.white.utils.MouseButtonConverter;
import ru.white.utils.math.SimpleTimer;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.sdl.SDLMouse;

@ModuleInfoAnnotation(
   name = "Auto Swap",
   category = ModuleCategory.COMBAT,
   desc = "Свап предметов по клавише."
)
@Environment(EnvType.CLIENT)
public class AutoSwapModule extends Module {
   private final ModeSetting mode = new ModeSetting(this, "Режим", "Двойной", "Тройной");
   private final ModeSetting firstItemSetting = new ModeSetting(this, "Первый предмет", "Шар", "Золотое яблоко", "Щит", "Тотем")
      .setVisible(() -> this.mode.is("Двойной"));
   private final ModeSetting secondItemSetting = new ModeSetting(
         this, "Второй предмет", "Шар 2", "Золотое яблоко 2", "Щит 2", "Тотем 2"
      )
      .setVisible(() -> this.mode.is("Двойной"));
   private final KeybindSetting bind = new KeybindSetting(this, "Клавиша свапа", -1);
   private final BoolSetting swaprender = new BoolSetting(this, "Уведомления о свапе", true);
   private final BoolSetting onlyEnchanted = new BoolSetting(this, "Только Зач. Тотем", false)
      .setVisible(() -> this.mode.is("Двойной"));
   private final BoolSetting tripleAnimations = new BoolSetting(this, "Анимации тройного", true)
      .setVisible(() -> this.mode.is("РўСЂРѕР№РЅРѕР№"));
   private boolean swap;
   private boolean hand;
   private final SimpleTimer swapWatch = new SimpleTimer();
   private boolean bypassActive;
   private boolean bypassSwapped;
   private int bypassSlot = -1;
   private String bypassItemName = "";
   public ItemStack[] tripleSlotItems = new ItemStack[]{null, null, null};

   private boolean isBindHeld() {
      int var1 = this.bind.get();
      if (var1 == -1) {
         return false;
      } else {
         if (var1 >= 0 && var1 <= 7) {
            return (SDLMouse.SDL_GetMouseState(null, null) & MouseButtonConverter.sdlMask(var1)) != 0;
         }

         int sdlKey = KeyCodeConverter.toSdl(var1);
         return sdlKey >= 0 && InputConstants.isKeyDown(sdlKey);
      }
   }

   @PriorityAnnotation
   public void update(CooldownTickEvent var1) {
      if (!mc.player.isAlive()) {
         this.setKey(true);
      }

      if (this.mode.getValue().equals("Тройной") && mc.gui.screen() instanceof AutoSwapRadialMenu var6) {
         if (!this.isBindHeld() && !var6.isSelectionAnimating()) {
            int var8 = var6.getHoveredSlot();
            if (this.tripleAnimations.getValue()) {
               if (var8 < 0) {
                  var6.startCloseAnimation(null);
                  return;
               }

               var6.startSelectionAnimation(var8, () -> this.executeTripleSwap(var8));
            } else {
               mc.gui.setScreen(null);
               if (var8 >= 0) {
                  this.executeTripleSwap(var8);
               }
            }
         }
      } else {
         AbstractContainerMenu var2 = mc.player.containerMenu;
         if (this.bypassActive) {
            if (!this.bypassSwapped && this.bypassSlot != -1 && !mc.player.isSprinting()) {
               int var7 = this.bypassSlot >= 36 ? this.bypassSlot - 36 : this.bypassSlot;
               ItemStack var4 = mc.player.getInventory().getItem(var7).copy();
               mc.gameMode
                  .handleContainerInput(var2.containerId, this.bypassSlot < 9 ? this.bypassSlot + 36 : this.bypassSlot, 40, ContainerInput.SWAP, mc.player);
               mc.player.connection.send(new ServerboundContainerClosePacket(var2.containerId));
               this.setKey(true);
               if (this.swaprender.getValue()) {
                  String var5 = !this.bypassItemName.isEmpty() ? this.bypassItemName : (var4.isEmpty() ? "предмет" : var4.getHoverName().getString());
                  if (!var4.isEmpty()) {
                     ToastManager.send(
                        "Свапнул на " + var5,
                        ToastManager.iiliilliliilliliilliliillilliililliililiililli.INFO,
                        var4.copy(),
                        2000L
                     );
                  } else {
                     ToastManager.send(
                        "Свапнул на " + var5, ToastManager.iiliilliliilliliilliliillilliililliililiililli.INFO, 2000L
                     );
                  }
               }

               this.bypassSwapped = true;
            }

            if (this.bypassSwapped || this.swapWatch.hasTimeElapsed(500L)) {
               this.bypassActive = false;
               this.bypassSwapped = false;
               this.bypassSlot = -1;
               this.bypassItemName = "";
            }
         } else {
            if (this.mode.getValue().equals("Двойной")) {
               if (this.swap && this.hand) {
                  if (this.firstItemSetting.getValue().equals("Шар")) {
                     this.swap(Items.PLAYER_HEAD, "Шар", false);
                  } else if (this.firstItemSetting.getValue().equals("Тотем")) {
                     this.swap(Items.TOTEM_OF_UNDYING, "Тотем", this.onlyEnchanted.getValue());
                  } else if (this.firstItemSetting.getValue().equals("Золотое яблоко")) {
                     this.swap(Items.GOLDEN_APPLE, "Золотое яблоко", false);
                  } else if (this.firstItemSetting.getValue().equals("Щит")) {
                     this.swap(Items.SHIELD, "Щит", false);
                  }

                  this.hand = false;
               }

               if (this.swap) {
                  if (this.secondItemSetting.getValue().equals("Шар 2")) {
                     this.swap(Items.PLAYER_HEAD, "Шар", false);
                  } else if (this.secondItemSetting.getValue().equals("Золотое яблоко 2")) {
                     this.swap(Items.GOLDEN_APPLE, "Золотое яблоко", false);
                  } else if (this.secondItemSetting.getValue().equals("Тотем 2")) {
                     this.swap(Items.TOTEM_OF_UNDYING, "Тотем", this.onlyEnchanted.getValue());
                  } else if (this.secondItemSetting.getValue().equals("Щит 2")) {
                     this.swap(Items.SHIELD, "Щит", false);
                  }

                  this.hand = true;
               }
            }
         }
      }
   }

   @PriorityAnnotation
   public void input(KeyPressEvent var1) {
      if (mc.gui.screen() == null && this.bind.get() != -1) {
         if (var1.getKey() == this.bind.get()) {
            if (this.mode.getValue().equals("Двойной")) {
               this.swap = true;
            } else if (this.mode.getValue().equals("Тройной")) {
               mc.execute(() -> mc.gui.setScreen(new AutoSwapRadialMenu(this)));
            }
         }
      }
   }

   void executeTripleSwap(int var1) {
      if (mc.player != null) {
         ItemStack var2 = this.tripleSlotItems[var1];
         if (var2 != null && !var2.isEmpty()) {
            int var3 = this.findSlotByStack(var2);
            if (var3 != -1) {
               this.setKey(false);
               AttackAura.stoptick = 3;
               this.bypassActive = true;
               this.bypassSwapped = false;
               this.bypassSlot = var3;
               this.bypassItemName = var2.getHoverName().getString();
               this.swapWatch.reset();
               this.swap = false;
            }
         }
      }
   }

   public boolean isTripleAnimationsEnabled() {
      return this.tripleAnimations.getValue();
   }

   private int findSlotByStack(ItemStack var1) {
      for (int var2 = 0; var2 < 36; var2++) {
         ItemStack var3 = mc.player.getInventory().getItem(var2);
         if (ItemStack.isSameItemSameComponents(var3, var1)) {
            return var2 < 9 ? var2 + 36 : var2;
         }
      }

      for (int var4 = 0; var4 < 36; var4++) {
         ItemStack var5 = mc.player.getInventory().getItem(var4);
         if (!var5.isEmpty() && var5.getItem() == var1.getItem()) {
            return var4 < 9 ? var4 + 36 : var4;
         }
      }

      return -1;
   }

   private void swap(Item var1, String var2, boolean var3) {
      int var4 = var1 == Items.TOTEM_OF_UNDYING ? this.findTotemSlot(var3) : InventoryUtils.find(var1);
      if (var4 != -1) {
         this.setKey(false);
         AttackAura.stoptick = 3;
         this.bypassActive = true;
         this.bypassSwapped = false;
         this.bypassSlot = var4;
         this.bypassItemName = var2;
         this.swapWatch.reset();
      }

      this.swap = false;
   }

   private int findTotemSlot(boolean var1) {
      if (mc.player == null) {
         return -1;
      } else {
         for (int var2 = 0; var2 < 36; var2++) {
            ItemStack var3 = mc.player.getInventory().getItem(var2);
            if (var3.getItem() == Items.TOTEM_OF_UNDYING && var3.hasFoil()) {
               return var2 < 9 ? var2 + 36 : var2;
            }
         }

         if (!var1) {
            for (int var4 = 0; var4 < 36; var4++) {
               ItemStack var5 = mc.player.getInventory().getItem(var4);
               if (var5.getItem() == Items.TOTEM_OF_UNDYING) {
                  return var4 < 9 ? var4 + 36 : var4;
               }
            }
         }

         return -1;
      }
   }

   @Override
   public void onDisable() {
      if (mc.gui.screen() instanceof AutoSwapRadialMenu || mc.gui.screen() instanceof AutoSwapItemScreen) {
         mc.execute(() -> mc.gui.setScreen(null));
      }

      super.onDisable();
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
}
