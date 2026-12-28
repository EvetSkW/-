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

import java.util.stream.IntStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.vehicle.TntMinecartEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PlayerHeadItem;
import net.minecraft.item.ShieldItem;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.screen.slot.SlotActionType;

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
      if (mc.player != null && mc.player.isAlive() && mc.world != null) {
         this.nonEnchantedTotems = (int)IntStream.range(0, 36)
            .mapToObj(var0 -> mc.player.getInventory().getStack(var0))
            .filter(var0 -> var0.getItem() == Items.TOTEM_OF_UNDYING && !var0.hasGlint())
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
      return mc.player.isUsingItem() && this.notSwapifEat.getValue() && !(mc.player.getActiveItem().getItem() instanceof ShieldItem);
   }

   private void swap() {
      int var1 = this.findNonEnchantedTotemSlot();
      boolean var2 = this.isTotemInHands();
      if (this.canSwap()) {
         if (var1 >= 0 && !var2) {
            if (!this.lockHeld) {
               this.setKey(false);
               mc.options.sprintKey.setPressed(false);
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

            if (mc.currentScreen == null || mc.currentScreen instanceof InventoryScreen) {
               if (this.oldOffhandItem.isEmpty() && !mc.player.getOffHandStack().isEmpty()) {
                  this.oldOffhandItem = mc.player.getOffHandStack().copy();
                  this.oldSlot = var1;
               }

               if (var1 != this.lastNotifiedTotemSlot) {
                  this.lastNotifiedTotemSlot = var1;
                  int var5 = var1 >= 36 ? var1 - 36 : var1;
                  ItemStack var4 = mc.player.getInventory().getStack(var5).copy();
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
         if (mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING) && !this.canSwap()) {
            if (!this.lockHeld) {
               this.setKey(false);
               mc.options.sprintKey.setPressed(false);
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

            if (mc.currentScreen == null || mc.currentScreen instanceof InventoryScreen) {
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
      mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, var1, var2, SlotActionType.SWAP, mc.player);
      mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(mc.player.playerScreenHandler.syncId));
   }

   private void resetSwapBack() {
      this.oldOffhandItem = ItemStack.EMPTY;
      this.oldSlot = -1;
      this.lastNotifiedTotemSlot = -1;
   }

   private int findNonEnchantedTotemSlot() {
      if (this.preferNonEnchanted.getValue()) {
         for (int var1 = 0; var1 < 36; var1++) {
            ItemStack var2 = mc.player.getInventory().getStack(var1);
            if (var2.getItem() == Items.TOTEM_OF_UNDYING && !var2.hasGlint()) {
               return var1 < 9 ? var1 + 36 : var1;
            }
         }
      }

      for (int var3 = 0; var3 < 36; var3++) {
         ItemStack var4 = mc.player.getInventory().getStack(var3);
         if (var4.getItem() == Items.TOTEM_OF_UNDYING) {
            return var3 < 9 ? var3 + 36 : var3;
         }
      }

      return -1;
   }

   public boolean isTotemInHands() {
      ItemStack var1 = mc.player.getMainHandStack();
      ItemStack var2 = mc.player.getOffHandStack();
      if (var1.getItem() == Items.TOTEM_OF_UNDYING) {
         return !var1.hasGlint() || !this.preferNonEnchanted.getValue() || this.nonEnchantedTotems <= 0;
      } else {
         return var2.getItem() != Items.TOTEM_OF_UNDYING ? false : !var2.hasGlint() || !this.preferNonEnchanted.getValue() || this.nonEnchantedTotems <= 0;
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
      ItemStack var1 = mc.player.getEquippedStack(EquipmentSlot.CHEST);
      boolean var2 = var1.getItem() == Items.ELYTRA && this.elytraHealthCheck.getValue();
      return var2 && this.checkHealth();
   }

   private boolean checkFall() {
      return !this.fallCheck.getValue() ? false : !mc.player.isOnGround() && mc.player.getVelocity().y < -0.8F;
   }

   private boolean checkHealth() {
      return mc.player.getHealth() + this.getAbsorption() <= this.elytraHealth.getValue();
   }

   private boolean checkCrystal() {
      if (!this.crystalCheck.getValue()) {
         return false;
      } else {
         for (Entity var2 : mc.world.getEntities()) {
            if (var2 instanceof EndCrystalEntity && mc.player.distanceTo(var2) <= this.crystalDistance.getValue()) {
               return !(mc.player.getOffHandStack().getItem() instanceof PlayerHeadItem) || !this.noBall.getValue();
            }
         }

         return false;
      }
   }

   private boolean checkTnt() {
      if (!this.tntCheck.getValue()) {
         return false;
      } else {
         for (Entity var2 : mc.world.getEntities()) {
            float var3 = mc.player.distanceTo(var2);
            if ((var2 instanceof TntEntity || var2 instanceof TntMinecartEntity) && var3 <= this.tntDistance.getValue()) {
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
      KeyBinding[] var2 = new KeyBinding[]{
         mc.options.forwardKey, mc.options.backKey, mc.options.leftKey, mc.options.rightKey, mc.options.jumpKey
      };
      long var3 = mc.getWindow().getHandle();

      for (KeyBinding var8 : var2) {
         boolean var9 = var1 && InputUtil.isKeyPressed(mc.getWindow(), var8.getDefaultKey().getCode());
         var8.setPressed(var9);
      }
   }
}
