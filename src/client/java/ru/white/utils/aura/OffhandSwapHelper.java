package ru.white.utils.aura;

import ru.white.utils.MinecraftAccessor;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.AttributeModifiersComponent.Entry;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

@Environment(EnvType.CLIENT)
public final class OffhandSwapHelper implements MinecraftAccessor {
   private static final Pattern DAMAGE_PATTERN = Pattern.compile("(?:урон|damage)[:\\s]*([+-]?\\d+(?:[.,]\\d+)?)", 2);
   private static final long DEFAULT_RETURN_DELAY_MS = 1000L;
   private static final long MIN_COMBAT_QUIET_MS = 1500L;
   private int swappedSlot = -1;
   private int restoreTick = -1;
   private String filter;
   private long legitLastHitTime = 0L;
   private boolean legitDefensive = false;

   public void beforeAttack(boolean var1, boolean var2) {
      this.beforeAttack(var1, var2, "", "");
   }

   public void beforeAttack(boolean var1, boolean var2, String var3, String var4) {
      if (var1 && this.swappedSlot == -1 && this.canCrit()) {
         int var5 = this.findNamedSlot(var4);
         if (var5 == -1) {
            var5 = this.findMaxDamageSlot();
         }

         if (var5 != -1) {
            this.swapToOffhand(var5, var2);
         }
      }
   }

   public void afterAttack(boolean var1, boolean var2) {
      if (var1 && this.swappedSlot != -1) {
         if (var2) {
            this.restoreTick = mc.player.age + 1;
         } else {
            this.restore();
         }
      }
   }

   public void tick() {
      if (this.restoreTick != -1 && mc.player != null && mc.player.age >= this.restoreTick) {
         this.restore();
      }
   }

   public void tickLegit(boolean var1, boolean var2, String var3, String var4, long var5) {
      if (var1 && mc.player != null && mc.world != null && mc.interactionManager != null) {
         this.updateHitState();
         long var7 = Math.max(var5 >= 0L ? var5 : 1000L, 1500L);
         long var9 = System.currentTimeMillis() - this.legitLastHitTime;
         if (this.legitDefensive && mc.player.hurtTime <= 0 && mc.player.timeUntilRegen <= 0 && var9 >= var7) {
            this.legitDefensive = false;
         }

         boolean var11 = this.legitDefensive || !var2;
         ItemStack var12 = mc.player.getOffHandStack();
         if (var11) {
            if (!this.isAuto(var3)) {
               if (!this.offhandContains(var12, var3)) {
                  int var14 = this.findNamedSlot(var3);
                  if (var14 != -1) {
                     this.swapLegitItem(var14);
                  }
               }
            }
         } else if (!this.isDesiredDamageOffhand(var12, var4)) {
            int var13 = this.findNamedSlot(var4);
            if (var13 == -1) {
               var13 = this.findMaxDamageSlot();
            }

            if (var13 != -1) {
               this.swapLegitItem(var13);
            }
         }
      }
   }

   private void updateHitState() {
      if (mc.player.hurtTime > 0) {
         DamageSource var1 = mc.player.getRecentDamageSource();
         if (var1 != null && var1.getAttacker() != null) {
            this.legitLastHitTime = System.currentTimeMillis();
            this.legitDefensive = true;
         }
      }
   }

   private boolean isAuto(String var1) {
      if (var1 == null) {
         return true;
      } else {
         String var2 = sanitizeItemName(var1).toLowerCase(Locale.ROOT);
         return var2.isBlank() || var2.equals("авто");
      }
   }

   private boolean offhandContains(ItemStack var1, String var2) {
      if (var1.isEmpty()) {
         return false;
      } else {
         String var3 = sanitizeItemName(var2).toLowerCase(Locale.ROOT);
         return var3.isBlank() ? true : sanitizeItemName(var1.getName().getString()).toLowerCase(Locale.ROOT).contains(var3);
      }
   }

   private boolean isDesiredDamageOffhand(ItemStack var1, String var2) {
      if (var1.isEmpty()) {
         return false;
      } else {
         String var3 = sanitizeItemName(var2).toLowerCase(Locale.ROOT);
         if (!var3.isBlank()) {
            return sanitizeItemName(var1.getName().getString()).toLowerCase(Locale.ROOT).contains(var3);
         } else {
            double var4 = this.extractDamage(var1);
            if (var4 <= 0.0) {
               return false;
            } else {
               for (int var6 = 0; var6 < 36; var6++) {
                  if (this.extractDamage(mc.player.getInventory().getStack(var6)) > var4 + 1.0E-9) {
                     return false;
                  }
               }

               return true;
            }
         }
      }
   }

   public void reset() {
      this.restore();
      this.legitLastHitTime = 0L;
      this.legitDefensive = false;
   }

   public void setFilter(String var1) {
      String var2 = sanitizeItemName(var1);
      this.filter = var2.isBlank() ? null : var2;
   }

   public void clearFilter() {
      this.filter = null;
   }

   public String getFilter() {
      return this.filter;
   }

