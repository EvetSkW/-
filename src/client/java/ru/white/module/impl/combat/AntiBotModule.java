package ru.white.module.impl.combat;

import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

@ModuleInfoAnnotation(
   name = "Anti Bot",
   desc = "Не дает Attack Aura ударить бота",
   category = ModuleCategory.COMBAT
)
@Environment(EnvType.CLIENT)
public class AntiBotModule extends Module {
   private final List<PlayerEntity> bots = new ArrayList<>();

   public static AntiBotModule getInstance() {
      return ModuleRegistry.get(AntiBotModule.class);
   }

   @PriorityAnnotation
   public void onTick(TickEvent var1) {
      this.reallyWorldCheck();
   }

   private void reallyWorldCheck() {
      if (mc.player != null && mc.world != null) {
         for (PlayerEntity var2 : mc.world.getPlayers()) {
            if (var2 != null && var2 != mc.player) {
               boolean var3 = false;
               boolean var4 = false;
               boolean var5 = false;
               boolean var6 = var2.getOffHandStack().getItem() == Items.AIR;
               boolean var7 = var2.getEquippedStack(EquipmentSlot.FEET).getItem() == Items.LEATHER_BOOTS
                  || var2.getEquippedStack(EquipmentSlot.FEET).getItem() == Items.IRON_BOOTS
                  || var2.getEquippedStack(EquipmentSlot.LEGS).getItem() == Items.LEATHER_LEGGINGS
                  || var2.getEquippedStack(EquipmentSlot.LEGS).getItem() == Items.IRON_LEGGINGS
                  || var2.getEquippedStack(EquipmentSlot.CHEST).getItem() == Items.LEATHER_CHESTPLATE
                  || var2.getEquippedStack(EquipmentSlot.CHEST).getItem() == Items.IRON_CHESTPLATE
                  || var2.getEquippedStack(EquipmentSlot.HEAD).getItem() == Items.LEATHER_HELMET
                  || var2.getEquippedStack(EquipmentSlot.HEAD).getItem() == Items.IRON_HELMET;
               boolean var8 = var2.getMainHandStack().getItem() != Items.AIR;
               boolean var9 = var2.getHungerManager().getFoodLevel() == 20;

               for (EquipmentSlot var13 : new EquipmentSlot[]{
                  EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
               }) {
                  ItemStack var14 = var2.getEquippedStack(var13);
                  if (!var3 && var14.getItem() != Items.AIR) {
                     var3 = true;
                  }

                  if (!var4 && var14.isEnchantable()) {
                     var4 = true;
                  }

                  if (!var5 && !var14.isDamaged()) {
                     var5 = true;
                  }
               }

               if (!var3 || !var4 || !var5 || !var6 || !var7 || !var8 || !var9) {
                  this.bots.remove(var2);
               } else if (!this.bots.contains(var2)) {
                  this.bots.add(var2);
               }
            }
         }
      }
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.bots.clear();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.bots.clear();
   }

   public boolean isBot(Entity var1) {
      if (var1 instanceof PlayerEntity var2 && this.bots.contains(var2)) {
         return true;
      }

      return false;
   }

   public boolean isBot(LivingEntity var1) {
      if (var1 instanceof PlayerEntity var2 && this.bots.contains(var2)) {
         return true;
      }

      return false;
   }

   public boolean checkBot(Entity var1) {
      return this.isBot(var1);
   }
}
