package ru.white.screen;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import ru.white.alt.AltManager;
import ru.white.lang.LanguageManager;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.MainMenuShaderRenderer;
import ru.white.utils.render.Render2D;
import ru.white.utils.render.font.FontRegistry;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

public class MainMenuScreen extends Screen implements MinecraftAccessor {
   private static final Identifier BG_IMAGE = Identifier.of("client", "textures/frame/menu.png");
   private static final Identifier LOGO_ICON = Identifier.of("client", "textures/icons/logo.png");
   private static final Identifier PATTERN_ICON = Identifier.of("client", "textures/icons/pattern.png");
   private static final Identifier SINGLEPLAYER_ICON = Identifier.of("client", "textures/icons/singleplayer.png");
   private static final Identifier ACCOUNTS_ICON = Identifier.of("client", "textures/icons/accounts.png");
   private static final Identifier SETTINGS_ICON = Identifier.of("client", "textures/icons/settings.png");
   private static final Identifier EXIT_ICON = Identifier.of("client", "textures/icons/exit.png");
   private static final Identifier CHEVRON_ICON = Identifier.of("client", "textures/icons/chevron.png");
   private static final Identifier TELEGRAM_ICON = Identifier.of("client", "textures/icons/telegram.png");

   private final Animator alpha = new Animator();
   private final Animator introAnim = new Animator();
   private final List<MenuBtn> buttons = new ArrayList<>();
   private MenuBtn multiplayerBtn, singleplayerBtn, accountsBtn, settingsBtn, exitBtn;

   private float tgX, tgY, tgSize = 16.0F;
   private final Animator tgHover = new Animator();
   private float scaleFix = 1.0F;
   private double lastMouseX, lastMouseY;

   private final MainMenuShaderRenderer menuShader = new MainMenuShaderRenderer();

   public MainMenuScreen() { super(Text.literal("MainMenuScreen")); }

   @Override
   protected void init() {
      alpha.set(0);
      alpha.run(1.0, 0.40, EasingFunctions.CUBIC_OUT);
      introAnim.set(0);
      introAnim.run(1.0, 0.55, EasingFunctions.CUBIC_OUT);
      AltManager.get().bootstrap();
      buildButtons();
   }

   private void buildButtons() {
      buttons.clear();
      multiplayerBtn = new MenuBtn(MenuBtn.TYPE_MULTIPLAYER,
              LanguageManager.pick("Онлайн игра", "Multiplayer"),
              LanguageManager.pick("Подключайтесь к серверам и играйте вместе с другими.", "Join servers and play with others."),
              null, PATTERN_ICON,
              () -> mc.setScreen(new MultiplayerScreen(this)));
      singleplayerBtn = new MenuBtn(MenuBtn.TYPE_GLASS,
              LanguageManager.pick("Одиночная игра", "Singleplayer"), null,
              SINGLEPLAYER_ICON, null,
              () -> mc.setScreen(new SelectWorldScreen(this)));
      accountsBtn = new MenuBtn(MenuBtn.TYPE_ACCOUNTS,
              LanguageManager.pick("Ваши аккаунты", "Accounts"), null,
              ACCOUNTS_ICON, null,
              () -> mc.setScreen(new AltManagerScreen(this)));
      settingsBtn = new MenuBtn(MenuBtn.TYPE_GLASS_CHEVRON,
              LanguageManager.pick("Настройки игры", "Settings"), null,
              SETTINGS_ICON, CHEVRON_ICON,
              () -> mc.setScreen(new OptionsScreen(this, mc.options)));
      exitBtn = new MenuBtn(MenuBtn.TYPE_GLASS_CHEVRON,
              LanguageManager.pick("Выйти из игры", "Exit"), null,
              EXIT_ICON, CHEVRON_ICON,
              () -> mc.scheduleStop());

      buttons.add(multiplayerBtn);
      buttons.add(singleplayerBtn);
      buttons.add(accountsBtn);
      buttons.add(settingsBtn);
      buttons.add(exitBtn);
   }