   private boolean canCrit() {
      return mc.player != null
         && !mc.player.isOnGround()
         && mc.player.getVelocity().y <= 0.0
         && !mc.player.isClimbing()
         && !mc.player.isTouchingWater()
         && mc.player.getVehicle() == null;
   }

   private int findMaxDamageSlot() {
      int var1 = -1;
      double var2 = 0.0;

      for (int var4 = 0; var4 < 36; var4++) {
         double var5 = this.extractDamage(mc.player.getInventory().getStack(var4));
         if (var5 > var2) {
            var2 = var5;
            var1 = var4;
         }
      }

      return var1;
   }

   private int findNamedSlot(String var1) {
      String var2 = sanitizeItemName(var1).toLowerCase(Locale.ROOT);
      if (!var2.isBlank() && mc.player != null) {
         for (int var3 = 0; var3 < 36; var3++) {
            ItemStack var4 = mc.player.getInventory().getStack(var3);
            if (!var4.isEmpty() && sanitizeItemName(var4.getName().getString()).toLowerCase(Locale.ROOT).contains(var2)) {
               return var3;
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   private double extractDamage(ItemStack var1) {
      if (!var1.isEmpty()
         && !var1.isOf(Items.WOODEN_SWORD)
         && !var1.isOf(Items.STONE_SWORD)
         && !var1.isOf(Items.IRON_SWORD)
         && !var1.isOf(Items.GOLDEN_SWORD)
         && !var1.isOf(Items.DIAMOND_SWORD)
         && !var1.isOf(Items.NETHERITE_SWORD)) {
         String var2 = sanitizeItemName(var1.getName().getString()).toLowerCase(Locale.ROOT);
         if (this.filter != null && !this.matchesFilter(var1, var2)) {
            return 0.0;
         } else if (this.filter != null || !var2.contains("талисман") && !var2.contains("сфер")) {
            LoreComponent var3 = (LoreComponent)var1.get(DataComponentTypes.LORE);
            if (var3 != null) {
               for (Text var5 : var3.lines()) {
                  double var6 = this.parseDamage(var5.getString());
                  if (var6 > 0.0) {
                     return var6;
                  }
               }
            }

            AttributeModifiersComponent var8 = (AttributeModifiersComponent)var1.get(DataComponentTypes.ATTRIBUTE_MODIFIERS);
            if (var8 != null) {
               for (Entry var10 : var8.modifiers()) {
                  if (var10.attribute().equals(EntityAttributes.ATTACK_DAMAGE)) {
                     return var10.modifier().value();
                  }
               }
            }

            return var1.getItem() instanceof AxeItem ? 9.0 : 0.0;
         } else {
            return 0.0;
         }
      } else {
         return 0.0;
      }
   }

   private boolean matchesFilter(ItemStack var1, String var2) {
      String var3 = sanitizeItemName(this.filter).toLowerCase(Locale.ROOT);
      if (var2.contains(var3)) {
         return true;
      } else {
         LoreComponent var4 = (LoreComponent)var1.get(DataComponentTypes.LORE);
         if (var4 == null) {
            return false;
         } else {
            for (Text var6 : var4.lines()) {
               if (sanitizeItemName(var6.getString()).toLowerCase(Locale.ROOT).contains(var3)) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   public static String sanitizeItemName(String var0) {
      return var0 == null ? "" : var0.replaceAll("(?i)§[0-9A-FK-OR]", "").replaceAll("[^\\p{L}\\p{N}\\s-]", " ").replaceAll("\\s+", " ").trim();
   }

   private double parseDamage(String var1) {
      Matcher var2 = DAMAGE_PATTERN.matcher(var1 == null ? "" : var1);
      if (!var2.find()) {
         return 0.0;
      } else {
         try {
            return Double.parseDouble(var2.group(1).replace(',', '.'));
         } catch (NumberFormatException var4) {
            return 0.0;
         }
      }
   }

   private void swapToOffhand(int var1, boolean var2) {
      if (var1 >= 0 && mc.player != null && mc.interactionManager != null) {
         int var3 = mc.player.currentScreenHandler.syncId;
         int var4 = var1 < 9 ? 36 + var1 : var1;
         mc.interactionManager.clickSlot(var3, var4, 40, SlotActionType.SWAP, mc.player);
         this.swappedSlot = var1;
         if (var2) {
            this.restoreTick = mc.player.age + 3;
         }
      }
   }

   private void swapLegitItem(int var1) {
      if (var1 >= 0 && mc.player != null && mc.interactionManager != null) {
         int var2 = mc.player.currentScreenHandler.syncId;
         int var3 = var1 < 9 ? 36 + var1 : var1;
         mc.interactionManager.clickSlot(var2, var3, 40, SlotActionType.SWAP, mc.player);
      }
   }

   private void restore() {
      if (this.swappedSlot != -1 && mc.player != null && mc.interactionManager != null) {
         int var1 = mc.player.currentScreenHandler.syncId;
         int var2 = this.swappedSlot < 9 ? 36 + this.swappedSlot : this.swappedSlot;
         mc.interactionManager.clickSlot(var1, var2, 40, SlotActionType.SWAP, mc.player);
         mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(var1));
         this.swappedSlot = -1;
         this.restoreTick = -1;
      }
   }
}
