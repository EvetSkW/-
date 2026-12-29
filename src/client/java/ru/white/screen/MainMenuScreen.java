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
import ru.white.utils.render.MainMenuGridRenderer;
import ru.white.utils.render.Render2D;
import ru.white.utils.render.ScreenBlur;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

@Environment(EnvType.CLIENT)
public class MainMenuScreen extends Screen implements MinecraftAccessor {
   static final FontHelper MENU_FONT = FontRegistry.sf_regular;
   private static final float MENU_TEXT_SIZE = 7.5F;
   private static final String[][] MORNING_GREETINGS = new String[][]{
      {"Доброе утро, ", "Good morning, "},
      {"С добрым утром, ", "Rise and shine, "},
      {"Доброе утречко, ", "Morning, "},
      {"Прекрасное утро, ", "A wonderful morning, "},
      {"Утро доброе, ", "Top of the morning, "},
      {"С новыми силами, ", "Fresh and rested, "},
      {"Доброй зари, ", "Early bird, "},
      {"Кофе уже сварил, ", "Coffee time, "},
      {"Доброе утро, солнце, ", "Good morning, sunshine, "},
      {"Начинаем день, ", "Let's start the day, "},
      {"Утро только началось, ", "The day is young, "}
   };
   private static final String[][] DAY_GREETINGS = new String[][]{
      {"Добрый день, ", "Good afternoon, "},
      {"Привет, ", "Hello, "},
      {"Здравствуй, ", "Greetings, "},
      {"Хорошего дня, ", "Have a great day, "},
      {"Приятного дня, ", "Enjoy your day, "},
      {"Рад видеть, ", "Good to see you, "},
      {"Как делишки, ", "How's it going, "},
      {"Салют, ", "Hey there, "},
      {"Светлого дня, ", "Bright day, "},
      {"Продуктивного дня, ", "Productive day, "},
      {"Добро пожаловать, ", "Welcome back, "}
   };
   private static final String[][] EVENING_GREETINGS = new String[][]{
      {"Добрый вечер, ", "Good evening, "},
      {"Вечер добрый, ", "Evening greetings, "},
      {"Хорошего вечера, ", "Lovely evening, "},
      {"Приятного вечера, ", "Pleasant evening, "},
      {"Уютного вечера, ", "Cozy evening, "},
      {"Добрый вечерочек, ", "Fine evening, "},
      {"Неспешный вечер, ", "Easy evening, "},
      {"Тихий вечер, ", "Quiet evening, "},
      {"Вечер в хату, ", "Evening, "},
      {"Солнце садится, ", "The sun is setting, "},
      {"Время отдыхать, ", "Time to relax, "}
   };
   private static final String[][] NIGHT_GREETINGS = new String[][]{
      {"Доброй ночи, ", "Good night, "},
      {"Тихой ночи, ", "Peaceful night, "},
      {"Полночник, ", "Night owl, "},
      {"Не спится, ", "Can't sleep, "},
      {"Ночная смена, ", "Night shift, "},
      {"Тёмной ночи, ", "Dark night, "},
      {"Лунной ночи, ", "Moonlit night, "},
      {"Звёздной ночи, ", "Starry night, "},
      {"Уже совсем ночь, ", "It's late, "},
      {"Ночной гость, ", "Creature of the night, "},
      {"Мир спит, а ты здесь, ", "The world sleeps, but you're here, "}
   };
   public Animator alpha = new Animator();
   private final List<MainMenuScreen.MoluchClient> buttons = new ArrayList<>();
   private MainMenuScreen.MoluchClient singleplayerButton;
   private MainMenuScreen.MoluchClient multiplayerButton;
   private MainMenuScreen.MoluchClient settingsButton;
   private MainMenuScreen.MoluchClient accountsButton;
   private MainMenuScreen.MoluchClient modsButton;
   private MainMenuScreen.MoluchClient exitButton;
   boolean exit = false;
   private float scaleFix = 1.0F;
   double lastMouseX;
   double lastMouseY;
   private final MainMenuGridRenderer menuShader = new MainMenuGridRenderer();
   private boolean exitSlideDragging = false;
   private float exitSlideProgress = 0.0F;
   private float langBtnX;
   private float langBtnY;
   private float langBtnW;
   private float langBtnH;
   private float tgBtnX;
   private float tgBtnY;
   private float tgBtnW;
   private float tgBtnH;
   private final Animator langHover = new Animator();
   private final Animator tgHover = new Animator();
   private String[] greeting;
   private String emoticon;
   private static final String[] EMOTICONS = new String[]{
      " >_<", " ^_^", " :)", " :D", " xD", " o_O", " T_T", " ;P", " o_o", " ._.", " :3", " X_X", " -_-", " ^w^", " :p", " ^^"
   };

