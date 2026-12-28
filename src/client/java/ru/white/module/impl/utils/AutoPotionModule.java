package ru.white.module.impl.utils;

import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.RotationState;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.MultiBoolSetting;
import ru.white.utils.TargetESP;
import ru.white.utils.math.Timer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Hand;

@ModuleInfoAnnotation(
   name = "Auto Potion",
   desc = "Смотрит вниз и кидает все нужные зелья сразу (Сила, Скорость, Огнестойкость), когда эффекта нет",
   category = ModuleCategory.OTHER
)
@Environment(EnvType.CLIENT)
public class AutoPotionModule extends Module {
   public final MultiBoolSetting potions = new MultiBoolSetting(
      this,
      "Зелья",
      new BoolSetting("Сила", true),
      new BoolSetting("Скорость", true),
      new BoolSetting("Огнестойкость", true)
   );
   public final FloatSetting delay = new FloatSetting(
      this, "Задержка", 500.0F, 100.0F, 2000.0F, 50.0F
   );
   private final Timer throwCooldown = new Timer();
   private int oldSlot = -1;

   @Override
   protected void onDisable() {
      this.restoreSlot();
   }

   @PriorityAnnotation
   public void onUpdate(TickEvent var1) {
      if (mc.player != null && mc.world != null && mc.interactionManager != null && mc.player.networkHandler != null) {
         if (mc.currentScreen == null && !mc.player.isUsingItem()) {
             List<Integer> var2 = this.collectPotionSlots();
            if (var2.isEmpty()) {
               this.restoreSlot();
            } else {
               TargetESP.update(new RotationState(mc.player.getYaw(), 90.0F), 180.0F, 180.0F, 2, 90);
               if (!(mc.player.getPitch() < 88.0F)) {
                  if (this.throwCooldown.isReached((long)this.delay.getValue().floatValue())) {
                     this.oldSlot = mc.player.getInventory().getSelectedSlot();

                     for (int var4 : var2) {
                        mc.player.getInventory().setSelectedSlot(var4);
                        mc.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(var4));
                        mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
                        mc.player.swingHand(Hand.MAIN_HAND);
                     }

                     this.restoreSlot();
                     this.throwCooldown.reset();
                  }
               }
            }
         }
      }
   }

   private void restoreSlot() {
      if (this.oldSlot != -1 && mc.player != null) {
         mc.player.getInventory().setSelectedSlot(this.oldSlot);
         if (mc.player.networkHandler != null) {
            mc.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(this.oldSlot));
         }

         this.oldSlot = -1;
      }
   }

   private List<Integer> collectPotionSlots() {
      ArrayList<Integer> var1 = new ArrayList<Integer>();
      HashSet<String> var2 = new HashSet<String>();

      for (int var3 = 0; var3 <= 8; var3++) {
         ItemStack var4 = mc.player.getInventory().getStack(var3);
         if (var4.getItem() == Items.SPLASH_POTION) {
            List<String> var5 = this.getEligibleEffects(var4);
            if (!var5.isEmpty()) {
               boolean var6 = false;

               for (String var8 : var5) {
                  if (!var2.contains(var8)) {
                     var6 = true;
                     break;
                  }
               }

               if (var6) {
                  var1.add(var3);
                  var2.addAll(var5);
               }
            }
         }
      }

      return var1;
   }

   private List<String> getEligibleEffects(ItemStack var1) {
      ArrayList var2 = new ArrayList();
      PotionContentsComponent var3 = (PotionContentsComponent)var1.get(DataComponentTypes.POTION_CONTENTS);
      if (var3 == null) {
         return var2;
      } else {
         for (StatusEffectInstance var5 : var3.getEffects()) {
            RegistryEntry var6 = var5.getEffectType();
            String var7 = this.effectKey(var6);
            if (var7 != null && this.potions.getValue(var7) && !mc.player.hasStatusEffect(var6)) {
               var2.add(var7);
            }
         }

         return var2;
      }
   }

   private String effectKey(RegistryEntry<StatusEffect> var1) {
      if (var1.value() == StatusEffects.STRENGTH.value()) {
         return "Сила";
      } else if (var1.value() == StatusEffects.SPEED.value()) {
         return "Скорость";
      } else {
         return var1.value() == StatusEffects.FIRE_RESISTANCE.value() ? "Огнестойкость" : null;
      }
   }
}
