package ru.white.mixin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemLore;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin({ItemStack.class})
public abstract class ItemStackTooltipMixin {
   @Unique
   private static final Pattern PRICE_PATTERN = Pattern.compile("Цен[аaAАыЫ]?:?\\s*([\\d,\\s\\.]+)", 2);

   @Inject(
      method = {"getTooltipLines"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void appendUnitPrice(TooltipContext var1, Player var2, TooltipFlag var3, CallbackInfoReturnable<List<Component>> var4) {
      try {
         Minecraft var5 = Minecraft.getInstance();
         if (!(var5.gui.screen() instanceof ContainerScreen)) {
            return;
         }

          ItemStack var6 = ((ItemStack)(Object)this);
         if (var6.isEmpty() || var6.getCount() <= 1) {
            return;
         }

         int var7 = parsePriceFromLore(var6);
         if (var7 <= 0) {
            return;
         }

         int var8 = var7 / var6.getCount();
         if (var8 <= 0) {
            var8 = 1;
         }

         ArrayList var9 = new ArrayList((Collection)var4.getReturnValue());
         int var10 = findPriceLineIndex(var9);
         MutableComponent var11 = Component.literal("")
            .append(Component.literal("$ ").withStyle(ChatFormatting.DARK_GREEN))
            .append(Component.literal("За 1 шт: ").withStyle(ChatFormatting.WHITE))
            .append(Component.literal(formatPrice(var8)).withStyle(ChatFormatting.GREEN));
         if (var10 >= 0 && var10 + 1 <= var9.size()) {
            var9.add(var10 + 1, var11);
         } else {
            var9.add(var11);
         }

         var4.setReturnValue(var9);
      } catch (Exception var12) {
      }
   }

   @Unique
   private static int parsePriceFromLore(ItemStack var0) {
      ItemLore var1 = (ItemLore)var0.get(DataComponents.LORE);
      if (var1 == null) {
         return 0;
      } else {
         for (Component var3 : var1.lines()) {
            String var4 = ChatFormatting.stripFormatting(var3.getString());
            if (var4 != null) {
               Matcher var5 = PRICE_PATTERN.matcher(var4);
               if (var5.find()) {
                  try {
                     String var6 = var5.group(1).replaceAll("[,\\s\\.]", "");
                     return Integer.parseInt(var6);
                  } catch (NumberFormatException var7) {
                  }
               }
            }
         }

         return 0;
      }
   }

   @Unique
   private static int findPriceLineIndex(List<Component> var0) {
      for (int var1 = 0; var1 < var0.size(); var1++) {
         String var2 = ChatFormatting.stripFormatting(((Component)var0.get(var1)).getString());
         if (var2 != null) {
            Matcher var3 = PRICE_PATTERN.matcher(var2);
            if (var3.find()) {
               return var1;
            }

            String var4 = var2.toLowerCase();
            if (var4.contains("цена") || var4.contains("price") || var4.contains("цен")) {
               return var1;
            }
         }
      }

      return -1;
   }

   @Unique
   private static String formatPrice(int var0) {
      String var1 = String.valueOf(var0);
      StringBuilder var2 = new StringBuilder();

      for (int var3 = 0; var3 < var1.length(); var3++) {
         if (var3 > 0 && (var1.length() - var3) % 3 == 0) {
            var2.append('.');
         }

         var2.append(var1.charAt(var3));
      }

      return var2.toString();
   }
}