   public MainMenuScreen() {
      super(Component.literal("MainMenuScreen"));
   }

   private static String[][] greetingsForNow() {
      int var0 = LocalTime.now().getHour();
      if (var0 >= 5 && var0 <= 9) {
         return MORNING_GREETINGS;
      } else if (var0 >= 10 && var0 <= 16) {
         return DAY_GREETINGS;
      } else {
         return var0 >= 17 && var0 <= 22 ? EVENING_GREETINGS : NIGHT_GREETINGS;
      }
   }

   private void pickGreeting() {
      String[][] var1 = greetingsForNow();
      Random var2 = new Random();
      this.greeting = var1[var2.nextInt(var1.length)];
      this.emoticon = EMOTICONS[var2.nextInt(EMOTICONS.length)];
   }

   protected void init() {
      this.exit = false;
      this.alpha.set(0.0);
      this.alpha.run(1.0, 0.5, EasingFunctions.BACK_OUT);
      AltManager.get().bootstrap();
      this.pickGreeting();
      this.buildButtons();
   }

   private void buildButtons() {
      this.buttons.clear();
      this.singleplayerButton = new MainMenuScreen.MoluchClient(
         "Одиночная игра",
         "Singleplayer",
         "Играть в кампанию и оффлайн-миры",
         "Play the campaign and offline worlds",
         () -> mc.gui.setScreen(new SelectWorldScreen(this))
      );
      this.multiplayerButton = new MainMenuScreen.MoluchClient(
         "Сетевая игра",
         "Multiplayer",
         "Подключиться к мультиплеер-серверам",
         "Join and play on multiplayer servers",
         () -> mc.gui.setScreen(new JoinMultiplayerScreen(this))
      );
      this.buttons.add(this.singleplayerButton);
      this.buttons.add(this.multiplayerButton);
      if (FabricLoader.getInstance().isModLoaded("modmenu")) {
         this.modsButton = new MainMenuScreen.MoluchClient(
            "Моды", "Mods", "Управление установленными модификациями", "Manage your installed modifications", () -> {
               try {
                  Class var1 = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
                  Screen var2 = (Screen)var1.getConstructor(Screen.class).newInstance(this);
                  mc.gui.setScreen(var2);
               } catch (Exception var3) {
                  var3.printStackTrace();
               }
            }
         );
         this.buttons.add(this.modsButton);
      } else {
         this.modsButton = null;
      }

      this.accountsButton = new MainMenuScreen.MoluchClient(
         "Аккаунты",
         "Accounts",
         "Переключение и управление аккаунтами",
         "Switch and manage your accounts",
         () -> mc.gui.setScreen(new AltManagerScreen(this))
      );
      this.settingsButton = new MainMenuScreen.MoluchClient(
         "Настройки", "Settings", "Настройки игры и видео", "Adjust game and video options", () -> mc.gui.setScreen(new OptionsScreen(this, mc.options))
      );
      this.exitButton = new MainMenuScreen.MoluchClient(
         "Выход", "Exit", "Закрыть игру и выйти на рабочий стол", "Close the game and return to desktop", true, () -> mc.stop()
      );
      this.buttons.add(this.settingsButton);
      this.buttons.add(this.accountsButton);
      this.buttons.add(this.exitButton);
   }

   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
   }

   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      this.closeCheck();
      var2 = (int)((float)var2 / this.scaleFix);
      var3 = (int)((float)var3 / this.scaleFix);
      this.lastMouseX = (double)var2;
      this.lastMouseY = (double)var3;
      this.alpha.update();
   }

   public void renderOverlay(GuiGraphicsExtractor var1) {
      float var2 = 2.0F;
      float var3 = (float)mc.getWindow().getGuiScale();
      this.scaleFix = var2 / var3;
      int var4 = (int)((float)mc.getWindow().getGuiScaledWidth() / this.scaleFix);
      int var5 = (int)((float)mc.getWindow().getGuiScaledHeight() / this.scaleFix);
      if (var1 != null) {
         var1.pose().pushMatrix();
      }

      Render2D.beginOverlay();
      float var6 = this.alpha.get();
      float var7 = 0.07F;
      float var8 = ((float)var4 / 2.0F - (float)this.lastMouseX) * var7;
      float var9 = ((float)var5 / 2.0F - (float)this.lastMouseY) * var7;
      float var10 = 1.1F;
      float var11 = (float)var4 * var10;
      float var12 = (float)var5 * var10;
      float var13 = ((float)var4 - var11) / 2.0F + var8;
      float var14 = ((float)var5 - var12) / 2.0F + var9;
      DrawUtils.Texture.texture(
         Identifier.fromNamespaceAndPath("client", "textures/frame/menu.png"), var13, var14, var11, var12, ColorUtils.getColor(255, var6)
      );
      ScreenBlur.capture(2);
      DrawUtils.Blur.blur(0.0F, 0.0F, (float)var4, (float)var5, var6, ColorUtils.getColor(0, var6 * 0.2F));
      ScreenBlur.capture(4);
      String var15 = "SkuikDLC";
      float var16 = 18.0F;
      float var17 = (float)var5 * 0.27F + 52.0F - 30.0F * var6;
      this.drawBrand(var1, var15, (float)var4 / 2.0F, var17, var16, var6);
      float var18 = 8.0F;
      float var19 = var17 + MENU_FONT.getHeight(var16) + 4.0F;
      this.drawWelcome((float)var4 / 2.0F, var19, var18, var6);

      for (MainMenuScreen.MoluchClient var21 : this.buttons) {
         var21.update(this.lastMouseX, this.lastMouseY);
      }

      this.drawMenuButtons(var4, var5, var6);
      this.drawClock((float)var4, (float)var5, var6);
      this.drawCornerButtons((float)var4, (float)var5, var6);
      Render2D.endOverlay();
      if (var1 != null) {
         var1.pose().popMatrix();
      }
   }

   private void drawBrand(GuiGraphicsExtractor var1, String var2, float var3, float var4, float var5, float var6) {
      this.drawGradientText(var2, var3 - MENU_FONT.getWidth(var2, var5) / 2.0F, var4, var5, var6);
   }

   private void drawGradientText(String var1, float var2, float var3, float var4, float var5) {
      int var6 = ColorUtils.replAlpha(ColorUtils.getColor(110, 110, 115), var5);
      int var7 = ColorUtils.replAlpha(ColorUtils.getColor(190, 190, 195), var5);
      float var8 = (float)(System.currentTimeMillis() % 2400L) / 2400.0F;

      for (int var9 = 0; var9 < var1.length(); var9++) {
         String var10 = String.valueOf(var1.charAt(var9));
         float var11 = var1.length() == 1 ? 0.0F : (float)var9 / (float)(var1.length() - 1);
         float var12 = (var11 + var8) % 1.0F;
         float var13 = 0.5F - 0.5F * (float)Math.cos((double)var12 * Math.PI * 2.0);
         int var14 = ColorUtils.interpolateColor(var6, var7, var13);
         MENU_FONT.draw(var10, var2, var3, var4, var14);
         var2 += MENU_FONT.getWidth(var10, var4);
      }
   }

   private void drawWelcome(float var1, float var2, float var3, float var4) {
      if (this.greeting == null) {
         this.pickGreeting();
      }

      String var5 = AltManager.get().currentName();
      String var6 = LanguageManager.pick(this.greeting[0], this.greeting[1]);
      String var7 = this.emoticon == null ? "" : this.emoticon;
      int var8 = ColorUtils.replAlpha(ColorUtils.getColor(255, 255, 255), var4);
      float var9 = MENU_FONT.getWidth(var6, var3);
      float var10 = MENU_FONT.getWidth(var5, var3);
      float var11 = MENU_FONT.getWidth(var7, var3);
      float var12 = var9 + var10 + var11;
      float var13 = var1 - var12 / 2.0F;
      MENU_FONT.draw(var6, var13, var2, var3, var8);
      this.drawGradientText(var5, var13 + var9, var2, var3, var4);
      MENU_FONT.draw(var7, var13 + var9 + var10, var2, var3, var8);
   }

   private void drawMenuButtons(int var1, int var2, float var3) {
      this.updateExitSlideProgress();
      float var4 = 4.0F;
      float var5 = Math.min(220.0F, (float)var1 - 36.0F);
      float var6 = (var5 - var4) / 2.0F;
      float var7 = 25.0F;
      float var8 = var6 * 2.0F + var4;
      float var9 = 4.0F;
      int var10 = this.modsButton == null ? 2 : 3;
      float var11 = (var8 - var9 * (float)(var10 - 1)) / (float)var10;
      float var12 = 25.0F;
      float var13 = Math.min(150.0F, var8 * 0.65F);
      float var14 = 25.0F;
      float var15 = var7 + var4 + var12 + var4 + var14;
      float var16 = (float)var1 / 2.0F - var8 / 2.0F;
      float var17 = (float)var2 / 2.0F - var15 / 2.0F;
      float var18 = (1.0F - var3) * 34.0F;
      float var19 = var17 + var18;
      this.multiplayerButton.drawHero(var16 + var6 + var4, var19, var6, var7, var3, 1);
      this.singleplayerButton.drawHero(var16, var19, var6, var7, var3, 0);
      var19 += var7 + var4;
      this.settingsButton.drawCompact(var16, var19, var11, var12, var3, "l");
      float var20 = var16 + var11 + var9;
      this.accountsButton.drawCompact(var20, var19, var11, var12, var3, "m");
      if (this.modsButton != null) {
         var20 += var11 + var9;
         this.modsButton.drawCompact(var20, var19, var11, var12, var3, "n");
      }

      var19 += var12 + var4;
      float var21 = (float)var1 / 2.0F - var13 / 2.0F;
      this.exitButton.drawExit(var21, var19, var13, var14, var3, this.exitSlideProgress, this.exitSlideDragging);
   }

   private void updateExitSlideProgress() {
      if (this.exitSlideDragging && this.exitButton != null) {
         float var1 = this.exitButton.getLastX() + 5.0F;
         float var2 = Math.max(1.0F, this.exitButton.getLastW() - 34.0F);
         this.exitSlideProgress = Math.max(0.0F, Math.min(1.0F, ((float)this.lastMouseX - var1) / var2));
      }
   }

   private void drawCornerButtons(float var1, float var2, float var3) {
      float var4 = 11.0F;
      float var5 = 18.0F;
      float var6 = 10.0F;
      float var7 = var1 - var5 - var4;
      float var8 = var7 - var6 - var4;
      float var9 = var2 - var5 - var4;
      this.tgBtnX = var7;
      this.tgBtnY = var9;
      this.tgBtnW = var4;
      this.tgBtnH = var4;
      this.langBtnX = var8;
      this.langBtnY = var9;
      this.langBtnW = var4;
      this.langBtnH = var4;
      boolean var10 = RenderMathUtils.isHovered((float)this.lastMouseX, (float)this.lastMouseY, var7, var9, var4, var4);
      this.tgHover.update();
      this.tgHover.run(var10 ? 1.0 : 0.0, 0.18F, EasingFunctions.QUAD_OUT);
      this.drawIconButton(Identifier.fromNamespaceAndPath("client", "textures/telegram.png"), var7, var9, var4, this.tgHover.get(), var3, "@skuikdlc");
      boolean var11 = RenderMathUtils.isHovered((float)this.lastMouseX, (float)this.lastMouseY, var8, var9, var4, var4);
      this.langHover.update();
      this.langHover.run(var11 ? 1.0 : 0.0, 0.18F, EasingFunctions.QUAD_OUT);
      this.drawIconButton(
         Identifier.fromNamespaceAndPath("client", "textures/lauge.png"),
         var8,
         var9,
         var4,
         this.langHover.get(),
         var3,
         LanguageManager.tag()
      );
   }

   private void drawIconButton(Identifier var1, float var2, float var3, float var4, float var5, float var6, String var7) {
      float var8 = var6 * (0.5F + 0.5F * var5);
      float var9 = var4 * (1.0F + 0.12F * var5);
      float var10 = var2 + (var4 - var9) / 2.0F;
      float var11 = var3 + (var4 - var9) / 2.0F;
      DrawUtils.Texture.texture(
         var1, var10, var11, var9, var9, ColorUtils.getColor(255, 255, 255, var8)
      );
      if (var5 > 0.01F && var7 != null) {
         int var12 = ColorUtils.replAlpha(ColorUtils.getColor(185, 185, 190), var6 * 0.55F * var5);
         MENU_FONT.drawCentered(var7, var2 + var4 / 2.0F, var3 - 8.0F, 5.0F, var12);
      }
   }

   private void drawClock(float var1, float var2, float var3) {
      LocalTime var4 = LocalTime.now();
      String var5 = String.format("%02d", var4.getHour());
      String var6 = String.format("%02d", var4.getMinute());
      String var7 = String.format("%02d", var4.getSecond());
      float var8 = 6.0F;
      float var9 = var2 - 14.0F;
      float var10 = (float)(System.currentTimeMillis() % 2000L) / 2000.0F;
      float var11 = 0.5F - 0.5F * (float)Math.cos((double)var10 * Math.PI * 2.0);
      int var12 = ColorUtils.replAlpha(ColorUtils.getColor(160, 160, 165), var3 * 0.5F);
      int var13 = ColorUtils.replAlpha(ColorUtils.getColor(160, 160, 165), var3 * 0.28F);
      int var14 = ColorUtils.replAlpha(ColorUtils.getColor(160, 160, 165), var3 * (0.14F + 0.26F * var11));
      String var15 = ":";
      float var16 = MENU_FONT.getWidth(var5, var8);
      float var17 = MENU_FONT.getWidth(var15, var8);
      float var18 = MENU_FONT.getWidth(var6, var8);
      float var19 = MENU_FONT.getWidth(var7, var8);
      float var20 = var1 / 2.0F - (var16 + var17 + var18 + var17 + var19) / 2.0F;
      MENU_FONT.draw(var5, var20, var9, var8, var12);
      var20 += var16;
      MENU_FONT.draw(var15, var20, var9, var8, var14);
      var20 += var17;
      MENU_FONT.draw(var6, var20, var9, var8, var12);
      var20 += var18;
      MENU_FONT.draw(var15, var20, var9, var8, var14);
      var20 += var17;
      MENU_FONT.draw(var7, var20, var9, var8, var13);
   }

   static float centeredTextY(float var0, float var1, float var2) {
      return var0 + (var1 - MENU_FONT.getHeight(var2)) / 2.0F;
   }

   public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
      float var3 = (float)(var1.x() / (double)this.scaleFix);
      float var4 = (float)(var1.y() / (double)this.scaleFix);
      this.lastMouseX = var3;
      this.lastMouseY = var4;
      int var5 = MouseButtonConverter.fromSdl(var1.button());
      if (var5 == 0) {
         if (RenderMathUtils.isHovered(var3, var4, this.langBtnX, this.langBtnY, this.langBtnW, this.langBtnH)) {
            LanguageManager.toggle();
            return true;
         }

         if (RenderMathUtils.isHovered(var3, var4, this.tgBtnX, this.tgBtnY, this.tgBtnW, this.tgBtnH)) {
            com.mojang.blaze3d.Blaze3D.openUri(java.net.URI.create(""));
            return true;
         }

         for (MainMenuScreen.MoluchClient var7 : this.buttons) {
            if (var7.isHoveredAt(var3, var4)) {
               if (var7 == this.exitButton) {
                  this.exitSlideDragging = true;
                  this.updateExitSlideProgress();
                  return true;
               }

               var7.onClick();
               return true;
            }
         }
      }

      return super.mouseClicked(var1, var2);
   }

   public boolean mouseDragged(MouseButtonEvent var1, double var2, double var4) {
      if (this.exitSlideDragging) {
         this.lastMouseX = var1.x() / (double)this.scaleFix;
         this.lastMouseY = var1.y() / (double)this.scaleFix;
         this.updateExitSlideProgress();
         return true;
      } else {
         return super.mouseDragged(var1, var2, var4);
      }
   }

   public boolean mouseReleased(MouseButtonEvent var1) {
      if (this.exitSlideDragging) {
         this.lastMouseX = var1.x() / (double)this.scaleFix;
         this.lastMouseY = var1.y() / (double)this.scaleFix;
         this.updateExitSlideProgress();
         this.exitSlideDragging = false;
         if (this.exitSlideProgress >= 0.9F) {
            this.exitSlideProgress = 1.0F;
            this.exitButton.onClick();
         } else {
            this.exitSlideProgress = 0.0F;
         }

         return true;
      } else {
         return super.mouseReleased(var1);
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean shouldCloseOnEsc() {
      if (!this.exit) {
         this.exit = false;
      }

      return false;
   }

   private void closeCheck() {
      if (this.exit && this.alpha.isFinished()) {
         this.onClose();
         this.alpha.run(0.0, 0.5, EasingFunctions.SINE_OUT);
         this.exit = false;
      }
   }

   @Environment(EnvType.CLIENT)
   static class MoluchClient {
      private final String textRu;
      private final String textEn;
      private final String descRu;
      private final String descEn;
      private final Runnable action;
      private final boolean danger;
      private final Animator hoverAnim = new Animator();
      private boolean hovered;
      private float lastX;
      private float lastY;
      private float lastW;
      private float lastH;

      public MoluchClient(String var1, String var2, String var3, String var4, Runnable var5) {
         this(var1, var2, var3, var4, false, var5);
      }

      public MoluchClient(String var1, String var2, String var3, String var4, boolean var5, Runnable var6) {
         this.textRu = var1;
         this.textEn = var2;
         this.descRu = var3;
         this.descEn = var4;
         this.danger = var5;
         this.action = var6;
         this.hoverAnim.set(0.0);
      }

      private String text() {
         return LanguageManager.pick(this.textRu, this.textEn);
      }

      private String description() {
         return LanguageManager.pick(this.descRu, this.descEn);
      }

      public float getWidth() {
         return Math.max(
               MainMenuScreen.MENU_FONT.getWidth(this.text(), 7.5F),
               MainMenuScreen.MENU_FONT.getWidth(this.description(), 5.5F)
            )
            + 34.0F;
      }

      public float getHoverValue() {
         return this.hoverAnim.get();
      }

      public void update(double var1, double var3) {
         this.hovered = RenderMathUtils.isHovered((float)var1, (float)var3, this.lastX, this.lastY, this.lastW, this.lastH);
         this.hoverAnim.update();
         this.hoverAnim.run(this.hovered ? 1.0 : 0.0, 0.18F, EasingFunctions.QUAD_OUT);
      }

      private void rememberBounds(float var1, float var2, float var3, float var4) {
         this.lastX = var1;
         this.lastY = var2;
         this.lastW = var3;
         this.lastH = var4;
      }

      public float getLastX() {
         return this.lastX;
      }

      public float getLastW() {
         return this.lastW;
      }

      public void drawHero(float var1, float var2, float var3, float var4, float var5, int var6) {
         this.rememberBounds(var1, var2, var3, var4);
         float var7 = this.hoverAnim.get();
         float var8 = 6.0F;
         int var10 = ColorUtils.overCol(ColorUtils.getColor(125, 125, 125), ColorUtils.client(), var7);
         DrawUtils.Blur.blur(
            var1, var2, var3, var4, 1.0F, 6.0F, ColorUtils.getColor(12, var5 * (0.3F + var7 * 0.1F))
         );
         int var11 = ColorUtils.replAlpha(
            ColorUtils.interpolateColor(ColorUtils.getColor(255, 1.0F), ColorUtils.getColor(255, 1.0F), var7),
            var5 * (0.3F + var7 * 0.7F)
         );
         MainMenuScreen.MENU_FONT
            .draw(this.text(), var1 + 12.0F, MainMenuScreen.centeredTextY(var2, var4, 7.5F), 7.5F, var11);
         FontRegistry.icon
            .drawCentered(var6 == 0 ? "j" : "k", var1 + var3 - 15.0F, var2 + 9.25F, 6.0F, ColorUtils.replAlpha(var10, var5 * (0.3F + var7 * 0.7F)));
      }

      public void drawCompact(float var1, float var2, float var3, float var4, float var5, String var6) {
         this.rememberBounds(var1, var2, var3, var4);
         float var7 = this.hoverAnim.get();
         float var8 = 6.0F;
         int var9 = ColorUtils.overCol(ColorUtils.getColor(255), ColorUtils.client(), var7);
         int var10 = ColorUtils.getColor(12, var5 * (0.3F + var7 * 0.1F));
         DrawUtils.Blur.blur(var1, var2, var3, var4, 1.0F, var8, var10);
         int var11 = ColorUtils.replAlpha(ColorUtils.getColor(255), var5 * (0.3F + var7 * 0.7F));
         MainMenuScreen.MENU_FONT
            .draw(this.text(), var1 + 12.0F, MainMenuScreen.centeredTextY(var2, var4, 7.5F), 7.5F, var11);
         FontRegistry.icon
            .drawCentered(var6, var1 + var3 - 15.0F, var2 + 9.25F, 6.0F, ColorUtils.replAlpha(var9, var5 * (0.2F + var7 * 0.8F)));
      }

      public void drawExit(float var1, float var2, float var3, float var4, float var5, float var6, boolean var7) {
         this.rememberBounds(var1, var2, var3, var4);
         float var8 = this.hoverAnim.get();
         float var9 = 6.0F;
         int var10 = ColorUtils.getColor(255, var7 ? 145 : 255, var7 ? 145 : 255);
         int var11 = ColorUtils.getColor(20, var5 * (0.35F + var8 * 0.1F));
         float var12 = Math.max(0.0F, Math.min(1.0F, var6));
         float var13 = var4 - 8.0F;
         float var14 = var1 + 5.0F + (var3 - var13 - 10.0F) * var12;
         DrawUtils.Blur.blur(var1, var2, var3, var4, 1.0F, var9, var11);
         DrawUtils.Shape.rect(
            var14, var2 + 4.0F, var13, var13, ColorUtils.getColor(255, 255, 255, var5 * (0.02F + var8 * 0.03F + (var7 ? 0.02F : 0.0F))), 4.0F
         );
         FontRegistry.icon
            .drawCentered(
               "i", var14 + var13 / 2.0F, var2 + var4 / 2.0F - 3.0F, 7.0F, ColorUtils.replAlpha(var10, var5 * (0.2F + var8 * 0.2F + var12 * 0.2F))
            );
         MainMenuScreen.MENU_FONT
            .drawCentered(
               LanguageManager.pick("Сдвиньте, чтобы выйти", "Slide to exit"),
               var1 + var3 / 2.0F + 8.0F,
               MainMenuScreen.centeredTextY(var2, var4, 7.5F),
               7.5F,
               ColorUtils.getColor(255, var5 * (0.1F + var8 * 0.2F - var12 * 0.16F))
            );
      }

      public void draw(float var1, float var2, float var3, float var4, float var5) {
         float var6 = this.hoverAnim.get();
         float var7 = 6.0F;
         int var8 = ColorUtils.getColor(125, 145, 244);
         this.rememberBounds(var1, var2, var3, var4);
         int var9 = this.danger
            ? ColorUtils.overCol(
               ColorUtils.getColor(12, var5 * (0.3F - 0.2F * var6)), ColorUtils.getColor(45, 0, 0, var5 * 0.3F), var6
            )
            : ColorUtils.getColor(12, var5 * (0.3F - 0.2F * var6));
         DrawUtils.Blur.blur(var1, var2, var3, var4, 1.0F, var7, var9);
         int var10 = this.danger ? ColorUtils.getColor(255, 125, 125) : var8;
         int var11 = ColorUtils.replAlpha(ColorUtils.interpolateColor(ColorUtils.getColor(160, 160, 160, 1.0F), var10, var6), var5);
         String var12 = this.text();
         float var13 = var1 + var3 / 2.0F - MainMenuScreen.MENU_FONT.getWidth(var12, 7.5F) / 2.0F;
         MainMenuScreen.MENU_FONT
            .draw(var12, var13, MainMenuScreen.centeredTextY(var2, var4, 7.5F), 7.5F, var11);
      }

      public boolean isHoveredAt(double var1, double var3) {
         return RenderMathUtils.isHovered((float)var1, (float)var3, this.lastX, this.lastY, this.lastW, this.lastH);
      }

      public boolean isHovered() {
         return this.hovered;
      }

      public void onClick() {
         if (this.action != null) {
            this.action.run();
         }
      }
   }
}

