package ru.white.module.impl.combat;

import ru.white.manager.ToastManager;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.impl.movement.SprintModule;
import ru.white.utils.math.Timer;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.stream.IntStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PlayerHeadItem;
import net.minecraft.world.item.ShieldItem;

@ModuleInfoAnnotation(
   name = "Auto Totem",
   desc = "Автоматически держит тотем в руке",
   category = ModuleCategory.COMBAT
)
@Environment(EnvType.CLIENT)
public class AutoTotemModule extends Module {
   private final BoolSetting elytraHealthCheck = new BoolSetting(this, "Здоровье с элитрами", true);
   private final BoolSetting tntCheck = new BoolSetting(this, "Динамит", true);
   private final BoolSetting fallCheck = new BoolSetting(this, "Падение", false);
   private final BoolSetting crystalCheck = new BoolSetting(this, "Эндер-кристалл", false);
   private final BoolSetting notSwapifEat = new BoolSetting("Не свап при еде", true);
   private final FloatSetting health = new FloatSetting(this, "Здоровье", 4.0F, 1.0F, 20.0F, 0.5F);
   private final FloatSetting elytraHealth = new FloatSetting(
         this, "Здоровье на элитре", 9.0F, 0.0F, 20.0F, 0.5F
      )
      .setVisible(() -> this.elytraHealthCheck.getValue());
   private final FloatSetting crystalDistance = new FloatSetting(
         this, "Дистанция до крист", 4.0F, 1.0F, 10.0F, 1.0F
      )
      .setVisible(() -> this.crystalCheck.getValue());
   private final FloatSetting tntDistance = new FloatSetting(
         this, "Дистанция до тнт", 30.0F, 3.0F, 50.0F, 1.0F
      )
      .setVisible(() -> this.tntCheck.getValue());
   private final BoolSetting noBall = new BoolSetting(this, "Не свапать если шар", false);
   private final BoolSetting preferNonEnchanted = new BoolSetting(this, "Сначала обычные", true);
   private int oldSlot = -1;
   private ItemStack oldOffhandItem = ItemStack.EMPTY;
   int nonEnchantedTotems;
   private final Timer lockWatch = new Timer();
   private boolean lockHeld;
   private int lastNotifiedTotemSlot = -1;

   @PriorityAnnotation
   public void update(TickEvent var1) {
      if (mc.player != null && mc.player.isAlive() && mc.level != null) {
         this.nonEnchantedTotems = (int)IntStream.range(0, 36)
            .mapToObj(var0 -> mc.player.getInventory().getItem(var0))
            .filter(var0 -> var0.getItem() == Items.TOTEM_OF_UNDYING && !var0.hasFoil())
            .count();
         if (!this.checkToAttack()) {
            this.swap();
         }
      } else {
         if (this.lockHeld) {
            this.lockHeld = false;
            this.resetSwapBack();
         }
      }
   }

   private boolean checkToAttack() {
      return mc.player.isUsingItem() && this.notSwapifEat.getValue() && !(mc.player.getUseItem().getItem() instanceof ShieldItem);
   }

