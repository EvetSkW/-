package ru.white.inventorypreset;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.MouseButtonConverter;
import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EaseOutQuad;
import ru.white.utils.animation.EasingDirection;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.GlScissorStack;
import ru.white.utils.render.Render2D;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

@Environment(EnvType.CLIENT)
public final class PresetManagerScreen extends Screen implements MinecraftAccessor {
   private static final float PANEL_W = 400.0F;
   private static final float PANEL_H = 250.0F;
   private static final float LEFT_W = 160.0F;
   private static final float ROW_H = 18.0F;
   private static final float ROW_GAP = 3.0F;
   private static final float CELL = 19.0F;
   private static final float TEXT = 6.5F;
   private static final float SMALL = 6.0F;
   private final Screen parent;
   private final List<PresetManagerScreen.MoluchClient> rows = new ArrayList<>();
   private final Map<String, AnimationEasing> anims = new HashMap<>();
   private final Animator openAnim = new Animator();
   private String name = "";
   private boolean focused;
   private float scroll;
   private float scrollTarget;
   private float maxScroll;
   private float scaleFix = 1.0F;
   private float panelX;
   private float panelY;
   private float mouseX;
   private float mouseY;
   private InventoryPreset preview;

   public PresetManagerScreen(Screen var1) {
      super(Component.literal("Менеджер пресетов"));
      this.parent = var1;
   }

   private InventoryPresetManager manager() {
      return ru.white.MoluchClient.get().inventoryPresetManager();
   }

   protected void init() {
      this.openAnim.set(0.0);
      this.openAnim.run(1.0, 0.25, EasingFunctions.SINE_OUT);
   }

