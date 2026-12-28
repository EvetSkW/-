package ru.white.utils.render;

import ru.white.alt.AccountData;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.theme.ThemeColors;
import ru.white.utils.ItemRendererUtils;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.font.FontRegistry;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.world.item.ItemStack;

@Environment(EnvType.CLIENT)
public final class InventoryHudRenderer implements HudRenderer {
   private final Animator visibility = new Animator();
   private final ItemStack[] displayedItems = new ItemStack[27];

   public void onRender(HudElementSetting var1, HudSettingsModule var2, RenderContextEvent var3) {
      if (mc.player != null) {
         boolean var4 = true;

         for (int var5 = 9; var5 < 36; var5++) {
            if (!mc.player.getInventory().getItem(var5).isEmpty()) {
               var4 = false;
               break;
            }
         }

         if (!var4) {
            for (int var21 = 9; var21 < 36; var21++) {
               this.displayedItems[var21 - 9] = mc.player.getInventory().getItem(var21).copy();
            }
         }

         boolean var22 = !var4 || !var1.hideWhenEmpty;
         this.visibility.update();
         this.visibility
            .run(var22 ? 1.0 : 0.0, 0.1F, var22 ? EasingFunctions.BACK_OUT_SMOOTH : EasingFunctions.QUINT_OUT, true);
         float var6 = this.visibility.get();
         if (var4 && var6 <= 0.01F) {
            if (var1.hideWhenEmpty) {
               var1.active = false;
            } else if (mc.gui.screen() instanceof ChatScreen) {
               var1.active = false;
            } else {
               float var23 = var2.scaleFor(var1);
               HudPanelDrawer.drawEmpty(var1, var2.inventory.getName(), 80.0F * var23, 20.0F * var23, 7.0F * var23, var23);
            }
         } else {
            float var7 = var2.scaleFor(var1);
            float var8 = 18.0F * var7;
            float var9 = var1.width(9.0F * var8 + 10.0F * var7);
            float var10 = var1.height(3.0F * var8 + 16.0F * var7);
            float var11 = var1.position.x;
            float var12 = var1.position.y;
            HudPanelDrawer.draw(var11, var12, var9, var10, 7.0F * var7, var6);
            DrawUtils.Shape.rect(
               var11 + 7.0F * var7,
               var12 + 7.0F * var7,
               4.0F * var7,
               4.0F * var7,
               ColorUtils.replAlpha(ThemeColors.getHudColor(), var6),
               4.0F * var7
            );
            FontRegistry.sf_regular
               .draw(
                       var2.inventory.getName(),
                  var11 + 16.0F * var7,
                  var12 + 4.0F * var7,
                  5.5F * var7,
                  ColorUtils.replAlpha(ThemeColors.getTextColor(), var6)
               );

            for (int var13 = 9; var13 < 36; var13++) {
               ItemStack var14 = var4 ? this.displayedItems[var13 - 9] : mc.player.getInventory().getItem(var13);
               if (var14 == null) {
                  var14 = ItemStack.EMPTY;
               }

               int var15 = 2 - (var13 - 9) / 9;
               int var16 = var13 % 9;
               float var17 = var11 + 5.0F * var7 + (float)var16 * var8;
               float var18 = var12 + 10.0F * var7 + (float)var15 * var8;
               ItemRendererUtils.drawItemWithContext(var3.getDrawContext(), var14, var17, var18, var7, var6);
               if (!var14.isEmpty() && var14.getCount() > 1) {
                  String var19 = String.valueOf(var14.getCount());
                  float var20 = FontRegistry.sf_regular.getWidth(var19, 4.5F * var7);
                  FontRegistry.sf_regular
                     .draw(var19, var17 + 16.0F * var7 - var20, var18 + 13.0F * var7, 4.5F * var7, ColorUtils.getColor(255, var6));
               }
            }

            var1.active = true;
            var1.size.set(var9, var10);
         }
      }
   }

   @Override
   public void onRender(HudElementSetting var1, HudSettingsModule var2) {
   }
}
