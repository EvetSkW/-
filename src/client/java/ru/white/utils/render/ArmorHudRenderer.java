package ru.white.utils.render;

import ru.white.alt.AccountData;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.utils.ItemRendererUtils;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

@Environment(EnvType.CLIENT)
public final class ArmorHudRenderer implements HudRenderer {
   private final Animator visibility = new Animator();
   private final List<ItemStack> displayedItems = new ArrayList<>();

   public void onRender(HudElementSetting var1, HudSettingsModule var2, RenderContextEvent var3) {
      if (mc.player != null) {
         float var4 = var2.scaleFor(var1);
         ArrayList var5 = new ArrayList();

         for (EquipmentSlot var9 : new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD}) {
            ItemStack var10 = mc.player.getItemBySlot(var9);
            if (!var10.isEmpty()) {
               var5.add(var10);
            }
         }

         if (!var5.isEmpty()) {
            this.displayedItems.clear();
            var5.forEach(var1x -> this.displayedItems.add(((net.minecraft.world.item.ItemStack)var1x).copy()));
         }

         boolean var22 = !var5.isEmpty();
         this.visibility.update();
         this.visibility
            .run(var22 ? 1.0 : 0.0, 0.1F, var22 ? EasingFunctions.BACK_OUT_SMOOTH : EasingFunctions.QUINT_OUT, true);
         float var23 = this.visibility.get();
         if (!(var23 <= 0.01F) && !this.displayedItems.isEmpty()) {
            List var21 = this.displayedItems;
            float var24 = 18.0F * var4;
            float var25 = (4.0F + (float)var21.size() * 18.0F) * var4;
            float var26 = 21.0F * var4;
            float var11 = var1.position.x;
            float var12 = var1.position.y;
            HudPanelDrawer.draw(var11, var12, var25, var26, 6.0F * var4, var23);

            for (int var13 = 0; var13 < var21.size(); var13++) {
               ItemStack var14 = (ItemStack)var21.get(var13);
               float var15 = var11 + 3.0F * var4 + (float)var13 * var24;
               ItemRendererUtils.drawItemWithContext(var3.getDrawContext(), var14, var15, var12 + 1.0F * var4, var4, var23);
               if (var14.isDamageableItem() && var14.getDamageValue() > 0) {
                  float var16 = this.durability(var14);
                  float var17 = 14.0F * var4;
                  float var18 = 1.5F * var4;
                  float var19 = var15 + 1.0F * var4;
                  float var20 = var12 + 18.0F * var4;
                  DrawUtils.Shape.rect(var19, var20, var17, var18, ColorUtils.getColor(0, 0.35F * var23), var18 / 2.0F);
                  DrawUtils.Shape.rect(
                     var19, var20, Math.max(var18, var17 * var16), var18, ColorUtils.replAlpha(this.durabilityColor(var16), var23), var18 / 2.0F
                  );
               }
            }

            var1.active = true;
            var1.size.set(var25, var26);
         } else {
            var1.active = false;
         }
      }
   }

   @Override
   public void onRender(HudElementSetting var1, HudSettingsModule var2) {
   }

   private float durability(ItemStack var1) {
      return var1.isDamageableItem() && var1.getMaxDamage() > 0 ? Math.max(0.0F, 1.0F - (float)var1.getDamageValue() / (float)var1.getMaxDamage()) : 1.0F;
   }

   private int durabilityColor(float var1) {
      int var2 = ColorUtils.getColor(255, 75, 75);
      int var3 = ColorUtils.getColor(255, 205, 85);
      int var4 = ColorUtils.getColor(95, 220, 115);
      return var1 < 0.5F ? ColorUtils.overCol(var2, var3, var1 * 2.0F) : ColorUtils.overCol(var3, var4, (var1 - 0.5F) * 2.0F);
   }
}