   public void removed() {
      mc.textInputManager().stopTextInput(this);
      super.removed();
   }

   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
   }

   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
   }

   public void renderOverlay(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      float var5 = 2.0F;
      float var6 = (float)mc.getWindow().getGuiScale();
      this.scaleFix = var5 / var6;
      float var7 = (float)mc.getWindow().getGuiScaledWidth() / this.scaleFix;
      float var8 = (float)mc.getWindow().getGuiScaledHeight() / this.scaleFix;
      this.mouseX = (float)var2 / this.scaleFix;
      this.mouseY = (float)var3 / this.scaleFix;
      this.openAnim.update();
      float var9 = this.openAnim.get();
      this.scroll = this.scroll + (this.scrollTarget - this.scroll) * 0.2F;
      this.panelX = var7 / 2.0F - 200.0F;
      this.panelY = var8 / 2.0F - 125.0F + (1.0F - var9) * 30.0F;
      Render2D.beginOverlay();
      DrawUtils.Shape.rect(0.0F, 0.0F, var7, var8, ColorUtils.getColor(0, 0.6F * var9));
      DrawUtils.Shape.glow(
         this.panelX, this.panelY, 400.0F, 249.5F, ColorUtils.getColor(0, 0.15F * var9), 8.0F, 15.0F, 1.0F
      );
      DrawUtils.Blur.blur(
         this.panelX,
         this.panelY,
         400.0F,
         250.0F,
         var9,
         8.0F,
         ColorUtils.multAlpha(ColorUtils.multDark(ColorUtils.background(), 0.6F), var9)
      );
      DrawUtils.Shape.outline(
         this.panelX, this.panelY, 400.0F, 250.0F, 0.5F, ColorUtils.replAlpha(ColorUtils.client(), var9 * 0.35F), 8.0F
      );
      FontHelper var10 = FontRegistry.sf_regular;
      DrawUtils.Shape.rect(
         this.panelX + 160.0F, this.panelY + 8.0F, 0.5F, 234.0F, ColorUtils.getColor(255, 0.05F * var9), 1.0F
      );
      FontRegistry.icon
         .draw("P", this.panelX + 10.0F, this.panelY + 12.5F, 7.0F, ColorUtils.multAlpha(ColorUtils.client(), var9));
      var10.draw("Пресеты инвентаря", this.panelX + 22.0F, this.panelY + 11.5F, 7.0F, ColorUtils.getColor(200, var9));
      var10.draw("Предпросмотр", this.panelX + 160.0F + 12.0F, this.panelY + 11.5F, 7.0F, ColorUtils.getColor(200, var9));
      float var11 = this.panelX + 10.0F;
      float var12 = 140.0F;
      float var13 = this.panelY + 28.0F;
      this.drawInput(var10, var11, var13, var12, var9);
      float var14 = var13 + 16.0F + 3.0F;
      boolean var15 = this.drawButton(var10, "Сохранить текущий", var11, var14, var12, var9, true);
      this.rows.clear();
      List var16 = this.manager().presets();
      float var17 = var14 + 16.0F + 6.0F;
      float var18 = this.panelY + 250.0F - 32.0F - var17;
      this.maxScroll = Math.max(0.0F, (float)var16.size() * 21.0F - var18);
      this.scrollTarget = RenderMathUtils.clamp(this.scrollTarget, 0.0F, this.maxScroll);
      GlScissorStack.enable(var11, var17, var12, var18, 2.0F);
      InventoryPreset var19 = null;
      float var20 = var17 - this.scroll;

      for (InventoryPreset var22 : (Iterable<InventoryPreset>)var16) {
         boolean var23 = var22.name().equalsIgnoreCase(this.manager().activeName());
         boolean var24 = inside(this.mouseX, this.mouseY, var11, var20, var12, 18.0F);
         if (var24) {
            var19 = var22;
         }

         float var25 = this.hoverAnim("row:" + var22.name(), var24);
         AnimationEasing var26 = this.anim("active:" + var22.name());
         var26.setDirection(var23 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
         float var27 = var26.getOutput();
         DrawUtils.Shape.rect(
            var11,
            var20,
            var12,
            18.0F,
            ColorUtils.overCol(
               ColorUtils.getColor(40, 0.15F * var9), ColorUtils.replAlpha(ColorUtils.client(), 0.25F * var9), var27
            ),
            5.0F
         );
         DrawUtils.Shape.outline(
            var11, var20, var12, 18.0F, 0.5F, ColorUtils.replAlpha(ColorUtils.client(), var9 * Math.max(var25, var27)), 5.0F
         );
         var10.drawFadingText(
            var22.name(), var11 + 6.0F, var20 + 5.5F, var12 - 26.0F, ColorUtils.getColor(255, var9 * (0.5F + 0.5F * Math.max(var25, var27))), 6.5F
         );
         boolean var28 = inside(this.mouseX, this.mouseY, var11 + var12 - 18.0F, var20, 18.0F, 18.0F);
         FontRegistry.icon
            .drawCentered(
               "Q",
               var11 + var12 - 9.0F,
               var20 + 7.0F,
               4.0F,
               var28 ? ColorUtils.getColor(235, 70, 70, var9) : ColorUtils.getColor(255, var9 * 0.35F)
            );
         this.rows.add(new PresetManagerScreen.MoluchClient(var22, var11, var20, var12, 18.0F));
         var20 += 21.0F;
      }

      GlScissorStack.disable();
      boolean var29 = this.manager().activePreset().isPresent();
      this.drawButton(var10, var29 ? "Отключить пресет" : "Пресет не выбран", var11, this.panelY + 250.0F - 26.0F, var12, var9, false);
      InventoryPreset var30 = var19 != null ? var19 : this.preview;
      if (var30 == null) {
         var30 = this.manager().activePreset().orElse(var16.isEmpty() ? null : (InventoryPreset)var16.get(0));
      }

      this.renderPreview(var1, var10, var30, var9, var2, var3);
      Render2D.endOverlay();
      this.updateTextInput();
   }

   private void updateTextInput() {
      if (this.focused) {
         mc.textInputManager().startTextInput(this);
      } else {
         mc.textInputManager().stopTextInput(this);
      }
   }

   private void drawInput(FontHelper var1, float var2, float var3, float var4, float var5) {
      float var6 = this.hoverAnim("input", inside(this.mouseX, this.mouseY, var2, var3, var4, 16.0F) || this.focused);
      AnimationEasing var7 = this.anim("input:focus");
      var7.setDirection(this.focused ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
      float var8 = var7.getOutput();
      DrawUtils.Shape.rect(
         var2,
         var3,
         var4,
         16.0F,
         ColorUtils.overCol(ColorUtils.getColor(40, 0.15F * var5), ColorUtils.getColor(25, 0.3F * var5), Math.max(var6, var8)),
         5.0F
      );
      DrawUtils.Shape.outline(
         var2, var3, var4, 16.0F, 0.5F, ColorUtils.replAlpha(ColorUtils.client(), var5 * var8), 5.0F
      );
      boolean var9 = this.name.isEmpty() && var8 < 0.99F;
      if (var9) {
         var1.draw("Название пресета", var2 + 6.0F, var3 + 4.5F + 4.0F * var8, 6.5F, ColorUtils.getColor(255, var5 * (1.0F - var8) * 0.35F));
      }

      if (!this.name.isEmpty()) {
         var1.drawFadingTextReverse(this.name, var2 + 6.0F, var3 + 4.5F, var4 - 14.0F, ColorUtils.getColor(255, var5 * 0.85F), 6.5F);
      }

      if (var8 > 0.01F && System.currentTimeMillis() / 450L % 2L == 0L) {
         DrawUtils.Shape.rect(
            var2 + 6.5F + var1.getWidth(this.name, 6.5F),
            var3 + 4.5F,
            0.6F,
            8.0F,
            ColorUtils.replAlpha(ColorUtils.client(), var5 * var8),
            0.3F
         );
      }
   }

   private boolean drawButton(FontHelper var1, String var2, float var3, float var4, float var5, float var6, boolean var7) {
      boolean var8 = inside(this.mouseX, this.mouseY, var3, var4, var5, 16.0F);
      float var9 = this.hoverAnim("btn:" + var2, var8);
      DrawUtils.Shape.glow(var3, var4, var5, 16.0F, ColorUtils.getColor(0, 0.06F * var6), 5.0F, 7.0F, 1.0F);
      DrawUtils.Shape.rect(
         var3,
         var4,
         var5,
         16.0F,
         ColorUtils.overCol(
            ColorUtils.getColor(40, 0.15F * var6), ColorUtils.replAlpha(ColorUtils.client(), (var7 ? 0.3F : 0.2F) * var6), var9
         ),
         5.0F
      );
      DrawUtils.Shape.outline(
         var3, var4, var5, 16.0F, 0.5F, ColorUtils.replAlpha(ColorUtils.client(), var6 * (var7 ? 0.4F + 0.6F * var9 : var9)), 5.0F
      );
      var1.drawCentered(var2, var3 + var5 / 2.0F, var4 + 4.5F, 6.5F, ColorUtils.getColor(255, var6 * (0.55F + 0.45F * var9)));
      return var8;
   }

   private void renderPreview(
      GuiGraphicsExtractor var1, FontHelper var2, InventoryPreset var3, float var4, int var5, int var6
   ) {
      float var7 = this.panelX + 160.0F + 12.0F;
      float var8 = this.panelY + 34.0F;
      if (var3 == null) {
         var2.draw("Сохранённых пресетов пока нет", var7, var8, 6.5F, ColorUtils.getColor(255, var4 * 0.35F));
      } else {
         var2.draw(var3.name(), var7, var8, 6.5F, ColorUtils.replAlpha(ColorUtils.client(), var4));
         float var9 = var7 + 26.0F;
         float var10 = var8 + 24.0F;
         ItemStack var11 = ItemStack.EMPTY;
         var2.draw("Броня", var7, var8 + 14.0F, 6.0F, ColorUtils.getColor(255, var4 * 0.35F));

         for (int var12 = 0; var12 < 4; var12++) {
            ItemStack var13 = var3.slot(36 + var12).toStack();
            if (this.drawCell(var1, var13, var7, var10 + (float)var12 * 19.0F, var4)) {
               var11 = var13;
            }
         }

         var2.draw("Оффхенд", var7, var10 + 76.0F + 4.0F, 6.0F, ColorUtils.getColor(255, var4 * 0.35F));
         ItemStack var16 = var3.slot(40).toStack();
         if (this.drawCell(var1, var16, var7, var10 + 76.0F + 15.0F, var4)) {
            var11 = var16;
         }

         var2.draw("Инвентарь", var9, var8 + 14.0F, 6.0F, ColorUtils.getColor(255, var4 * 0.35F));

         for (int var17 = 0; var17 < 3; var17++) {
            for (int var14 = 0; var14 < 9; var14++) {
               ItemStack var15 = var3.slot(9 + var17 * 9 + var14).toStack();
               if (this.drawCell(var1, var15, var9 + (float)var14 * 19.0F, var10 + (float)var17 * 19.0F, var4)) {
                  var11 = var15;
               }
            }
         }

         var2.draw("Хотбар", var9, var10 + 57.0F + 4.0F, 6.0F, ColorUtils.getColor(255, var4 * 0.35F));

         for (int var18 = 0; var18 < 9; var18++) {
            ItemStack var19 = var3.slot(var18).toStack();
            if (this.drawCell(var1, var19, var9 + (float)var18 * 19.0F, var10 + 57.0F + 15.0F, var4)) {
               var11 = var19;
            }
         }

         if (!var11.isEmpty()) {
            Render2D.endOverlay();
            var1.setTooltipForNextFrame(this.font, var11, var5, var6);
            Render2D.beginOverlay();
         }
      }
   }

   private boolean drawCell(GuiGraphicsExtractor var1, ItemStack var2, float var3, float var4, float var5) {
      boolean var6 = inside(this.mouseX, this.mouseY, var3, var4, 17.0F, 17.0F);
      DrawUtils.Shape.rect(var3, var4, 17.0F, 17.0F, ColorUtils.getColor(40, 0.15F * var5), 4.0F);
      if (var6) {
         DrawUtils.Shape.outline(
            var3, var4, 17.0F, 17.0F, 0.5F, ColorUtils.replAlpha(ColorUtils.client(), var5), 4.0F
         );
      }

      if (!var2.isEmpty()) {
         Matrix3x2fStack var7 = var1.pose();
         var7.pushMatrix();
         var7.translate((var3 + 8.5F) * this.scaleFix, (var4 + 8.5F) * this.scaleFix);
         var7.scale(this.scaleFix, this.scaleFix);
         var1.item(var2, -8, -8);
         var1.itemDecorations(this.font, var2, -8, -8);
         var7.popMatrix();
      }

      return var6 && !var2.isEmpty();
   }

   private AnimationEasing anim(String var1) {
      return this.anims.computeIfAbsent(var1, var0 -> new EaseOutQuad(300, 1.0));
   }

   private float hoverAnim(String var1, boolean var2) {
      AnimationEasing var3 = this.anim(var1 + ":hover");
      var3.setDirection(var2 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
      return var3.getOutput();
   }

   public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
      if (MouseButtonConverter.fromSdl(var1.button()) != 0) {
         return super.mouseClicked(var1, var2);
      } else {
         float var3 = (float)(var1.x() / (double)this.scaleFix);
         float var4 = (float)(var1.y() / (double)this.scaleFix);
         float var5 = this.panelX + 10.0F;
         float var6 = 140.0F;
         float var7 = this.panelY + 28.0F;
         this.focused = inside(var3, var4, var5, var7, var6, 16.0F);
         if (inside(var3, var4, var5, var7 + 16.0F + 3.0F, var6, 16.0F)) {
            this.saveCurrent();
            return true;
         } else {
            for (PresetManagerScreen.MoluchClient var9 : this.rows) {
               if (inside(var3, var4, var9.x + var9.w - 18.0F, var9.y, 18.0F, var9.h)) {
                  this.manager().delete(var9.preset);
                  if (this.preview == var9.preset) {
                     this.preview = null;
                  }

                  return true;
               }

               if (inside(var3, var4, var9.x, var9.y, var9.w - 18.0F, var9.h)) {
                  this.manager().activate(var9.preset);
                  this.minecraft.gui.setScreen(this.parent);
                  return true;
               }
            }

            if (inside(var3, var4, var5, this.panelY + 250.0F - 26.0F, var6, 16.0F) && this.manager().activePreset().isPresent()) {
               this.manager().deactivate();
               return true;
            } else {
               return true;
            }
         }
      }
   }

   private void saveCurrent() {
      InventoryPreset var1 = this.manager().saveCurrent(this.name);
      if (var1 != null) {
         this.preview = var1;
         this.name = "";
         this.focused = false;
      }
   }

   public boolean keyPressed(KeyEvent var1) {
      if (!this.focused) {
         if (var1.key() == 256) {
            this.minecraft.gui.setScreen(this.parent);
            return true;
         } else {
            return super.keyPressed(var1);
         }
      } else {
         if (var1.key() == 257) {
            this.saveCurrent();
         } else if (var1.key() == 259 && !this.name.isEmpty()) {
            this.name = this.name.substring(0, this.name.length() - 1);
         } else if (var1.key() == 256) {
            this.focused = false;
         }

         return true;
      }
   }

   public boolean charTyped(CharacterEvent var1) {
      if (this.focused && var1.isAllowedChatCharacter() && this.name.length() < 32) {
         this.name = this.name + var1.codepointAsString();
         return true;
      } else {
         return super.charTyped(var1);
      }
   }

   public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
      this.scrollTarget = RenderMathUtils.clamp((float)((double)this.scrollTarget - var7 * 24.0), 0.0F, this.maxScroll);
      return true;
   }

   public void onClose() {
      this.minecraft.gui.setScreen(this.parent);
   }

   public boolean isPauseScreen() {
      return false;
   }

   private static boolean inside(float var0, float var1, float var2, float var3, float var4, float var5) {
      return RenderMathUtils.isHovered(var0, var1, var2, var3, var4, var5);
   }

   @Environment(EnvType.CLIENT)
public final class MoluchClient  {
      final InventoryPreset preset;
      final float x;
      final float y;
      final float w;
      final float h;

      MoluchClient(InventoryPreset var1, float var2, float var3, float var4, float var5) {
         this.preset = var1;
         this.x = var2;
         this.y = var3;
         this.w = var4;
         this.h = var5;
      }
   }
}

