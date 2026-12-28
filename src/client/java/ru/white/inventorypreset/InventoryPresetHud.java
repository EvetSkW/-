package ru.white.inventorypreset;

import ru.white.MoluchClient;
import ru.white.module.impl.utils.UnHookModule;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.Render2D;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;

import java.util.ArrayList;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;
import ru.white.mixin.HandledScreenAccessor;

@Environment(EnvType.CLIENT)
public final class InventoryPresetHud {
   private static final float PANEL_W = 118.0F;
   private static final float ROW_H = 21.0F;

   private InventoryPresetHud() {
   }

   public static void render(GuiGraphicsExtractor var0, int var1, int var2) {
      if (UnHookModule.unhooked) return;

      Minecraft var3 = Minecraft.getInstance();
      if (MoluchClient.get() != null && MoluchClient.get().inventoryPresetManager() != null) {
         if (var3.gui.screen() instanceof AbstractContainerScreen var4) {
            InventoryPresetManager var25 = MoluchClient.get().inventoryPresetManager();
            HandledScreenAccessor var6 = (HandledScreenAccessor)var4;
            int var7 = var6.getScreenX();
            int var8 = var6.getScreenY();
            float var9 = 2.0F / (float)var3.getWindow().getGuiScale();

            Render2D.beginOverlay();
            drawItem(var0, Items.CHEST.getDefaultInstance(), (float)(var7 + 160) / var9, (float)(var8 - 11) / var9, var9);

            if (var25.activePreset().isEmpty()) {
               Render2D.endOverlay();
            } else {
               Map var10 = var25.missingItems();
               ArrayList var11 = new ArrayList(var10.values());
               int var12 = Math.min(8, Math.max(1, var11.size()));
               int var13 = var25.missingScroll(var11.size(), var12);
               float var14 = (float)(var7 + 182) / var9;
               float var15 = (float)(var8 + 8) / var9;
               float var16 = 31.0F + (float)var12 * 21.0F + 27.0F;
               float var17 = (float)var1 / var9;
               float var18 = (float)var2 / var9;
               FontHelper var19 = FontRegistry.sf_regular;

               DrawUtils.Shape.glow(var14, var15, 118.0F, var16 - 0.5F, ColorUtils.getColor(0, 0.15F), 8.0F, 15.0F, 1.0F);
               DrawUtils.Blur.blur(var14, var15, 118.0F, var16, 1.0F, 8.0F, ColorUtils.multAlpha(ColorUtils.multDark(ColorUtils.background(), 0.6F), 1.0F));
               DrawUtils.Shape.outline(var14, var15, 118.0F, var16, 0.5F, ColorUtils.replAlpha(ColorUtils.client(), 0.35F), 8.0F);
               FontRegistry.icon.draw("K", var14 + 8.0F, var15 + 11.0F, 6.5F, ColorUtils.client());
               var19.draw("Не хватает", var14 + 19.0F, var15 + 10.0F, 6.5F, ColorUtils.getColor(200));

               if (var11.size() > var12) {
                  String var20 = var13 + 1 + "–" + Math.min(var11.size(), var13 + var12) + " / " + var11.size();
                  var19.draw(var20, var14 + 118.0F - 8.0F - var19.getWidth(var20, 5.5F), var15 + 10.5F, 5.5F, ColorUtils.getColor(255, 0.35F));
               }

               float var26 = var15 + 25.0F;
               if (var10.isEmpty()) {
                  var19.draw("Все предметы найдены", var14 + 8.0F, var26 + 6.0F, 6.0F, ColorUtils.getColor(110, 220, 140, 1.0F));
               } else {
                  for (int var21 = var13; var21 < Math.min(var11.size(), var13 + var12); var21++) {
                     InventoryPresetManager.iiliilliliilliliilliliillilliililliililiililli var22 = (InventoryPresetManager.iiliilliliilliliilliliillilliililliililiililli)var11.get(var21);
                     boolean var23 = inside(var17, var18, var14 + 4.0F, var26, 110.0F, 19.0F);

                     DrawUtils.Shape.rect(var14 + 4.0F, var26, 110.0F, 19.0F, ColorUtils.getColor(40, var23 ? 0.3F : 0.15F), 5.0F);
                     if (var23) {
                        DrawUtils.Shape.outline(var14 + 4.0F, var26, 110.0F, 19.0F, 0.5F, ColorUtils.replAlpha(ColorUtils.client(), 1.0F), 5.0F);
                     }

                     ItemStack var24 = var22.stack();
                     if (!var24.isEmpty()) {
                        drawItem(var0, var24, var14 + 13.0F, var26 + 10.5F - 1.0F, var9);
                     }

                     var19.draw("x" + var22.count(), var14 + 24.0F, var26 + 5.4F, 8.0F, ColorUtils.getColor(230));
                     var26 += 21.0F;
                  }
               }

               float var27 = var15 + var16 - 23.0F;
               boolean var28 = inside(var17, var18, var14 + 5.0F, var27, 108.0F, 18.0F);
               boolean var29 = var25.isArranging();

               DrawUtils.Shape.rect(
                       var14 + 5.0F,
                       var27,
                       108.0F,
                       18.0F,
                       var29 ? ColorUtils.getColor(200, 60, 60, 0.35F) : ColorUtils.replAlpha(ColorUtils.client(), var28 ? 0.35F : 0.2F),
                       5.0F
               );
               DrawUtils.Shape.outline(
                       var14 + 5.0F,
                       var27,
                       108.0F,
                       18.0F,
                       0.5F,
                       var29 ? ColorUtils.getColor(200, 60, 60, 1.0F) : ColorUtils.replAlpha(ColorUtils.client(), var28 ? 1.0F : 0.4F),
                       5.0F
               );
               var19.drawCentered(var29 ? "Остановить" : "Разложить всё", var14 + 59.0F, var27 + 5.5F, 6.5F, ColorUtils.getColor(255, 0.9F));

               Render2D.endOverlay();
            }
         }
      }
   }

   private static void drawItem(GuiGraphicsExtractor var0, ItemStack var1, float var2, float var3, float var4) {
      Matrix3x2fStack var5 = var0.pose();
      var5.pushMatrix();
      var5.translate(var2 * var4, var3 * var4);
      var5.scale(var4, var4);
      var0.item(var1, -8, -8);
      var5.popMatrix();
   }

   private static boolean inside(float var0, float var1, float var2, float var3, float var4, float var5) {
      return var0 >= var2 && var0 < var2 + var4 && var1 >= var3 && var1 < var3 + var5;
   }
}