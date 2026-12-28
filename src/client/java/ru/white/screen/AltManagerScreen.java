package ru.white.screen;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;
import ru.white.alt.Account;
import ru.white.alt.AltManager;
import ru.white.lang.LanguageManager;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.GlScissorStack;
import ru.white.utils.render.Render2D;
import ru.white.utils.render.font.FontRegistry;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AltManagerScreen extends Screen implements MinecraftAccessor {
   private final Screen parent;
   private static final Identifier BG_IMAGE = Identifier.of("client", "textures/frame/menu.png");
   private static final Identifier LOGO_ICON = Identifier.of("client", "textures/icons/logo.png");
   private static final Identifier SEARCH_ICON = Identifier.of("client", "textures/icons/search.png");
   private static final Identifier DICE_ICON = Identifier.of("client", "textures/icons/dice.png");
   private static final Identifier PLUS_ICON = Identifier.of("client", "textures/icons/plus.png");
   private static final Identifier DELETE_ICON = Identifier.of("client", "textures/icons/delete.png");
   private static final Identifier RENAME_ICON = Identifier.of("client", "textures/icons/rename.png");
   private static final Identifier TELEGRAM_ICON = Identifier.of("client", "textures/icons/telegram.png");

   private final Animator alpha = new Animator();
   private final Animator introAnim = new Animator();
   private float scaleFix = 1.0F;
   private double lastMouseX, lastMouseY;

   private String searchText = "";
   private boolean searchFocused = false;
   private float scroll = 0, scrollTarget = 0, maxScroll = 0.0F;

   private final Animator genHover = new Animator();
   private final Animator addHover = new Animator();
   private final Animator backHover = new Animator();
   private final Animator tgHover = new Animator();
   private final Map<String, Animator> itemHovers = new HashMap<>();

   private float contentX = 42.0F, contentW = 246.0F;
   private float backBtnX, backBtnY, backBtnW, backBtnH;
   private float searchBoxX, searchBoxY, searchBoxW, searchBoxH;
   private float genBtnX, genBtnY, genBtnW, genBtnH;
   private float addBtnX, addBtnY, addBtnW, addBtnH;
   private float activeCardX, activeCardY, activeCardW, activeCardH;
   private float renameIconX, renameIconY, renameIconSize = 14.0F;
   private float diceIconX, diceIconY, diceIconSize = 14.0F;
   private float accountListY, accountListH;
   private float tgX, tgY, tgSize = 16.0F;

   private static class AccountItem {
      final Account account;
      float x, y, w, h, delX, delY, delSize;
      AccountItem(Account a) { this.account = a; }
   }
   private final List<AccountItem> visibleItems = new ArrayList<>();

   public AltManagerScreen(Screen parent) {
      super(Text.literal("AltManagerScreen"));
      this.parent = parent;
   }

   @Override
   protected void init() {
      alpha.set(0); alpha.run(1.0, 0.40, EasingFunctions.CUBIC_OUT);
      introAnim.set(0); introAnim.run(1.0, 0.55, EasingFunctions.CUBIC_OUT);
      AltManager.get().bootstrap();
      if (AltManager.get().getAccounts().isEmpty()) AltManager.get().load();
      if (AltManager.get().getAccounts().isEmpty()) {
         String current = mc.getSession() != null ? mc.getSession().getUsername() : "Player";
         AltManager.get().add(current);
      }
   }

   @Override
   public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {}

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      lastMouseX = mouseX / scaleFix;
      lastMouseY = mouseY / scaleFix;
      alpha.update(); introAnim.update();
      genHover.update(); addHover.update(); backHover.update(); tgHover.update();

      if (maxScroll > 0.0F) {
         scrollTarget = RenderMathUtils.clamp(scrollTarget, 0.0F, maxScroll);
         scroll += (scrollTarget - scroll) * 0.25F;
         scroll = RenderMathUtils.clamp(scroll, 0.0F, maxScroll);
      } else { scroll = 0; }
      renderAltManager(context);
   }

   private void renderAltManager(DrawContext context) {
      float targetScale = 2.0F;
      scaleFix = targetScale / (float) mc.getWindow().getScaleFactor();
      int sw = (int) (mc.getWindow().getScaledWidth() / scaleFix);
      int sh = (int) (mc.getWindow().getScaledHeight() / scaleFix);
      if (context != null) context.getMatrices().pushMatrix();
      Render2D.beginOverlay();
      float a = alpha.get();
      float intro = (float) introAnim.get();
      float slideX = (1.0F - intro) * -22.0F;

      drawCoverBackground(sw, sh, a * 0.4F);

      int[] leftGradient = new int[]{
              ColorUtils.getColor(12, 14, 18, (int) (165 * a)),
              ColorUtils.getColor(12, 14, 18, (int) (140 * a)),
              ColorUtils.getColor(12, 14, 18, 0),
              ColorUtils.getColor(12, 14, 18, 0)
      };
      DrawUtils.Shape.gradientRect(0, 0, 320.0F, sh, leftGradient, 0.0F);

      float requiredHeight = 368.0F;
      float uiScale = Math.min(1.0F, (sh - 20.0F) / requiredHeight);
      if (uiScale < 0.58F) uiScale = 0.58F;
      contentX = 42.0F * uiScale + slideX;
      contentW = 246.0F * uiScale;
      float blockHeight = 356.0F * uiScale;
      float startY = Math.max(14.0F * uiScale, (sh - blockHeight) / 2.0F - 6.0F * uiScale);

      // Логотип
      float logoSize = 20.0F * uiScale, logoY = startY;
      DrawUtils.Shape.rect(contentX - 4.0F * uiScale, logoY - 4.0F * uiScale, 28.0F * uiScale, 28.0F * uiScale,
              ColorUtils.getColor(59, 130, 246, (int) (35 * a)), 14.0F * uiScale);
      DrawUtils.Texture.texture(LOGO_ICON, contentX, logoY, logoSize, logoSize,
              ColorUtils.getColor(59, 130, 246, (int) (255 * a)));

      // Навигация
      float navY = startY + 36.0F * uiScale;
      backBtnX = contentX; backBtnY = navY - 2.0F * uiScale;
      backBtnW = 160.0F * uiScale; backBtnH = 14.0F * uiScale;
      boolean backHov = RenderMathUtils.isHovered((float) lastMouseX, (float) lastMouseY, backBtnX, backBtnY, backBtnW, backBtnH);
      backHover.run(backHov ? 1.0 : 0.0, 0.18, EasingFunctions.QUAD_OUT);
      FontRegistry.sf_regular.draw("<  SkuikDLC  /  " + LanguageManager.pick("Главная", "Home") + "  /  " + LanguageManager.pick("Аккаунты", "Accounts"),
              contentX, navY, 8.5F * uiScale,
              ColorUtils.getColor(142 + (int) (backHover.get() * 60), 149 + (int) (backHover.get() * 60),
                      165 + (int) (backHover.get() * 60), (int) (240 * a)));

      // Заголовок
      float titleY = startY + 54.0F * uiScale;
      FontRegistry.sf_bold.draw(LanguageManager.pick("Управление аккаунтами.", "Account Management."),
              contentX, titleY, 19.0F * uiScale, ColorUtils.getColor(255, 255, 255, (int) (255 * a)));

      // Подзаголовок
      float subtitleY = startY + 78.0F * uiScale;
      FontRegistry.sf_regular.draw(LanguageManager.pick("Создавайте и выбирайте игровые профили", "Create and select game profiles"),
              contentX, subtitleY, 8.8F * uiScale, ColorUtils.getColor(156, 163, 175, (int) (200 * a)));

      // Поиск
      searchBoxX = contentX; searchBoxY = startY + 95.0F * uiScale;
      searchBoxW = contentW; searchBoxH = 26.0F * uiScale;
      int searchBg = searchFocused ? ColorUtils.getColor(26, 30, 42, (int) (205 * a))
              : ColorUtils.getColor(20, 24, 33, (int) (170 * a));
      DrawUtils.Shape.rect(searchBoxX, searchBoxY, searchBoxW, searchBoxH, searchBg, 6.5F * uiScale);
      DrawUtils.Shape.outline(searchBoxX, searchBoxY, searchBoxW, searchBoxH, 1.0F,
              searchFocused ? ColorUtils.getColor(59, 130, 246, (int) (200 * a))
                      : ColorUtils.getColor(255, 255, 255, (int) (16 * a)), 6.5F * uiScale);
      DrawUtils.Texture.texture(SEARCH_ICON, searchBoxX + 9.0F * uiScale, searchBoxY + 8.0F * uiScale,
              10.0F * uiScale, 10.0F * uiScale, ColorUtils.getColor(156, 163, 175, (int) (200 * a)));
      if (searchText.isEmpty() && !searchFocused) {
         FontRegistry.sf_regular.draw(LanguageManager.pick("Введите имя аккаунта, для создания", "Enter account name to create"),
                 searchBoxX + 24.0F * uiScale, searchBoxY + 8.0F * uiScale, 8.5F * uiScale,
                 ColorUtils.getColor(140, 145, 155, (int) (180 * a)));
      } else {
         String cursor = (searchFocused && (System.currentTimeMillis() % 1000L < 500L)) ? "_" : "";
         FontRegistry.sf_regular.draw(searchText + cursor,
                 searchBoxX + 24.0F * uiScale, searchBoxY + 8.0F * uiScale, 8.5F * uiScale,
                 ColorUtils.getColor(255, 255, 255, (int) (255 * a)));
      }

      // Секция "Ваши аккаунты"
      float labelY = startY + 128.0F * uiScale;
      FontRegistry.sf_regular.draw(LanguageManager.pick("Ваши аккаунты", "Your accounts"),
              contentX, labelY, 7.8F * uiScale, ColorUtils.getColor(156, 163, 175, (int) (180 * a)));

      // Список
      float listY = startY + 140.0F * uiScale;
      float bottomLimit = sh - 26.0F * uiScale;
      float maxAllowedListH = Math.max(50.0F * uiScale, bottomLimit - 76.0F * uiScale - listY);
      float listH = Math.min(135.0F * uiScale, maxAllowedListH);
      accountListY = listY; accountListH = listH;
      renderAccountList(contentX, listY, contentW, listH, uiScale, a);

      // Активная карточка
      activeCardW = contentW; activeCardH = 38.0F * uiScale;
      activeCardX = contentX; activeCardY = listY + listH + 5.0F * uiScale;
      renderActiveAccountCard(activeCardX, activeCardY, activeCardW, activeCardH, uiScale, a);

      // Кнопки
      float actionH = 24.0F * uiScale;
      float actionY = activeCardY + activeCardH + 5.0F * uiScale;
      float btnGap = 6.0F * uiScale;
      float actionW = (contentW - btnGap) / 2.0F;
      genBtnX = contentX; genBtnY = actionY; genBtnW = actionW; genBtnH = actionH;
      addBtnX = contentX + actionW + btnGap; addBtnY = actionY; addBtnW = actionW; addBtnH = actionH;

      boolean gHov = RenderMathUtils.isHovered((float) lastMouseX, (float) lastMouseY, genBtnX, genBtnY, genBtnW, genBtnH);
      boolean aHov = RenderMathUtils.isHovered((float) lastMouseX, (float) lastMouseY, addBtnX, addBtnY, addBtnW, addBtnH);
      genHover.run(gHov ? 1.0 : 0.0, 0.18, EasingFunctions.QUAD_OUT);
      addHover.run(aHov ? 1.0 : 0.0, 0.18, EasingFunctions.QUAD_OUT);

      float ghp = (float) genHover.get();
      DrawUtils.Shape.rect(genBtnX + ghp * 2.0F * uiScale, genBtnY, genBtnW, genBtnH,
              ColorUtils.getColor(20 + (int) (12 * ghp), 24 + (int) (14 * ghp), 33 + (int) (18 * ghp), (int) ((170 + ghp * 40) * a)), 6.0F * uiScale);
      DrawUtils.Shape.outline(genBtnX + ghp * 2.0F * uiScale, genBtnY, genBtnW, genBtnH, 1.0F,
              ColorUtils.getColor(255, 255, 255, (int) ((16 + ghp * 20) * a)), 6.0F * uiScale);
      DrawUtils.Texture.texture(DICE_ICON, genBtnX + ghp * 2.0F * uiScale + 7.0F * uiScale, genBtnY + 7.2F * uiScale,
              9.5F * uiScale, 9.5F * uiScale, ColorUtils.getColor(255, 255, 255, (int) (240 * a)));
      FontRegistry.sf_regular.draw(LanguageManager.pick("Сгенерировать", "Generate"),
              genBtnX + ghp * 2.0F * uiScale + 21.0F * uiScale, genBtnY + 7.5F * uiScale, 7.5F * uiScale,
              ColorUtils.getColor(255, 255, 255, (int) (245 * a)));

      float ahp = (float) addHover.get();
      DrawUtils.Shape.rect(addBtnX + ahp * 2.0F * uiScale, addBtnY, addBtnW, addBtnH,
              ColorUtils.getColor(20 + (int) (12 * ahp), 24 + (int) (14 * ahp), 33 + (int) (18 * ahp), (int) ((170 + ahp * 40) * a)), 6.0F * uiScale);
      DrawUtils.Shape.outline(addBtnX + ahp * 2.0F * uiScale, addBtnY, addBtnW, addBtnH, 1.0F,
              ColorUtils.getColor(255, 255, 255, (int) ((16 + ahp * 20) * a)), 6.0F * uiScale);
      DrawUtils.Texture.texture(PLUS_ICON, addBtnX + ahp * 2.0F * uiScale + 9.0F * uiScale, addBtnY + 7.2F * uiScale,
              9.5F * uiScale, 9.5F * uiScale, ColorUtils.getColor(255, 255, 255, (int) (240 * a)));
      FontRegistry.sf_regular.draw(LanguageManager.pick("Создать аккаунт", "Create account"),
              addBtnX + ahp * 2.0F * uiScale + 23.0F * uiScale, addBtnY + 7.5F * uiScale, 7.5F * uiScale,
              ColorUtils.getColor(255, 255, 255, (int) (245 * a)));

      // Telegram
      tgSize = 12.0F * uiScale;
      tgX = contentX;
      tgY = Math.min(sh - 16.0F * uiScale - tgSize, actionY + actionH + 6.0F * uiScale);
      boolean tgHovered = RenderMathUtils.isHovered((float) lastMouseX, (float) lastMouseY,
              tgX - 4.0F * uiScale, tgY - 4.0F * uiScale, tgSize + 8.0F * uiScale, tgSize + 8.0F * uiScale);
      tgHover.run(tgHovered ? 1.0 : 0.0, 0.18, EasingFunctions.QUAD_OUT);
      DrawUtils.Texture.texture(TELEGRAM_ICON, tgX, tgY, tgSize, tgSize,
              ColorUtils.getColor(255, 255, 255, (int) ((170 + tgHover.get() * 85) * a)));

      Render2D.endOverlay();
      if (context != null) context.getMatrices().popMatrix();
   }

   private void renderAccountList(float x, float y, float w, float h, float s, float a) {
      String activeName = (mc.getSession() != null && !mc.getSession().getUsername().isEmpty())
              ? mc.getSession().getUsername()
              : (AltManager.get().getActiveName() != null ? AltManager.get().getActiveName() : "");
      List<Account> all = AltManager.get().getAccounts();
      visibleItems.clear();
      for (Account acc : all) {
         if (!searchText.isEmpty() && !acc.name.toLowerCase().contains(searchText.toLowerCase())) continue;
         visibleItems.add(new AccountItem(acc));
      }

      float itemH = 23.0F * s, itemGap = 4.0F * s;
      float totalH = visibleItems.isEmpty() ? 0.0F : (visibleItems.size() * (itemH + itemGap) - itemGap);
      maxScroll = Math.max(0.0F, totalH - h + 4.0F * s);
      scrollTarget = RenderMathUtils.clamp(scrollTarget, 0.0F, maxScroll);
      scroll = RenderMathUtils.clamp(scroll, 0.0F, maxScroll);
      boolean needScissor = totalH > h;

      if (needScissor) GlScissorStack.enable(x - 4.0F * s, y, w + 8.0F * s, h, 2.0F);
      try {
         float curY = y - scroll;
         for (AccountItem item : visibleItems) {
            boolean isActive = item.account.name.equalsIgnoreCase(activeName);
            item.x = x; item.y = curY; item.w = w; item.h = itemH;
            item.delSize = 9.5F * s;
            item.delX = x + w - 18.0F * s;
            item.delY = curY + (itemH - item.delSize) / 2.0F;

            boolean hov = RenderMathUtils.isHovered((float) lastMouseX, (float) lastMouseY, item.x, item.y, item.w, item.h);
            Animator hovAnim = itemHovers.computeIfAbsent(item.account.name, k -> new Animator());
            hovAnim.update();
            hovAnim.run(hov ? 1.0 : 0.0, 0.18, EasingFunctions.QUAD_OUT);
            float hp = (float) hovAnim.get();
            float drawX = item.x + hp * 2.0F * s;
            float rad = 5.5F * s;

            if (isActive) {
               DrawUtils.Shape.rect(drawX, item.y, item.w, item.h,
                       ColorUtils.getColor(59, 130, 246, (int) (255 * a)), rad);
               DrawUtils.Shape.outline(drawX, item.y, item.w, item.h, 1.0F,
                       ColorUtils.getColor(255, 255, 255, (int) (40 * a)), rad);
            } else {
               int r = 20 + (int) (12 * hp), g = 24 + (int) (14 * hp), b = 33 + (int) (18 * hp);
               DrawUtils.Shape.rect(drawX, item.y, item.w, item.h,
                       ColorUtils.getColor(r, g, b, (int) ((160 + hp * 40) * a)), rad);
               DrawUtils.Shape.outline(drawX, item.y, item.w, item.h, 1.0F,
                       ColorUtils.getColor(255, 255, 255, (int) ((14 + hp * 16) * a)), rad);
            }

            // Аватар
            float avSize = 15.0F * s;
            float avX = drawX + 4.0F * s;
            float avY = item.y + (itemH - avSize) / 2.0F;
            DrawUtils.Texture.url(item.account.headUrl(), avX, avY, avSize, avSize, 1.0F, 3.0F * s,
                    ColorUtils.getColor(255, 255, 255, (int) (255 * a)));

            // Ник
            FontRegistry.sf_regular.draw(item.account.name, avX + avSize + 6.0F * s,
                    item.y + (itemH - 8.5F * s) / 2.0F, 8.8F * s,
                    ColorUtils.getColor(255, 255, 255, (int) (255 * a)));

            // Удаление
            if (!isActive && hp > 0.1F) {
               DrawUtils.Texture.texture(DELETE_ICON, item.delX, item.delY, item.delSize, item.delSize,
                       ColorUtils.getColor(239, 68, 68, (int) (220 * hp * a)));
            }
            curY += itemH + itemGap;
         }
      } finally {
         if (needScissor) GlScissorStack.disable();
      }
   }

   private void renderActiveAccountCard(float x, float y, float w, float h, float s, float a) {
      String activeName = (mc.getSession() != null && !mc.getSession().getUsername().isEmpty())
              ? mc.getSession().getUsername()
              : (AltManager.get().getActiveName() != null ? AltManager.get().getActiveName() : "user");

      DrawUtils.Shape.rect(x, y, w, h, ColorUtils.getColor(59, 130, 246, (int) (255 * a)), 8.0F * s);
      DrawUtils.Shape.outline(x, y, w, h, 1.0F, ColorUtils.getColor(255, 255, 255, (int) (40 * a)), 8.0F * s);

      float avSize = 24.0F * s, avX = x + 7.0F * s, avY = y + (h - avSize) / 2.0F;
      String headUrl = "https://minotar.net/helm/" + activeName + "/64.png";
      DrawUtils.Texture.url(headUrl, avX, avY, avSize, avSize, 1.0F, 4.0F * s,
              ColorUtils.getColor(255, 255, 255, (int) (255 * a)));

      float tx = avX + avSize + 7.0F * s;
      FontRegistry.sf_regular.draw(LanguageManager.pick("Выбранный аккаунт", "Selected account"),
              tx, y + 8.0F * s, 7.2F * s, ColorUtils.getColor(219, 234, 254, (int) (230 * a)));
      FontRegistry.sf_bold.draw(activeName, tx, y + 19.0F * s, 10.5F * s,
              ColorUtils.getColor(255, 255, 255, (int) (255 * a)));

      renameIconSize = 10.0F * s; diceIconSize = 10.0F * s;
      renameIconX = x + w - 30.0F * s; renameIconY = y + (h - renameIconSize) / 2.0F;
      diceIconX = x + w - 15.0F * s; diceIconY = y + (h - diceIconSize) / 2.0F;

      boolean renHov = RenderMathUtils.isHovered((float) lastMouseX, (float) lastMouseY,
              renameIconX - 2.0F * s, renameIconY - 2.0F * s, renameIconSize + 4.0F * s, renameIconSize + 4.0F * s);
      boolean diceHov = RenderMathUtils.isHovered((float) lastMouseX, (float) lastMouseY,
              diceIconX - 2.0F * s, diceIconY - 2.0F * s, diceIconSize + 4.0F * s, diceIconSize + 4.0F * s);

      DrawUtils.Texture.texture(RENAME_ICON, renameIconX, renameIconY, renameIconSize, renameIconSize,
              ColorUtils.getColor(255, 255, 255, (int) ((renHov ? 255 : 190) * a)));
      DrawUtils.Texture.texture(DICE_ICON, diceIconX, diceIconY, diceIconSize, diceIconSize,
              ColorUtils.getColor(255, 255, 255, (int) ((diceHov ? 255 : 190) * a)));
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
         if (RenderMathUtils.isHovered(mx, my, backBtnX, backBtnY, backBtnW, backBtnH)) {
            mc.setScreen(parent); return true;
         }
         searchFocused = RenderMathUtils.isHovered(mx, my, searchBoxX, searchBoxY, searchBoxW, searchBoxH);

         if (my >= accountListY && my <= accountListY + accountListH) {
            String activeName = (mc.getSession() != null && !mc.getSession().getUsername().isEmpty())
                    ? mc.getSession().getUsername()
                    : (AltManager.get().getActiveName() != null ? AltManager.get().getActiveName() : "");
            for (AccountItem item : visibleItems) {
               if (item.y + item.h < accountListY || item.y > accountListY + accountListH) continue;
               boolean isActive = item.account.name.equalsIgnoreCase(activeName);
               if (!isActive && RenderMathUtils.isHovered(mx, my, item.delX - 3, item.delY - 3, item.delSize + 6, item.delSize + 6)) {
                  AltManager.get().remove(item.account); return true;
               }
               if (RenderMathUtils.isHovered(mx, my, item.x, item.y, item.w, item.h)) {
                  AltManager.get().login(item.account); return true;
               }
            }
         }

         if (RenderMathUtils.isHovered(mx, my, genBtnX, genBtnY, genBtnW, genBtnH)) {
            String randName = AltManager.get().randomName();
            Account acc = AltManager.get().add(randName);
            if (acc != null) AltManager.get().login(acc);
            return true;
         }
         if (RenderMathUtils.isHovered(mx, my, addBtnX, addBtnY, addBtnW, addBtnH)) {
            String nameToAdd = searchText.trim();
            if (!nameToAdd.isEmpty()) {
               Account acc = AltManager.get().add(nameToAdd);
               if (acc != null) { AltManager.get().login(acc); searchText = ""; }
            }
            return true;
         }
         if (RenderMathUtils.isHovered(mx, my, diceIconX - 2, diceIconY - 2, diceIconSize + 4, diceIconSize + 4)) {
            String randName = AltManager.get().randomName();
            Account acc = AltManager.get().add(randName);
            if (acc != null) AltManager.get().login(acc);
            return true;
         }
         if (RenderMathUtils.isHovered(mx, my, renameIconX - 2, renameIconY - 2, renameIconSize + 4, renameIconSize + 4)) {
            searchFocused = true; return true;
         }
         if (RenderMathUtils.isHovered(mx, my, tgX - 4, tgY - 4, tgSize + 8, tgSize + 8)) {
            Util.getOperatingSystem().open(URI.create("https://t.me/vectra_client"));
            return true;
         }
      }
      return super.mouseClicked(click, doubled);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
      if (maxScroll > 0.0F) {
         scrollTarget = RenderMathUtils.clamp(scrollTarget - (float) (vertical * 24.0F), 0.0F, maxScroll);
         return true;
      }
      return super.mouseScrolled(mx, my, horizontal, vertical);
   }

   @Override
   public boolean keyPressed(KeyInput keyInput) {
      int key = keyInput.key();
      if (searchFocused) {
         if (key == GLFW.GLFW_KEY_ENTER) {
            if (!searchText.trim().isEmpty()) {
               Account acc = AltManager.get().add(searchText.trim());
               if (acc != null) AltManager.get().login(acc);
               searchText = ""; searchFocused = false;
            }
            return true;
         }
         if (key == GLFW.GLFW_KEY_ESCAPE) { searchFocused = false; return true; }
         if (key == GLFW.GLFW_KEY_BACKSPACE && !searchText.isEmpty()) {
            searchText = searchText.substring(0, searchText.length() - 1);
            return true;
         }
      }
      if (key == GLFW.GLFW_KEY_ESCAPE) { mc.setScreen(parent); return true; }
      return super.keyPressed(keyInput);
   }

   @Override
   public boolean charTyped(CharInput input) {
      if (searchFocused && input.isValidChar() && searchText.length() < 16) {
         String s = input.asString();
         for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isLetterOrDigit(c) || c == '_') searchText += c;
         }
         return true;
      }
      return super.charTyped(input);
   }

   @Override public boolean shouldPause() { return false; }
   @Override public boolean shouldCloseOnEsc() { return false; }
}