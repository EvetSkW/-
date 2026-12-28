package ru.white.mixin;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.HeldItemContext;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import ru.white.module.impl.render.CustomSwordsModule;

@Environment(EnvType.CLIENT)
@Mixin({ItemModelManager.class})
public abstract class ItemModelResolverMixin {
   @ModifyVariable(
      method = {"update"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0,
      require = 0
   )
   private ItemStack white$replaceSword(
      ItemStack var1, ItemRenderState var2, ItemStack var3, ItemDisplayContext var4, World var5, HeldItemContext var6, int var7
   ) {
      CustomSwordsModule var8 = CustomSwordsModule.getInstance();
      if (var8 != null && var8.isEnabled() && isSword(var1)) {
         if (var8.isSelfOnly() && var6 != null && var6.getEntity() != null && var6.getEntity() != MinecraftClient.getInstance().player) {
            return var1;
         } else {
            ItemStack var9 = var1.copy();
            var9.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(List.of(), List.of(), List.of(var8.getSelectedWeapon()), List.of()));
            return var9;
         }
      } else {
         return var1;
      }
   }

   private static boolean isSword(ItemStack var0) {
      return var0.isOf(Items.WOODEN_SWORD)
         || var0.isOf(Items.STONE_SWORD)
         || var0.isOf(Items.IRON_SWORD)
         || var0.isOf(Items.GOLDEN_SWORD)
         || var0.isOf(Items.DIAMOND_SWORD)
         || var0.isOf(Items.NETHERITE_SWORD);
   }
}