   private void swap() {
      int var1 = this.findNonEnchantedTotemSlot();
      boolean var2 = this.isTotemInHands();
      if (this.canSwap()) {
         if (var1 >= 0 && !var2) {
            if (!this.lockHeld) {
               this.setKey(false);
               mc.options.keySprint.setDown(false);
               mc.player.setSprinting(false);
               AttackAura.stoptick = 3;
               SprintModule var6 = SprintModule.get();
               if (var6 != null && var6.isEnabled()) {
                  var6.tick = Math.min(var6.tick + 1, 2);
               }

               this.lockHeld = true;
               this.lockWatch.reset();
               return;
            }

            if (mc.gui.screen() == null || mc.gui.screen() instanceof InventoryScreen) {
               if (this.oldOffhandItem.isEmpty() && !mc.player.getOffhandItem().isEmpty()) {
                  this.oldOffhandItem = mc.player.getOffhandItem().copy();
                  this.oldSlot = var1;
               }

               if (var1 != this.lastNotifiedTotemSlot) {
                  this.lastNotifiedTotemSlot = var1;
                  int var5 = var1 >= 36 ? var1 - 36 : var1;
                  ItemStack var4 = mc.player.getInventory().getItem(var5).copy();
                  if (!var4.isEmpty()) {
                     ToastManager.send(
                        "Тотем подложен", ToastManager.iiliilliliilliliilliliillilliililliililiililli.MODULE, var4, 2000L
                     );
                  }
               }

               this.swapHand(var1, 40);
               this.lockHeld = false;
               this.setKey(true);
               return;
            }

            if (this.lockWatch.isReached(250L)) {
               this.lockHeld = false;
               this.setKey(true);
            }
         }
      } else if (this.oldSlot != -1 && !this.oldOffhandItem.isEmpty()) {
         if (mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING) && !this.canSwap()) {
            if (!this.lockHeld) {
               this.setKey(false);
               mc.options.keySprint.setDown(false);
               mc.player.setSprinting(false);
               AttackAura.stoptick = 3;
               SprintModule var3 = SprintModule.get();
               if (var3 != null && var3.isEnabled()) {
                  var3.tick = Math.min(var3.tick + 1, 2);
               }

               this.lockHeld = true;
               this.lockWatch.reset();
               return;
            }

            if (mc.gui.screen() == null || mc.gui.screen() instanceof InventoryScreen) {
               this.swapHand(this.oldSlot, 40);
               this.lockHeld = false;
               this.resetSwapBack();
               this.setKey(true);
               return;
            }

            if (this.lockWatch.isReached(250L)) {
               this.lockHeld = false;
               this.setKey(true);
            }
         } else {
            this.swapHand(this.oldSlot, 40);
            this.resetSwapBack();
         }
      } else {
         this.resetSwapBack();
      }
   }

   private void swapHand(int var1, int var2) {
      mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, var1, var2, ContainerInput.SWAP, mc.player);
      mc.player.connection.send(new ServerboundContainerClosePacket(mc.player.inventoryMenu.containerId));
   }

   private void resetSwapBack() {
      this.oldOffhandItem = ItemStack.EMPTY;
      this.oldSlot = -1;
      this.lastNotifiedTotemSlot = -1;
   }

   private int findNonEnchantedTotemSlot() {
      if (this.preferNonEnchanted.getValue()) {
         for (int var1 = 0; var1 < 36; var1++) {
            ItemStack var2 = mc.player.getInventory().getItem(var1);
            if (var2.getItem() == Items.TOTEM_OF_UNDYING && !var2.hasFoil()) {
               return var1 < 9 ? var1 + 36 : var1;
            }
         }
      }

      for (int var3 = 0; var3 < 36; var3++) {
         ItemStack var4 = mc.player.getInventory().getItem(var3);
         if (var4.getItem() == Items.TOTEM_OF_UNDYING) {
            return var3 < 9 ? var3 + 36 : var3;
         }
      }

      return -1;
   }

   public boolean isTotemInHands() {
      ItemStack var1 = mc.player.getMainHandItem();
      ItemStack var2 = mc.player.getOffhandItem();
      if (var1.getItem() == Items.TOTEM_OF_UNDYING) {
         return !var1.hasFoil() || !this.preferNonEnchanted.getValue() || this.nonEnchantedTotems <= 0;
      } else {
         return var2.getItem() != Items.TOTEM_OF_UNDYING ? false : !var2.hasFoil() || !this.preferNonEnchanted.getValue() || this.nonEnchantedTotems <= 0;
      }
   }

   private boolean canSwap() {
      boolean var1 = this.elytraCheck();
      boolean var2 = this.checkCrystal();
      boolean var3 = this.checkTnt();
      boolean var4 = this.checkFall();
      boolean var5 = mc.player.getHealth() + this.getAbsorption() <= this.health.getValue();
      return var1 || var2 || var3 || var4 || var5;
   }

   private boolean elytraCheck() {
      ItemStack var1 = mc.player.getItemBySlot(EquipmentSlot.CHEST);
      boolean var2 = var1.getItem() == Items.ELYTRA && this.elytraHealthCheck.getValue();
      return var2 && this.checkHealth();
   }

   private boolean checkFall() {
      return !this.fallCheck.getValue() ? false : !mc.player.onGround() && mc.player.getDeltaMovement().y < -0.8F;
   }

   private boolean checkHealth() {
      return mc.player.getHealth() + this.getAbsorption() <= this.elytraHealth.getValue();
   }

   private boolean checkCrystal() {
      if (!this.crystalCheck.getValue()) {
         return false;
      } else {
         for (Entity var2 : mc.level.entitiesForRendering()) {
            if (var2 instanceof EndCrystal && mc.player.distanceTo(var2) <= this.crystalDistance.getValue()) {
               return !(mc.player.getOffhandItem().getItem() instanceof PlayerHeadItem) || !this.noBall.getValue();
            }
         }

         return false;
      }
   }

   private boolean checkTnt() {
      if (!this.tntCheck.getValue()) {
         return false;
      } else {
         for (Entity var2 : mc.level.entitiesForRendering()) {
            float var3 = mc.player.distanceTo(var2);
            if ((var2 instanceof PrimedTnt || var2 instanceof MinecartTNT) && var3 <= this.tntDistance.getValue()) {
               return true;
            }
         }

         return false;
      }
   }

   private float getAbsorption() {
      return mc.player.getAbsorptionAmount();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      if (this.lockHeld) {
         this.lockHeld = false;
      }

      this.resetSwapBack();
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
}
