package ru.white.mixin;

import ru.white.MoluchClient;
import ru.white.utils.MouseButtonConverter;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.Render2D;
import ru.white.utils.render.InventoryScreenOverlay;
import ru.white.utils.render.font.FontRegistry;
import ru.white.module.impl.utils.UnHookModule;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.module.impl.player.LockSlotModule;

@Environment(EnvType.CLIENT)
@Mixin({InventoryScreen.class})
public class InventoryScreenMixin implements InventoryScreenOverlay {

   @Unique
   private static final String LABEL = "Выкинуть всё";
   @Unique
   private static final float TEXT_SIZE = 6.5F;
   @Unique
   private static final float ROW_H = 13.0F;
   @Unique
   private static final float BTN_RADIUS = 5.0F;
   @Unique
   private static final float PANEL_RADIUS = 6.0F;
   @Unique
   private static final int BTN_OFFSET_X = 3;
   @Unique
   private static final int BTN_OFFSET_Y = -15;

   @Unique
   private float btnX;
   @Unique
   private float btnY;
   @Unique
   private float btnW;
   @Unique
   private float btnH;
   @Unique
   private boolean hovered = false;

   @Inject(method = {"extractRenderState"}, at = {@At("TAIL")})
   private void onRender(GuiGraphicsExtractor var1, int var2, int var3, float var4, CallbackInfo var5) {
      if (UnHookModule.unhooked) return;

      this.updateButton(var2, var3);
   }

   @Override
   public void renderClientOverlay(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      if (UnHookModule.unhooked) return;

      Minecraft var5 = Minecraft.getInstance();
      if (var5.player != null) {
         this.updateButton(var2, var3);
         float var6 = 2.0F / (float)var5.getWindow().getGuiScale();
         float x = this.btnX / var6;
         float y = this.btnY / var6;
         float w = this.btnW / var6;
         float h = this.btnH / var6;
         float px = x - 3.5F;
         float py = y - 3.0F;
         float pw = w + 7.0F;
         float ph = h + 6.0F;

         Render2D.beginOverlay();
         DrawUtils.Shape.glow(px, py, pw, ph - 0.5F, ColorUtils.getColor(0, 0.18F), 8.0F, 15.0F, 1.0F);
         DrawUtils.Blur.blur(px, py, pw, ph, 1.0F, PANEL_RADIUS, ColorUtils.multAlpha(ColorUtils.multDark(ColorUtils.background(), 0.6F), 1.0F));
         DrawUtils.Blur.glass(px, py, pw, ph, 0.32F, PANEL_RADIUS, 155.0F, 24.0F);
         DrawUtils.Shape.outline(px, py, pw, ph, 0.5F, ColorUtils.replAlpha(ColorUtils.client(), 0.4F), PANEL_RADIUS);
         DrawUtils.Shape.rect(
                 x, y, w, h,
                 this.hovered ? ColorUtils.replAlpha(ColorUtils.client(), 0.3F) : ColorUtils.getColor(255, 0.14F),
                 BTN_RADIUS
         );
         if (this.hovered) {
            DrawUtils.Shape.outline(x, y, w, h, 0.5F, ColorUtils.replAlpha(ColorUtils.client(), 1.0F), BTN_RADIUS);
         }

         FontRegistry.sf_regular.drawCentered(
                 LABEL,
                 x + w / 2.0F,
                 y + h / 2.0F - 3.2F,
                 TEXT_SIZE,
                 ColorUtils.getColor(255, this.hovered ? 0.95F : 0.75F)
         );
         Render2D.endOverlay();
      }
   }

   @Unique
   private void updateButton(int var1, int var2) {
      InventoryScreen var3 = (InventoryScreen)(Object)this;
      float var4 = 2.0F / (float)Minecraft.getInstance().getWindow().getGuiScale();
      this.btnX = ((HandledScreenAccessor)var3).getScreenX() + BTN_OFFSET_X;
      this.btnY = ((HandledScreenAccessor)var3).getScreenY() + BTN_OFFSET_Y;
      this.btnW = Math.max(40.0F, FontRegistry.sf_regular.getWidth(LABEL, TEXT_SIZE) * var4 + 14.0F);
      this.btnH = ROW_H;
      this.hovered = var1 >= this.btnX && var1 < this.btnX + this.btnW
              && var2 >= this.btnY && var2 < this.btnY + this.btnH;
   }

   @Inject(method = {"mouseReleased"}, at = {@At("HEAD")}, cancellable = true)
   private void onMouseClicked(MouseButtonEvent var1, CallbackInfoReturnable<Boolean> var2) {
      if (UnHookModule.unhooked) return;

      if (MouseButtonConverter.fromSdl(var1.button()) == 0) {
         if (this.hovered) {
            Minecraft var3 = Minecraft.getInstance();
            if (var3.player != null && var3.gameMode != null) {
               int var4 = var3.player.containerMenu.containerId;
               int var5 = var3.player.containerMenu.slots.size();
               LockSlotModule var6 = MoluchClient.get().moduleManager().get(LockSlotModule.class);

               for (int var7 = 0; var7 < var5; var7++) {
                  if (((Slot)var3.player.containerMenu.slots.get(var7)).hasItem()
                          && (var6 == null || !var6.isDropProtected(((Slot)var3.player.containerMenu.slots.get(var7)).getItem(), toInventorySlot(var7)))) {
                     var3.gameMode.handleContainerInput(var4, var7, 1, ContainerInput.THROW, var3.player);
                  }
               }

               var2.setReturnValue(true);
               var2.cancel();
            }
         }
      }
   }

   @Unique
   private static int toInventorySlot(int var0) {
      if (var0 >= 36 && var0 <= 44) {
         return var0 - 36;
      } else {
         return var0 >= 9 && var0 <= 35 ? var0 : -1;
      }
   }
}