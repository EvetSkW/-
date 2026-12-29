package ru.white.screen;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.module.impl.combat.AutoSwapModule;
import ru.white.utils.ItemRendererUtils;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.MouseButtonConverter;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.Render2D;
import ru.white.utils.render.font.FontRegistry;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

@Environment(EnvType.CLIENT)
public class AutoSwapItemScreen extends Screen {
   private float scaleFix = 1.0F;
   private final AutoSwapModule module;
   private final int slotIndex;
   private final Screen parent;
   private static final float CELL_SIZE = 20.0F;
   private static final float CELL_GAP = 4.0F;
   private static final float PAD = 5.0F;
   private static final float TITLE_H = 14.0F;
   private static final float BTN_H = 14.0F;
   private static final float BTN_W = 44.0F;
   private static final int MAX_COLS = 7;
   private final List<ItemStack> items = new ArrayList<>();

   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
   }

   public AutoSwapItemScreen(AutoSwapModule var1, int var2) {
      this(var1, var2, null);
   }

   public AutoSwapItemScreen(AutoSwapModule var1, int var2, Screen var3) {
      super(Component.literal("Выбор предмета"));
      this.module = var1;
      this.slotIndex = var2;
      this.parent = var3;
   }

   private void refreshItems() {
      this.items.clear();

      for (int var1 = 0; var1 < 36; var1++) {
         ItemStack var2 = MinecraftAccessor.mc.player.getInventory().getItem(var1);
         if (!var2.isEmpty()) {
            this.items.add(var2);
         }
      }
   }

   private int cols() {
      return Math.min(7, Math.max(1, this.items.size()));
   }

   private int rows() {
      return this.items.isEmpty() ? 0 : (int)Math.ceil((double)this.items.size() / (double)this.cols());
   }

   private float gridW() {
      return (float)this.cols() * 20.0F + (float)(this.cols() - 1) * 4.0F;
   }

   private float gridH() {
      return (float)this.rows() * 20.0F + (float)Math.max(0, this.rows() - 1) * 4.0F;
   }

   private float panelW() {
      return Math.max(this.gridW(), 44.0F) + 10.0F;
   }

   private float panelH() {
      return 23.0F + (this.items.isEmpty() ? 20.0F : this.gridH()) + 6.0F + 14.0F + 5.0F;
   }

   private float panelX() {
      return ((float)this.width / this.scaleFix - this.panelW()) / 2.0F;
   }

   private float panelY() {
      return ((float)this.height / this.scaleFix - this.panelH()) / 2.0F;
   }

   private float gridX() {
      return this.panelX() + (this.panelW() - this.gridW()) / 2.0F;
   }

   private float gridY() {
      return this.panelY() + 5.0F + 14.0F + 4.0F;
   }

   private float cellX(int var1) {
      return this.gridX() + (float)(var1 % this.cols()) * 24.0F;
   }

   private float cellY(int var1) {
      return this.gridY() + (float)(var1 / this.cols()) * 24.0F;
   }

   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      this.scaleFix = 2.0F / (float)MinecraftAccessor.mc.getWindow().getGuiScale();
      this.refreshItems();
      super.extractRenderState(var1, var2, var3, var4);
   }

   public void renderOverlay(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      this.scaleFix = 2.0F / (float)MinecraftAccessor.mc.getWindow().getGuiScale();
      var2 = (int)((float)var2 / this.scaleFix);
      var3 = (int)((float)var3 / this.scaleFix);
      Render2D.beginOverlay();
      this.refreshItems();
      float var5 = this.panelX();
      float var6 = this.panelY();
      float var7 = this.panelW();
      float var8 = this.panelH();
      DrawUtils.Blur.blur(var5, var6, var7, var8, 1.0F, 8.0F, 0);
      DrawUtils.Shape.rect(var5, var6, var7, var8, ColorUtils.getColor(0, 0.7F), 8.0F);
      String var9 = "Слот " + (this.slotIndex + 1) + " — выберите предмет";
      float var10 = FontRegistry.sf_regular.getWidth(var9, 7.0F);
      FontRegistry.sf_regular
         .draw(var9, var5 + (var7 - var10) / 2.0F, var6 + 5.0F + 2.0F, 7.0F, ColorUtils.getColor(255, 1.0F));
      if (this.items.isEmpty()) {
         String var11 = "Инвентарь пуст";
         float var12 = FontRegistry.sf_regular.getWidth(var11, 7.0F);
         FontRegistry.sf_regular
            .draw(var11, var5 + (var7 - var12) / 2.0F, this.gridY() + 4.0F, 7.0F, ColorUtils.getColor(255, 1.0F));
      } else {
         ItemStack var23 = this.module.tripleSlotItems[this.slotIndex];

         for (int var25 = 0; var25 < this.items.size(); var25++) {
            ItemStack var13 = this.items.get(var25);
            float var14 = this.cellX(var25);
            float var15 = this.cellY(var25);
            boolean var16 = (float)var2 >= var14 && (float)var2 <= var14 + 20.0F && (float)var3 >= var15 && (float)var3 <= var15 + 20.0F;
            boolean var17 = var23 != null && ItemStack.isSameItemSameComponents(var13, var23);
            int var18 = var17
               ? ColorUtils.getColor(255, 255, 255, 0.15F)
               : (var16 ? ColorUtils.getColor(255, 255, 255, 0.12F) : ColorUtils.getColor(255, 255, 255, 0.05F));
            DrawUtils.Shape.rect(var14, var15, 20.0F, 20.0F, var18, 4.0F);
            if (var17 || var16) {
               DrawUtils.Shape.outline(
                  var14, var15, 20.0F, 20.0F, var17 ? 0.6F : 0.5F, ColorUtils.getColor(255, 255, 255, var17 ? 0.3F : 0.2F), 4.0F
               );
            }

            ItemRendererUtils.drawItemCenteredWithContext(var1, var13, (var14 + 10.0F) * this.scaleFix, (var15 + 10.0F) * this.scaleFix, 0.85F, 1.0F);
            if (var16) {
               String var19 = var13.getHoverName().getString();
               float var20 = FontRegistry.sf_bold.getWidth(var19, 7.0F);
               FontRegistry.sf_bold
                  .draw(var19, var5 + (var7 - var20) / 2.0F, this.gridY() + this.gridH() + 30.0F, 7.0F, ColorUtils.getColor(255, 1.0F));
            }
         }
      }

      float var24 = var5 + (var7 - 44.0F) / 2.0F;
      float var26 = this.gridY() + (this.items.isEmpty() ? 20.0F : this.gridH()) + 6.0F;
      boolean var27 = (float)var2 >= var24 && (float)var2 <= var24 + 44.0F && (float)var3 >= var26 && (float)var3 <= var26 + 14.0F;
      DrawUtils.Shape.rect(var24, var26, 44.0F, 14.0F, ColorUtils.getColor(255, 255, 255, var27 ? 0.12F : 0.06F), 4.0F);
      DrawUtils.Shape.outline(
         var24, var26, 44.0F, 14.0F, 0.6F, ColorUtils.getColor(255, 255, 255, var27 ? 0.3F : 0.1F), 4.0F
      );
      float var28 = FontRegistry.sf_regular.getWidth("Сброс", 6.0F);
      FontRegistry.sf_regular
         .draw("Сброс", var24 + (44.0F - var28) / 2.0F, var26 + 3.5F, 6.0F, ColorUtils.getColor(255, var27 ? 0.9F : 0.45F));
      Render2D.endOverlay();
      super.extractRenderState(var1, var2, var3, var4);
   }

   public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
      double var3 = var1.x() / (double)this.scaleFix;
      double var5 = var1.y() / (double)this.scaleFix;
      if (MouseButtonConverter.fromSdl(var1.button()) != 0) {
         return super.mouseClicked(var1, var2);
      } else {
         float var7 = this.panelX();
         float var8 = this.panelY();

         for (int var9 = 0; var9 < this.items.size(); var9++) {
            float var10 = this.cellX(var9);
            float var11 = this.cellY(var9);
            if (var3 >= (double)var10 && var3 <= (double)(var10 + 20.0F) && var5 >= (double)var11 && var5 <= (double)(var11 + 20.0F)) {
               this.module.tripleSlotItems[this.slotIndex] = this.items.get(var9).copy();
               this.onClose();
               return true;
            }
         }

         float var12 = var7 + (this.panelW() - 44.0F) / 2.0F;
         float var13 = this.gridY() + (this.items.isEmpty() ? 20.0F : this.gridH()) + 6.0F;
         if (var3 >= (double)var12 && var3 <= (double)(var12 + 44.0F) && var5 >= (double)var13 && var5 <= (double)(var13 + 14.0F)) {
            this.module.tripleSlotItems[this.slotIndex] = null;
            this.onClose();
            return true;
         } else {
            if (var3 < (double)var7 || var3 > (double)(var7 + this.panelW()) || var5 < (double)var8 || var5 > (double)(var8 + this.panelH())) {
               this.onClose();
            }

            return super.mouseClicked(var1, var2);
         }
      }
   }

   public void onClose() {
      MinecraftAccessor.mc.gui.setScreen(this.parent);
   }

   public boolean isPauseScreen() {
      return false;
   }
}

