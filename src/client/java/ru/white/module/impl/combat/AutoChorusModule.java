package ru.white.module.impl.combat;

import ru.white.manager.event_impl.AttackTargetEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.utils.math.Timer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

@ModuleInfoAnnotation(
   name = "Auto Chorus",
   desc = "Повторяет поедание хоруса за целью ауры",
   category = ModuleCategory.COMBAT
)
@Environment(EnvType.CLIENT)
public class AutoChorusModule extends Module {
   private int previousSlot = -1;
   private int chorusSlot = -1;
   private boolean usingChorus;
   private LivingEntity chorusTarget;
   private final Timer eatTimer = new Timer();

   @PriorityAnnotation
   public void onUpdate(TickEvent var1) {
      if (mc.player != null && mc.interactionManager != null && mc.world != null) {
         LivingEntity var2 = AttackAura.target;
         boolean var3 = var2 != null && mc.player.distanceTo(var2) < 5.0F && var2.isUsingItem() && var2.getActiveItem().isOf(Items.CHORUS_FRUIT);
         if (!var3) {
            this.eatTimer.reset();
            if (this.usingChorus) {
               this.stopEating();
            }
         } else if (!this.usingChorus) {
            if (this.eatTimer.hasTimeElapsed(200L)) {
               this.startEating(var2);
            }
         } else {
            if (var2 != this.chorusTarget || this.eatTimer.hasTimeElapsed(1000L)) {
               this.stopEating();
            }
         }
      }
   }

   @PriorityAnnotation
   public void onAttack(AttackTargetEvent var1) {
      if (this.usingChorus) {
         var1.cancel();
      }
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      this.stopEating();
   }

   @Override
   protected void onDisable() {
      this.stopEating();
   }

   private void startEating(LivingEntity var1) {
      this.chorusSlot = this.findChorus();
      if (this.chorusSlot != -1) {
         this.previousSlot = mc.player.getInventory().getSelectedSlot();
         if (this.chorusSlot < 9) {
            mc.player.getInventory().setSelectedSlot(this.chorusSlot);
            mc.interactionManager.syncSelectedSlot();
         } else {
            mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, this.chorusSlot, this.previousSlot, SlotActionType.SWAP, mc.player);
         }

         this.chorusTarget = var1;
         this.usingChorus = true;
         mc.options.useKey.setPressed(true);
      }
   }

   private void stopEating() {
      if (mc.options != null) {
         mc.options.useKey.setPressed(false);
      }

      if (mc.player != null && mc.interactionManager != null && this.chorusSlot != -1) {
         if (this.chorusSlot < 9) {
            mc.player.getInventory().setSelectedSlot(this.previousSlot);
            mc.interactionManager.syncSelectedSlot();
         } else {
            mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, this.chorusSlot, this.previousSlot, SlotActionType.SWAP, mc.player);
         }
      }

      this.previousSlot = -1;
      this.chorusSlot = -1;
      this.chorusTarget = null;
      this.usingChorus = false;
   }

   private int findChorus() {
      for (int var1 = 0; var1 < 36; var1++) {
         if (mc.player.getInventory().getStack(var1).isOf(Items.CHORUS_FRUIT)) {
            return var1;
         }
      }

      return -1;
   }
}
