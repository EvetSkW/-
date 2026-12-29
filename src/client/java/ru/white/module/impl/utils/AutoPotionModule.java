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
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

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
      if (mc.player != null && mc.level != null && mc.gameMode != null && mc.player.connection != null) {
         if (mc.gui.screen() == null && !mc.player.isUsingItem()) {
             List<Integer> var2 = this.collectPotionSlots();
            if (var2.isEmpty()) {
               this.restoreSlot();
            } else {
               TargetESP.update(new RotationState(mc.player.getYRot(), 90.0F), 180.0F, 180.0F, 2, 90);
               if (!(mc.player.getXRot() < 88.0F)) {
                  if (this.throwCooldown.isReached((long)this.delay.getValue().floatValue())) {
                     this.oldSlot = mc.player.getInventory().getSelectedSlot();

                     for (int var4 : var2) {
                        mc.player.getInventory().setSelectedSlot(var4);
                        mc.player.connection.send(new ServerboundSetCarriedItemPacket(var4));
                        mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                        mc.player.swingAndResetAttackStrength(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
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
         if (mc.player.connection != null) {
            mc.player.connection.send(new ServerboundSetCarriedItemPacket(this.oldSlot));
         }

         this.oldSlot = -1;
      }
   }

   private List<Integer> collectPotionSlots() {
      ArrayList<Integer> var1 = new ArrayList<Integer>();
      HashSet<String> var2 = new HashSet<String>();

      for (int var3 = 0; var3 <= 8; var3++) {
         ItemStack var4 = mc.player.getInventory().getItem(var3);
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
      PotionContents var3 = (PotionContents)var1.get(DataComponents.POTION_CONTENTS);
      if (var3 == null) {
         return var2;
      } else {
         for (MobEffectInstance var5 : var3.getAllEffects()) {
            Holder var6 = var5.getEffect();
            String var7 = this.effectKey(var6);
            if (var7 != null && this.potions.getValue(var7) && !mc.player.hasEffect(var6)) {
               var2.add(var7);
            }
         }

         return var2;
      }
   }

   private String effectKey(Holder<MobEffect> var1) {
      if (var1.value() == MobEffects.STRENGTH.value()) {
         return "Сила";
      } else if (var1.value() == MobEffects.SPEED.value()) {
         return "Скорость";
      } else {
         return var1.value() == MobEffects.FIRE_RESISTANCE.value() ? "Огнестойкость" : null;
      }
   }
}
