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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@ModuleInfoAnnotation(
   name = "Anti Bot",
   desc = "Не дает Attack Aura ударить бота",
   category = ModuleCategory.COMBAT
)
@Environment(EnvType.CLIENT)
public class AntiBotModule extends Module {
   private final List<Player> bots = new ArrayList<>();

   public static AntiBotModule getInstance() {
      return ModuleRegistry.get(AntiBotModule.class);
   }

   @PriorityAnnotation
   public void onTick(TickEvent var1) {
      this.reallyWorldCheck();
   }

   private void reallyWorldCheck() {
      if (mc.player != null && mc.level != null) {
         for (Player var2 : mc.level.players()) {
            if (var2 != null && var2 != mc.player) {
               boolean var3 = false;
               boolean var4 = false;
               boolean var5 = false;
               boolean var6 = var2.getOffhandItem().getItem() == Items.AIR;
               boolean var7 = var2.getItemBySlot(EquipmentSlot.FEET).getItem() == Items.LEATHER_BOOTS
                  || var2.getItemBySlot(EquipmentSlot.FEET).getItem() == Items.IRON_BOOTS
                  || var2.getItemBySlot(EquipmentSlot.LEGS).getItem() == Items.LEATHER_LEGGINGS
                  || var2.getItemBySlot(EquipmentSlot.LEGS).getItem() == Items.IRON_LEGGINGS
                  || var2.getItemBySlot(EquipmentSlot.CHEST).getItem() == Items.LEATHER_CHESTPLATE
                  || var2.getItemBySlot(EquipmentSlot.CHEST).getItem() == Items.IRON_CHESTPLATE
                  || var2.getItemBySlot(EquipmentSlot.HEAD).getItem() == Items.LEATHER_HELMET
                  || var2.getItemBySlot(EquipmentSlot.HEAD).getItem() == Items.IRON_HELMET;
               boolean var8 = var2.getMainHandItem().getItem() != Items.AIR;
               boolean var9 = var2.getFoodData().getFoodLevel() == 20;

               for (EquipmentSlot var13 : new EquipmentSlot[]{
                  EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
               }) {
                  ItemStack var14 = var2.getItemBySlot(var13);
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
      if (var1 instanceof Player var2 && this.bots.contains(var2)) {
         return true;
      }

      return false;
   }

   public boolean isBot(LivingEntity var1) {
      if (var1 instanceof Player var2 && this.bots.contains(var2)) {
         return true;
      }

      return false;
   }

   public boolean checkBot(Entity var1) {
      return this.isBot(var1);
   }
}
