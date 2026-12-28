package ru.white.screen;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.lang.LanguageManager;
import ru.white.module.api.settings.GridSetting;
import ru.white.module.impl.render.CrosshairModule;
import ru.white.screen.editor.Rect;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.font.FontRegistry;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class CrosshairEditor implements GuiEditor, MinecraftAccessor {
   private static final CrosshairEditor INSTANCE = new CrosshairEditor();
   private final UiWidgetState widgets = new UiWidgetState();
   private final ModuleSettingsPanel panel = new ModuleSettingsPanel();
   private final ClickButton saveButton = new ClickButton("Выйти и сохранить", true);
   private final ClickButton clearButton = new ClickButton("Очистить", false);
   private final ClickButton resetButton = new ClickButton("Сбросить", false);
   private final Animator visibility = new Animator();
   private boolean active;
   private boolean mirrorX = true;
   private boolean mirrorY = true;
   private int paintMode = -1;
   private float canvasX;
   private float canvasY;
   private float canvasSize;
   private float cell;
   private Rect mirrorXBounds = Rect.EMPTY;
   private Rect mirrorYBounds = Rect.EMPTY;

   private CrosshairEditor() {
   }

   public static CrosshairEditor getInstance() {
      return INSTANCE;
   }

   @Override
   public boolean isActive() {
      return this.active;
   }

   public void open() {
      if (!this.active) {
         this.active = true;
         this.paintMode = -1;
         this.panel.reset();
         this.panel.unplace();
         this.visibility.set(0.0);
         this.visibility.run(1.0, 0.24F, EasingFunctions.EXPO_OUT);
      }
   }

   @Override
   public void saveAndExit() {
      if (this.active) {
         if (MoluchClient.get() != null && MoluchClient.get().configManager() != null) {
            MoluchClient.get().configManager().autoSave();
         }

         this.deactivate();
      }
   }

   @Override
   public void closeFromMenuRemoval() {
      this.saveAndExit();
   }

   private void deactivate() {
      this.active = false;
      this.paintMode = -1;
      this.panel.releaseDrag();
      this.panel.closePickers();
   }

   @Override
   public void render(float var1, float var2, float var3, float var4, float var5) {
      if (this.active) {
         CrosshairModule var6 = CrosshairModule.getInstance();
         if (var6 != null && var6.isDrawing()) {
            this.widgets.setMouse(var3, var4);
            this.layout(var1, var2);
            this.saveButton.update(var3, var4);
            this.clearButton.update(var3, var4);
            this.resetButton.update(var3, var4);
            this.panel.layout(var6, "Cross Hair", var1 - 168.0F - 16.0F, 14.0F, var1, var2, this.widgets);
            this.visibility.update();
            float var7 = this.visibility.get() * var5;
            DrawUtils.Shape.rect(0.0F, 0.0F, var1, var2, ColorUtils.getColor(0, 0.55F * var7));
            MoluchClient.get().render2D().flushAll();
            FontRegistry.sf_regular
               .drawCentered(
                  LanguageManager.tr("Редактор прицела"), var1 / 2.0F, 16.0F, 8.0F, ColorUtils.getColor(240, var7)
               );
            FontRegistry.sf_regular
               .drawCentered(
                  LanguageManager.tr("ЛКМ — рисовать")
                     + "   •   "
                     + LanguageManager.tr("ПКМ — стирать")
                     + "   •   "
                     + LanguageManager.tr("Esc — выйти"),
                  var1 / 2.0F,
                  29.0F,
                  6.0F,
                  ColorUtils.getColor(255, var7 * 0.45F)
               );
            this.drawCanvas(var6.grid, var7);
            this.widgets
               .drawToggleRow(this.mirrorXBounds, LanguageManager.tr("Зеркало по X"), this.mirrorX, "crosshair:mirrorx", var7);
            this.widgets
               .drawToggleRow(this.mirrorYBounds, LanguageManager.tr("Зеркало по Y"), this.mirrorY, "crosshair:mirrory", var7);
            this.widgets.drawButton(this.clearButton, var7);
            this.widgets.drawButton(this.resetButton, var7);
            this.widgets.drawButton(this.saveButton, var7);
            this.panel.draw(this.widgets, var7);
         } else {
            this.saveAndExit();
         }
      }
   }

   private void layout(float var1, float var2) {
      float var3 = Math.max(200.0F, var1 - 168.0F - 40.0F);
      this.canvasSize = RenderMathUtils.clamp(Math.min(var3 * 0.75F, var2 - 150.0F), 110.0F, 340.0F);
      this.canvasX = var3 / 2.0F - this.canvasSize / 2.0F;
      this.canvasY = 50.0F;
      this.cell = this.canvasSize / 21.0F;
      float var4 = this.canvasY + this.canvasSize + 8.0F;
      float var5 = this.canvasSize / 2.0F - 3.0F;
      this.mirrorXBounds = new Rect(this.canvasX, var4, var5, 13.0F);
      this.mirrorYBounds = new Rect(this.canvasX + this.canvasSize / 2.0F + 3.0F, var4, var5, 13.0F);
      float var6 = 18.0F;
      float var7 = 120.0F;
      float var8 = 88.0F;
      float var9 = var2 - 30.0F;
      this.saveButton.set(this.canvasX + this.canvasSize / 2.0F - var7 / 2.0F, var9, var7, var6);
      this.clearButton.set(this.canvasX + this.canvasSize / 2.0F - var8 - 4.0F, var9 - 24.0F, var8, var6);
      this.resetButton.set(this.canvasX + this.canvasSize / 2.0F + 4.0F, var9 - 24.0F, var8, var6);
   }

   private void drawCanvas(GridSetting var1, float var2) {
      DrawUtils.Shape.glow(
         this.canvasX, this.canvasY, this.canvasSize, this.canvasSize, ColorUtils.getColor(0, 0.2F * var2), 4.0F, 12.0F, 1.0F
      );
      DrawUtils.Shape.rect(
         this.canvasX, this.canvasY, this.canvasSize, this.canvasSize, ColorUtils.getColor(18, 0.85F * var2), 4.0F
      );
      int var3 = var1.center();
      int var4 = ColorUtils.replAlpha(ColorUtils.client(), var2);
      int var5 = ColorUtils.getColor(255, 0.07F * var2);
      int var6 = ColorUtils.getColor(255, 0.18F * var2);

      for (int var7 = 1; var7 < 21; var7++) {
         float var8 = (float)var7 * this.cell;
         boolean var9 = var7 == var3 || var7 == var3 + 1;
         int var10 = var9 ? var6 : var5;
         DrawUtils.Shape.rect(this.canvasX + var8, this.canvasY, 0.5F, this.canvasSize, var10);
         DrawUtils.Shape.rect(this.canvasX, this.canvasY + var8, this.canvasSize, 0.5F, var10);
      }

      for (int var14 = 0; var14 < 21; var14++) {
         for (int var16 = 0; var16 < 21; var16++) {
            if (var1.get(var16, var14)) {
               int var18 = CrosshairModule.getInstance() != null
                  ? CrosshairModule.getInstance().resolvePixelColor(var16, var14, var2)
                  : ColorUtils.replAlpha(ColorUtils.client(), var2);
               DrawUtils.Shape.rect(
                  this.canvasX + (float)var16 * this.cell + 0.5F,
                  this.canvasY + (float)var14 * this.cell + 0.5F,
                  this.cell - 1.0F,
                  this.cell - 1.0F,
                  var18,
                  1.0F
               );
            }
         }
      }

      int var15 = this.cellAt(this.widgets.mouseX(), this.canvasX);
      int var17 = this.cellAt(this.widgets.mouseY(), this.canvasY);
      if (var1.inBounds(var15, var17)) {
         int var19 = CrosshairModule.getInstance() != null
            ? CrosshairModule.getInstance().resolvePixelColor(var15, var17, var2 * 0.4F)
            : ColorUtils.replAlpha(ColorUtils.client(), var2 * 0.35F);

         for (int[] var13 : this.mirrored(var15, var17)) {
            DrawUtils.Shape.rect(
               this.canvasX + (float)var13[0] * this.cell + 0.5F,
               this.canvasY + (float)var13[1] * this.cell + 0.5F,
               this.cell - 1.0F,
               this.cell - 1.0F,
               var19,
               1.0F
            );
         }
      }

      DrawUtils.Shape.outline(
         this.canvasX, this.canvasY, this.canvasSize, this.canvasSize, 0.5F, ColorUtils.replAlpha(ColorUtils.client(), var2 * 0.35F), 4.0F
      );
   }

   private int cellAt(float var1, float var2) {
      return this.cell <= 0.0F ? -1 : (int)Math.floor((double)((var1 - var2) / this.cell));
   }

   private boolean overCanvas(float var1, float var2) {
      return var1 >= this.canvasX && var2 >= this.canvasY && var1 < this.canvasX + this.canvasSize && var2 < this.canvasY + this.canvasSize;
   }

   private int[][] mirrored(int var1, int var2) {
      byte var3 = 20;
      if (this.mirrorX && this.mirrorY) {
         return new int[][]{{var1, var2}, {var3 - var1, var2}, {var1, var3 - var2}, {var3 - var1, var3 - var2}};
      } else if (this.mirrorX) {
         return new int[][]{{var1, var2}, {var3 - var1, var2}};
      } else {
         return this.mirrorY ? new int[][]{{var1, var2}, {var1, var3 - var2}} : new int[][]{{var1, var2}};
      }
   }

   private void paint(float var1, float var2) {
      if (this.paintMode >= 0 && this.overCanvas(var1, var2)) {
         CrosshairModule var3 = CrosshairModule.getInstance();
         if (var3 != null) {
            int var4 = this.cellAt(var1, this.canvasX);
            int var5 = this.cellAt(var2, this.canvasY);
            if (var3.grid.inBounds(var4, var5)) {
               for (int[] var9 : this.mirrored(var4, var5)) {
                  var3.grid.put(var9[0], var9[1], this.paintMode == 1);
               }
            }
         }
      }
   }

   @Override
   public boolean mouseClicked(float var1, float var2, int var3) {
      if (!this.active) {
         return false;
      } else if ((var3 == 0 || var3 == 1) && this.panel.handleClick(var1, var2, var3)) {
         return true;
      } else if (this.overCanvas(var1, var2)) {
         this.paintMode = var3 == 1 ? 0 : 1;
         this.paint(var1, var2);
         return true;
      } else if (var3 != 0) {
         return true;
      } else {
         CrosshairModule var4 = CrosshairModule.getInstance();
         if (this.mirrorXBounds.contains(var1, var2)) {
            this.mirrorX = !this.mirrorX;
         } else if (this.mirrorYBounds.contains(var1, var2)) {
            this.mirrorY = !this.mirrorY;
         } else if (this.saveButton.contains(var1, var2)) {
            this.saveButton.press();
            this.saveAndExit();
         } else if (var4 != null && this.clearButton.contains(var1, var2)) {
            this.clearButton.press();
            var4.grid.clear();
         } else if (var4 != null && this.resetButton.contains(var1, var2)) {
            this.resetButton.press();
            var4.grid.reset();
         }

         return true;
      }
   }

   @Override
   public boolean mouseReleased(int var1) {
      if (!this.active) {
         return false;
      } else {
         this.paintMode = -1;
         if (var1 == 0) {
            this.panel.releaseDrag();
         }

         return true;
      }
   }

   @Override
   public boolean mouseScrolled(float var1, float var2, double var3) {
      if (!this.active) {
         return false;
      } else {
         this.panel.handleScroll(var1, var2, var3);
         return true;
      }
   }

   @Override
   public void rawMouseButton(float var1, float var2, int var3, boolean var4) {
      if (this.active) {
         if (!var4) {
            this.paintMode = -1;
            if (var3 == 0) {
               this.panel.releaseDrag();
            }
         } else {
            if (this.overCanvas(var1, var2)) {
               this.paintMode = var3 == 1 ? 0 : 1;
               this.paint(var1, var2);
            }
         }
      }
   }

   @Override
   public void rawMouseMoved(float var1, float var2) {
      if (this.active) {
         if (!this.panel.rawMouseMoved(var1, var2)) {
            this.paint(var1, var2);
         }
      }
   }
}