   @Override
   public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {}

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      float mx = (float) (mouseX / scaleFix);
      float my = (float) (mouseY / scaleFix);
      lastMouseX = mx;
      lastMouseY = my;
      alpha.update();
      introAnim.update();
      tgHover.update();
      renderMenu(context);
   }

   private void renderMenu(DrawContext context) {
      float targetScale = 2.0F;
      float currentScale = (float) mc.getWindow().getScaleFactor();
      scaleFix = targetScale / currentScale;
      int sw = (int) (mc.getWindow().getScaledWidth() / scaleFix);
      int sh = (int) (mc.getWindow().getScaledHeight() / scaleFix);

      if (context != null) context.getMatrices().pushMatrix();
      Render2D.beginOverlay();
      float a = alpha.get();
      float intro = (float) introAnim.get();
      float slideX = (1.0F - intro) * -22.0F;

      // 1. Шейдер на фоне
      menuShader.draw(a, (float) lastMouseX, (float) lastMouseY);

      // 2. Затемнённый PNG поверх
      drawCoverBackground(sw, sh, a * 0.4F);

      // 3. Левый градиент
      int[] leftGradient = new int[]{
              ColorUtils.getColor(12, 14, 18, (int) (165 * a)),
              ColorUtils.getColor(12, 14, 18, (int) (140 * a)),
              ColorUtils.getColor(12, 14, 18, 0),
              ColorUtils.getColor(12, 14, 18, 0)
      };
      DrawUtils.Shape.gradientRect(0, 0, 320.0F, sh, leftGradient, 0.0F);

      float requiredHeight = 336.0F;
      float uiScale = Math.min(1.0F, (sh - 20.0F) / requiredHeight);
      if (uiScale < 0.58F) uiScale = 0.58F;

      float contentX = 42.0F * uiScale + slideX;
      float btnW = 246.0F * uiScale;
      float blockHeight = 316.0F * uiScale;
      float startY = Math.max(14.0F * uiScale, (sh - blockHeight) / 2.0F - 6.0F * uiScale);

      // 4. Логотип
      float logoSize = 20.0F * uiScale;
      float logoY = startY;
      DrawUtils.Shape.rect(contentX - 4.0F * uiScale, logoY - 4.0F * uiScale, 28.0F * uiScale, 28.0F * uiScale,
              ColorUtils.getColor(59, 130, 246, (int) (35 * a)), 14.0F * uiScale);
      DrawUtils.Texture.texture(LOGO_ICON, contentX, logoY, logoSize, logoSize,
              ColorUtils.getColor(59, 130, 246, (int) (255 * a)));

      // 5. Хлебные крошки
      float breadcrumbY = startY + 36.0F * uiScale;
      FontRegistry.sf_regular.draw("SkuikDLC  /  " + LanguageManager.pick("Главная", "Home"),
              contentX, breadcrumbY, 8.5F * uiScale,
              ColorUtils.getColor(156, 163, 175, (int) (200 * a)));

      // 6. Заголовок
      String username = (mc.getSession() != null && !mc.getSession().getUsername().isEmpty())
              ? mc.getSession().getUsername() : "user";
      float titleY = startY + 54.0F * uiScale;
      FontRegistry.sf_bold.draw(LanguageManager.pick("Рады видеть тебя,", "Welcome back,"),
              contentX, titleY, 19.0F * uiScale, ColorUtils.getColor(255, 255, 255, (int) (255 * a)));
      FontRegistry.sf_bold.draw(username + ".", contentX, titleY + 22.0F * uiScale, 19.0F * uiScale,
              ColorUtils.getColor(255, 255, 255, (int) (255 * a)));

      // 7. Подзаголовок
      float subtitleY = startY + 102.0F * uiScale;
      FontRegistry.sf_regular.draw(
              LanguageManager.pick("Всё готово - выбирай режим и начинай играть.",
                      "Everything is ready - choose a mode and start playing."),
              contentX, subtitleY, 8.8F * uiScale,
              ColorUtils.getColor(156, 163, 175, (int) (200 * a)));

      // 8. Кнопки
      float curY = startY + 124.0F * uiScale;
      float btnGap = 6.0F * uiScale;
      for (MenuBtn btn : buttons) {
         btn.update(lastMouseX, lastMouseY);
         btn.draw(contentX, curY, btnW, uiScale, a);
         curY += btn.getHeight(uiScale) + btnGap;
      }

      // 9. Telegram
      tgSize = 12.0F * uiScale;
      tgX = contentX;
      tgY = Math.min(sh - 16.0F * uiScale - tgSize, curY + 6.0F * uiScale);
      boolean tgHovered = RenderMathUtils.isHovered((float) lastMouseX, (float) lastMouseY,
              tgX - 4.0F * uiScale, tgY - 4.0F * uiScale, tgSize + 8.0F * uiScale, tgSize + 8.0F * uiScale);
      tgHover.run(tgHovered ? 1.0 : 0.0, 0.18, EasingFunctions.QUAD_OUT);
      int tgAlpha = (int) ((170 + tgHover.get() * 85) * a);
      DrawUtils.Texture.texture(TELEGRAM_ICON, tgX, tgY, tgSize, tgSize, ColorUtils.getColor(255, 255, 255, tgAlpha));

      Render2D.endOverlay();
      if (context != null) context.getMatrices().popMatrix();
   }

   private void drawCoverBackground(int sw, int sh, float a) {
      float tw = 1920.0F, th = 1080.0F;
      float u0 = 0.0F, v0 = 0.0F, u1 = 1.0F, v1 = 1.0F;
      if (sw / (float) sh > tw / th) {
         float vh = (tw / (sw / (float) sh)) / th;
         v0 = (1.0F - vh) / 2.0F; v1 = v0 + vh;
      } else {
         float vw = (th / (sh / (float) sw)) / tw;
         u0 = (1.0F - vw) / 2.0F; u1 = u0 + vw;
      }
      DrawUtils.Texture.texture(BG_IMAGE, 0, 0, sw, sh, u0, v0, u1, v1,
              ColorUtils.getColor(255, 255, 255, (int) (255 * a)), 0.0F, 0.0F);
   }

   @Override
   public boolean mouseClicked(Click click, boolean doubled) {
      float mx = (float) (click.x() / scaleFix);
      float my = (float) (click.y() / scaleFix);
      if (click.button() == 0) {
         if (RenderMathUtils.isHovered(mx, my, tgX - 4, tgY - 4, tgSize + 8, tgSize + 8)) {
            Util.getOperatingSystem().open(URI.create("https://t.me/vectra_client"));
            return true;
         }
         for (MenuBtn btn : buttons) {
            if (btn.isHovered()) { btn.action.run(); return true; }
         }
      }
      return super.mouseClicked(click, doubled);
   }

   @Override
   public void removed() {
      menuShader.close();
      super.removed();
   }

   @Override public boolean shouldPause() { return false; }
   @Override public boolean shouldCloseOnEsc() { return false; }

   private static class MenuBtn {
      static final int TYPE_MULTIPLAYER = 0;
      static final int TYPE_GLASS = 1;
      static final int TYPE_ACCOUNTS = 2;
      static final int TYPE_GLASS_CHEVRON = 3;

      final int type;
      final String title, subtitle;
      final Identifier leftIcon, rightIcon;
      final Runnable action;
      final Animator hoverAnim = new Animator();
      boolean hovered;
      float lastX, lastY, lastW, lastH;

      MenuBtn(int type, String title, String subtitle, Identifier leftIcon, Identifier rightIcon, Runnable action) {
         this.type = type; this.title = title; this.subtitle = subtitle;
         this.leftIcon = leftIcon; this.rightIcon = rightIcon; this.action = action;
         hoverAnim.set(0);
      }

      float getHeight(float s) { return (type == TYPE_MULTIPLAYER ? 42.0F : 27.0F) * s; }
      boolean isHovered() { return hovered; }

      void update(double mx, double my) {
         hovered = RenderMathUtils.isHovered((float) mx, (float) my, lastX, lastY, lastW, lastH);
         hoverAnim.update();
         hoverAnim.run(hovered ? 1.0 : 0.0, 0.18, EasingFunctions.QUAD_OUT);
      }

      void draw(float x, float y, float w, float s, float a) {
         float h = getHeight(s);
         float hp = (float) hoverAnim.get();
         float drawX = x + hp * 2.0F * s;
         lastX = drawX; lastY = y; lastW = w; lastH = h;

         if (type == TYPE_MULTIPLAYER) {
            float rad = 8.5F * s;
            int bgBlue = ColorUtils.getColor(37 + (int) (15 * hp), 99 + (int) (20 * hp), 235, (int) (255 * a));
            DrawUtils.Shape.rect(drawX, y, w, h, bgBlue, rad);
            DrawUtils.Shape.outline(drawX, y, w, h, 1.0F,
                    ColorUtils.getColor(255, 255, 255, (int) ((45 + hp * 30) * a)), rad);
            if (rightIcon != null) {
               float patSize = 36.0F * s;
               float patX = drawX + w - patSize - 4.0F * s;
               float patY = y + (h - patSize) / 2.0F;
               DrawUtils.Texture.texture(rightIcon, patX, patY, patSize, patSize,
                       ColorUtils.getColor(255, 255, 255, (int) ((65 + hp * 35) * a)));
            }
            FontRegistry.sf_bold.draw(title, drawX + 12.0F * s, y + 7.5F * s, 10.0F * s,
                    ColorUtils.getColor(255, 255, 255, (int) (255 * a)));
            FontRegistry.sf_regular.draw("Подключайтесь к серверам и играйте",
                    drawX + 12.0F * s, y + 20.5F * s, 7.2F * s,
                    ColorUtils.getColor(219, 234, 254, (int) (230 * a)));
            FontRegistry.sf_regular.draw("вместе с другими.",
                    drawX + 12.0F * s, y + 29.5F * s, 7.2F * s,
                    ColorUtils.getColor(219, 234, 254, (int) (230 * a)));
         } else {
            float rad = 6.5F * s;
            int r = 20 + (int) (12 * hp), g = 24 + (int) (14 * hp), b = 33 + (int) (18 * hp);
            DrawUtils.Shape.rect(drawX, y, w, h, ColorUtils.getColor(r, g, b, (int) ((170 + hp * 40) * a)), rad);
            DrawUtils.Shape.outline(drawX, y, w, h, 1.0F,
                    ColorUtils.getColor(255, 255, 255, (int) ((14 + hp * 18) * a)), rad);

            float textLeft = drawX + 12.0F * s;
            if (leftIcon != null) {
               float icSize = 11.5F * s;
               DrawUtils.Texture.texture(leftIcon, drawX + 10.0F * s, y + (h - icSize) / 2.0F, icSize, icSize,
                       ColorUtils.getColor(200, 210, 225, (int) ((210 + hp * 45) * a)));
               textLeft = drawX + 28.0F * s;
            }
            FontRegistry.sf_regular.draw(title, textLeft, y + (h - 8.5F * s) / 2.0F, 8.8F * s,
                    ColorUtils.getColor(240, 244, 250, (int) ((235 + hp * 20) * a)));

            if (type == TYPE_ACCOUNTS) {
               float dotR = 2.5F * s;
               float dotX = drawX + w - 14.0F * s;
               float dotY = y + h / 2.0F;
               DrawUtils.Shape.rect(dotX - 4.0F * s, dotY - 4.0F * s, 8.0F * s, 8.0F * s,
                       ColorUtils.getColor(239, 68, 68, (int) (40 * a)), 4.0F * s);
               DrawUtils.Shape.rect(dotX - dotR, dotY - dotR, dotR * 2.0F, dotR * 2.0F,
                       ColorUtils.getColor(239, 68, 68, (int) (255 * a)), dotR);
            }

            if (rightIcon != null) {
               float chevSize = 7.5F * s;
               DrawUtils.Texture.texture(rightIcon, drawX + w - chevSize - 12.0F * s,
                       y + (h - chevSize) / 2.0F, chevSize, chevSize,
                       ColorUtils.getColor(156, 163, 175, (int) ((150 + hp * 80) * a)));
            }
         }
      }
   }
}