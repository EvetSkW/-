package ru.white.mixin;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import ru.white.module.impl.render.CustomSwordsModule;

@Environment(EnvType.CLIENT)
@Mixin({ItemModelResolver.class})
public abstract class ItemModelResolverMixin {
   @ModifyVariable(
      method = {"appendItemLayers"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0,
      require = 0
   )
   private ItemStack white$replaceSword(
      ItemStack var1, ItemStackRenderState var2, ItemStack var3, ItemDisplayContext var4, Level var5, ItemOwner var6, int var7
   ) {
      CustomSwordsModule var8 = CustomSwordsModule.getInstance();
      if (var8 != null && var8.isEnabled() && isSword(var1)) {
         if (var8.isSelfOnly() && var6 != null && var6.asLivingEntity() != null && var6.asLivingEntity() != Minecraft.getInstance().player) {
            return var1;
         } else {
            ItemStack var9 = var1.copy();
            var9.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(var8.getSelectedWeapon()), List.of()));
            return var9;
         }
      } else {
         return var1;
      }
   }

   private static boolean isSword(ItemStack var0) {
      return var0.is(Items.WOODEN_SWORD)
         || var0.is(Items.STONE_SWORD)
         || var0.is(Items.IRON_SWORD)
         || var0.is(Items.GOLDEN_SWORD)
         || var0.is(Items.DIAMOND_SWORD)
         || var0.is(Items.NETHERITE_SWORD);
   }
}
