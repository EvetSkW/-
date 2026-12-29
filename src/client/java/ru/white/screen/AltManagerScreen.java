package ru.white.screen;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.alt.AltManager;
import ru.white.lang.LanguageManager;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.MouseButtonConverter;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.GlScissorStack;
import ru.white.utils.render.Render2D;
import ru.white.utils.render.ScreenBlur;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public class AltManagerScreen extends Screen implements MinecraftAccessor {
   private final Screen parent;
   private final Animator alpha = new Animator();
   private float scaleFix = 1.0F;
   private float mouseX;
   private float mouseY;
   private String inputText = "";
   private boolean inputFocused = false;
   private float scroll = 0.0F;
   private float scrollTarget = 0.0F;
   private boolean settingsOpen = false;
   private String randomBase = "";
   private boolean baseFocused = false;
   private final Animator addAnim = new Animator();
   private final Animator genAnim = new Animator();
   private final Animator inputAnim = new Animator();
   private final Animator gearAnim = new Animator();
   private final Animator settingsAnim = new Animator();
   private final Animator baseAnim = new Animator();
   private float gearX;
   private float gearY;
   private float gearW;
   private float gearH;
   private float sideX;
   private float sideY;
   private float sideW;
   private float sideH;
   private float baseX;
   private float baseY;
   private float baseW;
   private float baseH;
   private final Map<AccountData, AltManagerScreen.MoluchClient> rowAnims = new IdentityHashMap<>();
   private final Set<AccountData> removing = Collections.newSetFromMap(new IdentityHashMap<>());
   private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy HH:mm");
   private float panelX;
   private float panelY;
   private float panelW;
   private float panelH;
   private float inputX;
   private float inputY;
   private float inputW;
   private float inputH;
   private float addX;
   private float addY;
   private float addW;
   private float addH;
   private float genX;
   private float genY;
   private float genW;
   private float genH;
   private float listX;
   private float listY;
   private float listW;
   private float listH;
   private final List<float[]> rowRects = new ArrayList<>();
   private final List<float[]> delRects = new ArrayList<>();
   private final List<float[]> favRects = new ArrayList<>();
   private final List<AccountData> rowRefs = new ArrayList<>();
   private static final float ROW_H = 20.0F;
   private static final float ROW_GAP = 4.0F;

   public AltManagerScreen(Screen var1) {
      super(Component.literal("AltManager"));
      this.parent = var1;
   }

   protected void init() {
      this.alpha.set(0.0);
      this.alpha.run(1.0, 0.5, EasingFunctions.BACK_OUT);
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
      this.mouseX = (float)var2 / this.scaleFix;
      this.mouseY = (float)var3 / this.scaleFix;
      this.alpha.update();
      this.settingsAnim.update();
      int var7 = (int)((float)mc.getWindow().getGuiScaledWidth() / this.scaleFix);
      int var8 = (int)((float)mc.getWindow().getGuiScaledHeight() / this.scaleFix);
      if (var1 != null) {
         var1.pose().pushMatrix();
      }

      Render2D.beginOverlay();
      float var9 = this.alpha.get();
      float var10 = 0.07F;
      float var11 = ((float)var7 / 2.0F - (float)var2) * var10;
      float var12 = ((float)var8 / 2.0F - (float)var3) * var10;
      float var13 = 1.1F;
      float var14 = (float)var7 * var13;
      float var15 = (float)var8 * var13;
      float var16 = ((float)var7 - var14) / 2.0F + var11;
      float var17 = ((float)var8 - var15) / 2.0F + var12;
      DrawUtils.Texture.texture(
         Identifier.fromNamespaceAndPath("client", "textures/frame/menu.png"), var16, var17, var14, var15, ColorUtils.getColor(255, var9)
      );
      ScreenBlur.capture(2);
      DrawUtils.Blur.blur(0.0F, 0.0F, (float)var7, (float)var8, var9, ColorUtils.getColor(0, var9 * 0.2F));
      ScreenBlur.capture(4);
      FontHelper var18 = FontRegistry.sf_regular;
      this.panelW = 280.0F;
      this.panelH = 274.0F;
      this.panelX = (float)var7 / 2.0F - this.panelW / 2.0F;
      this.panelY = (float)var8 / 2.0F - this.panelH / 2.0F + 16.0F - 16.0F * var9;
      float var19 = 5.0F;
      float var20 = 20.0F;
      float var21 = 5.0F;
      this.addY = this.genY = this.panelY + this.panelH - var19 - var20;
      this.addH = this.genH = var20;
      this.addW = this.genW = (this.panelW - var19 * 2.0F - var21) / 2.0F;
      this.addX = this.panelX + var19;
      this.genX = this.addX + this.addW + var21;
      this.inputH = 20.0F;
      this.gearW = this.gearH = this.inputH;
      this.inputX = this.panelX + var19;
      this.inputW = this.panelW - var19 * 2.0F - this.gearW - 6.0F;
      this.inputY = this.addY - var21 - this.inputH;
      this.gearX = this.inputX + this.inputW + 6.0F;
      this.gearY = this.inputY;
      this.listX = this.panelX + var19;
      this.listY = this.panelY + var19;
      this.listW = this.panelW - var19 * 2.0F;
      this.listH = this.inputY - var21 - this.listY;
      this.renderSidePanel(var9, var18);
      DrawUtils.Blur.blur(
         this.panelX, this.panelY, this.panelW, this.panelH, var9, 5.0F, ColorUtils.getColor(20, var9 * 0.4F)
      );
      FontRegistry.sf_regular
         .drawCentered(
            "Чтобы выйти, нажмите ESC или кликните по пустому месту.",
            (float)(var7 / 2),
            this.panelY + this.panelH + 5.0F,
            9.0F,
            ColorUtils.getColor(255, var9 * 0.06F)
         );
      this.rowRects.clear();
      this.delRects.clear();
      this.favRects.clear();
      this.rowRefs.clear();
      List var22 = AltManager.get().getAccounts();
       List<AccountData> var23 = AltManager.get().getSorted();
      float var24 = (float)var23.size() * 24.0F;
      float var25 = Math.max(0.0F, var24 - this.listH);
      this.scrollTarget = RenderMathUtils.clamp(this.scrollTarget, 0.0F, var25);
      this.scroll = this.scroll + (this.scrollTarget - this.scroll) * 0.4F;
      this.rowAnims.keySet().retainAll(var22);
      GlScissorStack.enable(this.listX, this.listY, this.listW, this.listH, 2.0F);
      float var26 = 0.0F;
      String var27 = AltManager.get().currentName();
      ArrayList<AccountData> var28 = null;

      for (AccountData var30 : var23) {
         AltManagerScreen.MoluchClient var31 = this.rowAnims
            .computeIfAbsent(var30, var0 -> new AltManagerScreen.MoluchClient());
         boolean var32 = this.removing.contains(var30);
         var31.appear.run(var32 ? 0.0 : 1.0, var32 ? 0.22 : 0.35, EasingFunctions.QUAD_OUT, true);
         float var33 = RenderMathUtils.clamp(var31.appear.get(), 0.0F, 1.0F);
         float var34 = 24.0F * var33;
         if (!var31.hasOff) {
            var31.curOff = var26;
            var31.hasOff = true;
         } else {
            var31.curOff = var31.curOff + (var26 - var31.curOff) * 0.35F;
         }

         float var35 = this.listY - this.scroll + var31.curOff;
         if (DrawUtils.Texture.isUrlLoaded(var30.headUrl())) {
            var31.headFade.run(1.0, 0.3, EasingFunctions.QUAD_OUT, true);
         }

         boolean var36 = var35 + var34 >= this.listY && var35 <= this.listY + this.listH;
         boolean var37 = this.mouseY() >= this.listY && this.mouseY() <= this.listY + this.listH;
         float var38 = 16.0F;
         float var39 = 16.0F;
         float var40 = this.listX + this.listW - var38 - 4.0F;
         float var41 = var35 + (20.0F - var39) / 2.0F;
         float var42 = var40 - var38 - 4.0F;
         boolean var44 = !var32 && var36 && var37 && RenderMathUtils.isHovered(this.mouseX(), this.mouseY(), this.listX, var35, this.listW, 20.0F);
         boolean var45 = !var32 && var36 && var37 && RenderMathUtils.isHovered(this.mouseX(), this.mouseY(), var40, var41, var38, var39);
         boolean var46 = !var32 && var36 && var37 && RenderMathUtils.isHovered(this.mouseX(), this.mouseY(), var42, var41, var38, var39);
         boolean var47 = var30.name.equalsIgnoreCase(var27);
         var31.hover.run(var44 && !var45 && !var46 ? 1.0 : 0.0, 0.18, EasingFunctions.QUAD_OUT, true);
         var31.del.run(var45 ? 1.0 : 0.0, 0.18, EasingFunctions.QUAD_OUT, true);
         var31.favHover.run(var46 ? 1.0 : 0.0, 0.18, EasingFunctions.QUAD_OUT, true);
         var31.fav.run(var30.favorite ? 1.0 : 0.0, 0.25, EasingFunctions.QUAD_OUT, true);
         var31.active.run(var47 ? 1.0 : 0.0, 0.25, EasingFunctions.QUAD_OUT, true);
         var31.hover.update();
         var31.del.update();
         var31.favHover.update();
         var31.fav.update();
         var31.active.update();
         var31.appear.update();
         var31.headFade.update();
         float var48 = RenderMathUtils.clamp(var31.hover.get(), 0.0F, 1.0F);
         float var49 = RenderMathUtils.clamp(var31.del.get(), 0.0F, 1.0F);
         float var50 = RenderMathUtils.clamp(var31.favHover.get(), 0.0F, 1.0F);
         float var51 = RenderMathUtils.clamp(var31.fav.get(), 0.0F, 1.0F);
         float var52 = RenderMathUtils.clamp(var31.active.get(), 0.0F, 1.0F);
         float var53 = RenderMathUtils.clamp(var31.headFade.get(), 0.0F, 1.0F);
         if (var36) {
            float var54 = var9 * var33;
            float var55 = (1.0F - var33) * 10.0F;
            float var56 = this.listX + var55;
            float var57 = this.listW;
            var40 = var56 + var57 - var38 - 3.0F;
            int var58 = ColorUtils.getColor(255, var54 * (0.015F + 0.05F * var48 + 0.03F * var52));
            DrawUtils.Shape.rect(var56, var35, var57, 20.0F, var58, 4.0F);
            float var59 = 12.0F;
            float var60 = var56 + 5.0F;
            float var61 = var35 + (20.0F - var59) / 2.0F;
            DrawUtils.Shape.rect(var60, var61, var59, var59, ColorUtils.getColor(255, var54 * 0.06F), 3.0F);
            DrawUtils.Texture.url(
               var30.headUrl(), var60, var61, var59, var59, 1.0F, 3.0F, ColorUtils.getColor(255, var54 * var53)
            );
            float var62 = var60 + var59 + 4.0F;
            var18.draw(var30.name, var62, var35 + 5.0F, 8.0F, ColorUtils.getColor(255, var54 * (0.7F + 0.3F * var52)));
            FontRegistry.sf_regular
               .draw(
                  this.dateFormat.format(new Date(var30.created)),
                  var62 + 1.0F + var18.getWidth(var30.name, 8.0F),
                  var35 + 5.0F,
                  5.0F,
                  ColorUtils.getColor(255, var54 * (0.15F + 0.15F * var52))
               );
            var41 = var35 + (20.0F - var39) / 2.0F;
            var42 = var40 - var38 - 2.0F;
            DrawUtils.Shape.rect(
               var42, var41, var38, var39, ColorUtils.getColor(255, var54 * (0.015F + 0.025F * var50)), 3.0F
            );
            int var63 = ColorUtils.overCol(
               ColorUtils.getColor(255, 255, 255, var54 * (0.45F + 0.25F * var50)),
               ColorUtils.replAlpha(ColorUtils.getClientColor(1), var54),
               var51
            );
            FontRegistry.icon.drawCentered("o", var42 + var38 / 2.0F, var41 + var39 / 2.0F - 2.7F, 6.0F, var63);
            DrawUtils.Shape.rect(
               var40, var41, var38, var39, ColorUtils.getColor(255, var54 * (0.015F + 0.025F * var49)), 3.0F
            );
            FontRegistry.icon
               .drawCentered(
                  "W",
                  var40 + var38 / 2.0F + 0.15F,
                  var41 + 4.6F,
                  7.0F,
                  ColorUtils.overCol(
                     ColorUtils.getColor(255, 255, 255, var54 * 0.5F), ColorUtils.getColor(255, 125, 125, var54 * 0.9F), var49
                  )
               );
            if (!var32) {
               this.rowRects.add(new float[]{var56, var35, var57 - var38 * 2.0F - 16.0F, 20.0F});
               this.delRects.add(new float[]{var40, var41, var38, var39});
               this.favRects.add(new float[]{var42, var41, var38, var39});
               this.rowRefs.add(var30);
            }
         }

         if (var32 && var33 <= 0.01F) {
            if (var28 == null) {
                var28 = new ArrayList<>();
            }

            var28.add(var30);
         }

         var26 += var34;
      }

      if (var28 != null) {
         for (AccountData var66 : var28) {
            AltManager.get().remove(var66);
            this.rowAnims.remove(var66);
            this.removing.remove(var66);
         }
      }

      if (var23.isEmpty()) {
         var18.drawCentered(
            LanguageManager.pick("Пока нет аккаунтов", "Пока нет аккаунтов"),
            this.listX + this.listW / 2.0F,
            this.listY + this.listH / 2.0F - 4.0F,
            12.0F,
            ColorUtils.getColor(255, var9 * 0.15F)
         );
      }

      GlScissorStack.disable();
      this.inputAnim.run(this.inputFocused ? 1.0 : 0.0, 0.2, EasingFunctions.QUAD_OUT, true);
      this.inputAnim.update();
      float var65 = RenderMathUtils.clamp(this.inputAnim.get(), 0.0F, 1.0F);
      DrawUtils.Shape.rect(
         this.inputX, this.inputY, this.inputW, this.inputH, ColorUtils.getColor(255, var9 * (0.015F + 0.03F * var65)), 4.0F
      );
      boolean var67 = this.inputFocused && System.currentTimeMillis() / 450L % 2L == 0L;
      String var68 = this.inputText.isEmpty() && !this.inputFocused ? "Введите ник" : this.inputText + (var67 ? "_" : "");
      var18.draw(
         var68,
         this.inputX + 10.0F,
         this.inputY + 5.4F,
         7.0F,
         this.inputText.isEmpty() && !this.inputFocused ? ColorUtils.getColor(140, var9) : ColorUtils.getColor(185, var9)
      );
      this.gearAnim
         .run(
            !RenderMathUtils.isHovered(this.mouseX(), this.mouseY(), this.gearX, this.gearY, this.gearW, this.gearH) && !this.settingsOpen ? 0.0 : 1.0,
            0.18,
            EasingFunctions.QUAD_OUT,
            true
         );
      this.gearAnim.update();
      float var69 = RenderMathUtils.clamp(this.gearAnim.get(), 0.0F, 1.0F);
      DrawUtils.Shape.rect(
         this.gearX, this.gearY, this.gearW, this.gearH, ColorUtils.getColor(255, var9 * (0.015F + 0.04F * var69)), 4.0F
      );
      FontRegistry.icon
         .draw("l", this.gearX + 6.25F, this.gearY + 6.3F, 8.0F, ColorUtils.getColor(255, var9 * (0.35F + 0.3F * var69)));
      this.addAnim
         .run(
            RenderMathUtils.isHovered(this.mouseX(), this.mouseY(), this.addX, this.addY, this.addW, this.addH) ? 1.0 : 0.0,
            0.18,
            EasingFunctions.QUAD_OUT,
            true
         );
      this.genAnim
         .run(
            RenderMathUtils.isHovered(this.mouseX(), this.mouseY(), this.genX, this.genY, this.genW, this.genH) ? 1.0 : 0.0,
            0.18,
            EasingFunctions.QUAD_OUT,
            true
         );
      this.addAnim.update();
      this.genAnim.update();
      this.drawButton(
         this.addX,
         this.addY,
         this.addW,
         this.addH,
         LanguageManager.pick("Добавить аккаунт", "Добавить аккаунт"),
         var9,
         RenderMathUtils.clamp(this.addAnim.get(), 0.0F, 1.0F),
         false
      );
      this.drawButton(
         this.genX,
         this.genY,
         this.genW,
         this.genH,
         LanguageManager.pick("Случайный аккаунт", "Случайный аккаунт"),
         var9,
         RenderMathUtils.clamp(this.genAnim.get(), 0.0F, 1.0F),
         false
      );
      Render2D.endOverlay();
      if (var1 != null) {
         var1.pose().popMatrix();
      }
      this.updateTextInput();
   }

   private void updateTextInput() {
      if (this.inputFocused || this.baseFocused) {
         mc.textInputManager().startTextInput(this);
      } else {
         mc.textInputManager().stopTextInput(this);
      }
   }

   private void drawButton(float var1, float var2, float var3, float var4, String var5, float var6, float var7, boolean var8) {
      int var9 = var8
         ? ColorUtils.replAlpha(ColorUtils.getClientColor(1), var6 * (0.18F + 0.12F * var7))
         : ColorUtils.getColor(255, var6 * (0.015F + 0.03F * var7));
      DrawUtils.Shape.rect(var1, var2, var3, var4, var9, 4.0F);
      int var10 = ColorUtils.getColor(255, 255, 255, 1.0F);
      FontRegistry.sf_regular
         .drawCentered(var5, var1 + var3 / 2.0F, var2 + var4 / 2.0F - 4.75F, 7.0F, ColorUtils.getColor(175, var6));
   }

   private void renderSidePanel(float var1, FontHelper var2) {
      this.settingsAnim.run(this.settingsOpen ? 1.0 : 0.0, 0.25, EasingFunctions.SINE_OUT);
      float var3 = this.settingsAnim.get();
      float var4 = var1 * var3;
      this.sideW = 168.0F;
      this.sideH = 96.0F;
      this.sideY = this.inputY + this.inputH - this.sideH;
      float var5 = this.panelX + this.panelW - this.sideW + 24.0F;
      float var6 = this.panelX + this.panelW + 8.0F;
      this.sideX = var5 + (var6 - var5) - 8.0F + 8.0F * var4;
      DrawUtils.Blur.blur(
         this.sideX, this.sideY, this.sideW, this.sideH, var4, 6.0F, ColorUtils.getColor(20, var4 * 0.3F)
      );
      float var7 = 12.0F;
      var2.draw(
         LanguageManager.pick("Настройки рандома", "Random settings"),
         this.sideX + var7,
         this.sideY + 9.0F,
         8.0F,
         ColorUtils.getColor(185, var4)
      );
      var2.draw(
         LanguageManager.pick("Начальный ник", "Initial nickname"),
         this.sideX + var7,
         this.sideY + 26.0F,
         6.5F,
         ColorUtils.getColor(185, var4)
      );
      this.baseX = this.sideX + var7;
      this.baseY = this.sideY + 37.0F;
      this.baseW = this.sideW - var7 * 2.0F;
      this.baseH = 20.0F;
      this.baseAnim.run(this.baseFocused ? 1.0 : 0.0, 0.2, EasingFunctions.QUAD_OUT, true);
      this.baseAnim.update();
      float var8 = RenderMathUtils.clamp(this.baseAnim.get(), 0.0F, 1.0F);
      DrawUtils.Shape.rect(
         this.baseX, this.baseY, this.baseW, this.baseH, ColorUtils.getColor(255, var4 * (0.015F + 0.02F * var8)), 5.0F
      );
      boolean var9 = this.baseFocused && System.currentTimeMillis() / 450L % 2L == 0L;
      String var10 = this.randomBase.isEmpty() && !this.baseFocused
         ? LanguageManager.pick("напр. skuik", "e.g. skuik")
         : this.randomBase + (var9 ? "_" : "");
      var2.draw(
         var10,
         this.baseX + 8.0F,
         this.baseY + 6.0F,
         6.5F,
         this.randomBase.isEmpty() && !this.baseFocused ? ColorUtils.getColor(140, var4) : ColorUtils.getColor(185, var4)
      );
      var2.draw(
         LanguageManager.pick("+ 4-12 случайных символов", "+ 4-12 random chars"),
         this.sideX + var7,
         this.sideY + this.sideH - 16.0F,
         7.0F,
         ColorUtils.getColor(185, var4 * 0.5F)
      );
   }

   private float mouseX() {
      return this.mouseX;
   }

   private float mouseY() {
      return this.mouseY;
   }

   public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
      float var3 = (float)(var1.x() / (double)this.scaleFix);
      float var4 = (float)(var1.y() / (double)this.scaleFix);
      if (MouseButtonConverter.fromSdl(var1.button()) != 0) {
         return super.mouseClicked(var1, var2);
      } else {
         boolean var5 = this.settingsOpen && RenderMathUtils.isHovered(var3, var4, this.sideX, this.sideY, this.sideW, this.sideH);
         if (!RenderMathUtils.isHovered(var3, var4, this.panelX, this.panelY, this.panelW, this.panelH) && !var5) {
            mc.gui.setScreen(this.parent);
            return true;
         } else if (var5) {
            if (RenderMathUtils.isHovered(var3, var4, this.baseX, this.baseY, this.baseW, this.baseH)) {
               this.baseFocused = true;
               this.inputFocused = false;
            } else {
               this.baseFocused = false;
            }

            return true;
         } else if (RenderMathUtils.isHovered(var3, var4, this.gearX, this.gearY, this.gearW, this.gearH)) {
            this.settingsOpen = !this.settingsOpen;
            this.baseFocused = this.settingsOpen;
            this.inputFocused = false;
            return true;
         } else if (RenderMathUtils.isHovered(var3, var4, this.inputX, this.inputY, this.inputW, this.inputH)) {
            this.inputFocused = true;
            this.baseFocused = false;
            return true;
         } else {
            this.inputFocused = false;
            if (RenderMathUtils.isHovered(var3, var4, this.addX, this.addY, this.addW, this.addH)) {
               this.tryAdd();
               return true;
            } else if (RenderMathUtils.isHovered(var3, var4, this.genX, this.genY, this.genW, this.genH)) {
               this.inputText = AltManager.get().randomName(this.randomBase);
               this.inputFocused = true;
               this.baseFocused = false;
               return true;
            } else {
               for (int var6 = 0; var6 < this.favRects.size(); var6++) {
                  float[] var7 = this.favRects.get(var6);
                  if (RenderMathUtils.isHovered(var3, var4, var7[0], var7[1], var7[2], var7[3])) {
                     AltManager.get().toggleFavorite(this.rowRefs.get(var6));
                     return true;
                  }
               }

               for (int var8 = 0; var8 < this.delRects.size(); var8++) {
                  float[] var10 = this.delRects.get(var8);
                  if (RenderMathUtils.isHovered(var3, var4, var10[0], var10[1], var10[2], var10[3])) {
                     this.removing.add(this.rowRefs.get(var8));
                     return true;
                  }
               }

               for (int var9 = 0; var9 < this.rowRects.size(); var9++) {
                  float[] var11 = this.rowRects.get(var9);
                  if (RenderMathUtils.isHovered(var3, var4, var11[0], var11[1], var11[2], var11[3])) {
                     AltManager.get().login(this.rowRefs.get(var9));
                     return true;
                  }
               }

               return super.mouseClicked(var1, var2);
            }
         }
      }
   }

   private void tryAdd() {
      AccountData var1 = AltManager.get().add(this.inputText);
      if (var1 != null) {
         this.inputText = "";
         this.scrollTarget = Float.MAX_VALUE;
      }
   }

   public boolean keyPressed(KeyEvent var1) {
      int var2 = var1.key();
      if (!this.baseFocused) {
         if (this.inputFocused) {
            if (var2 == 257) {
               this.tryAdd();
            } else if (var2 == 256) {
               this.inputFocused = false;
            } else if (var2 == 259 && !this.inputText.isEmpty()) {
               this.inputText = this.inputText.substring(0, this.inputText.length() - 1);
            }

            return true;
         } else if (var2 == 256) {
            if (this.settingsOpen) {
               this.settingsOpen = false;
               return true;
            } else {
               mc.gui.setScreen(this.parent);
               return true;
            }
         } else {
            return super.keyPressed(var1);
         }
      } else {
         if (var2 == 257 || var2 == 256) {
            this.baseFocused = false;
         } else if (var2 == 259 && !this.randomBase.isEmpty()) {
            this.randomBase = this.randomBase.substring(0, this.randomBase.length() - 1);
         }

         return true;
      }
   }

   public boolean charTyped(CharacterEvent var1) {
      if (this.baseFocused && var1.isAllowedChatCharacter() && this.randomBase.length() < 12) {
         String var5 = var1.codepointAsString();

         for (int var6 = 0; var6 < var5.length(); var6++) {
            char var7 = var5.charAt(var6);
            if (Character.isLetterOrDigit(var7) || var7 == '_') {
               this.randomBase = this.randomBase + var7;
            }
         }

         return true;
      } else if (this.inputFocused && var1.isAllowedChatCharacter() && this.inputText.length() < 16) {
         String var2 = var1.codepointAsString();

         for (int var3 = 0; var3 < var2.length(); var3++) {
            char var4 = var2.charAt(var3);
            if (Character.isLetterOrDigit(var4) || var4 == '_') {
               this.inputText = this.inputText + var4;
            }
         }

         return true;
      } else {
         return super.charTyped(var1);
      }
   }

   public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
      this.scrollTarget -= (float)var7 * 22.0F;
      return true;
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   @Environment(EnvType.CLIENT)
   static final class MoluchClient {
      final Animator hover = new Animator();
      final Animator del = new Animator();
      final Animator active = new Animator();
      final Animator appear = new Animator();
      final Animator headFade = new Animator();
      final Animator fav = new Animator();
      final Animator favHover = new Animator();
      float curOff;
      boolean hasOff;

      MoluchClient() {
         this.appear.set(0.0);
         this.headFade.set(0.0);
      }
   }
}

