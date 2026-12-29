package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.config.ConfigManager;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.KeybindSetting;
import ru.white.module.api.settings.MultiBoolSetting;
import ru.white.module.api.settings.Setting;
import ru.white.module.api.settings.impl.ButtonSetting;
import ru.white.module.api.settings.impl.ColorSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.module.api.settings.impl.StringSetting;
import ru.white.screen.CrosshairEditor;
import ru.white.screen.GuiEditor;
import ru.white.screen.GuiEditorRegistry;
import ru.white.screen.HandEditorScreen;
import ru.white.screen.ModulePreviewEditor;
import ru.white.theme.Theme;
import ru.white.theme.ThemeColors;
import ru.white.theme.ThemeManager;
import ru.white.utils.ClickGuiDots;
import ru.white.utils.KeyCodeConverter;
import ru.white.utils.KeyName;
import ru.white.utils.MouseButtonConverter;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EaseOutQuad;
import ru.white.utils.animation.EasingDirection;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.BackgroundMusic;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.other.GuiSounds;
import ru.white.utils.render.AnimatedGifRenderer;
import ru.white.utils.render.DrawHelper;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.GlScissorStack;
import ru.white.utils.render.GrayscaleRenderer;
import ru.white.utils.render.HalftoneDotsShader;
import ru.white.utils.render.MenuRaysShader;
import ru.white.utils.render.Render2D;
import ru.white.utils.render.RenderUtils;
import ru.white.utils.render.ScanlinesShader;
import ru.white.utils.render.ScreenBlur;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import javax.imageio.ImageIO;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

@Environment(EnvType.CLIENT)
public class ClickGuiScreen extends Screen implements MinecraftAccessor {
   public static float S = 1.0F;
   boolean exit = false;
   public Animator glomalAnim = new Animator();
   private final HandEditorScreen handsEditor = HandEditorScreen.getInstance();
   private float scaleFix = 1.0F;
   double lastMouseX;
   double lastMouseY;
   public static Theme selectedTheme;
   public static Theme preSelectedTheme;
   public static Theme[] themes;
   public static AnimationEasing animation14 = new EaseOutQuad(300, 1.0);
   public static AnimationEasing animCategoryReset = new EaseOutQuad(300, 1.0);
   public static AnimationEasing animUserInfo = new EaseOutQuad(300, 1.0);
   public static AnimationEasing animation1 = new EaseOutQuad(300, 1.0);
   public static AnimationEasing animation2 = new EaseOutQuad(300, 1.0);
   public static AnimationEasing animation3 = new EaseOutQuad(300, 1.0);
   public static AnimationEasing animation4 = new EaseOutQuad(300, 1.0);
   public Module select = null;
   public ModuleCategory active = ModuleCategory.COMBAT;
   private float scrollTarget = 0.0F;
   private float scrollAnim = 0.0F;
   private float maxScroll = 0.0F;
   private float settingScrollTarget = 0.0F;
   private float settingScrollAnim = 0.0F;
   private float settingMaxScroll = 0.0F;
   private float sideScrollTarget = 0.0F;
   private float sideScrollAnim = 0.0F;
   private float sideMaxScroll = 0.0F;
   private FloatSetting draggingSlider = null;
   private boolean cosmeticsPreviewDragging;
   private float cosmeticsPreviewYaw;
   private float cosmeticsPreviewPitch;
   private float cosmeticsPreviewLastX;
   private float cosmeticsPreviewLastY;
   private final Animator modelViewerAnim = new Animator();
   private final Animator modelViewerBtnAnim = new Animator();
   private boolean modelViewerOpen;
   private boolean modelViewerDragging;
   private float modelViewerYaw;
   private float modelViewerPitch;
   private float modelViewerLastX;
   private float modelViewerLastY;
   private int cosmeticsTab;
   private KeybindSetting activeBind = null;
   private Module bindingModule = null;
   private StringSetting activeString = null;
   private String stringBuffer = "";
   private static final ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli[] SIDE_PANELS = new ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli[]{
      ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli.CONFIGS,
      ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli.FRIENDS
   };
   private final HashMap<String, AnimatedGifRenderer> uiGifs = new HashMap<>();
   private final Set<String> missingGifs = new HashSet<>();
   private final Set<String> playingGifs = new HashSet<>();
   private final Map<String, AnimatedGifRenderer> uiGifsColored = new HashMap<>();
   private final Set<String> missingGifsColored = new HashSet<>();
   private final AnimationEasing sideEmptyAnim = new EaseOutQuad(300, 1.0, EasingDirection.BACKWARDS);
   private ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli sidePanel = ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli.MODULES;
   private boolean panelInputActive = false;
   private String panelInputBuffer = "";
   private static final int PANEL_INPUT_LIMIT = 24;
   private final AnimationEasing panelInputAnim = new EaseOutQuad(300, 1.0);
   private boolean renameActive = false;
   private String renameBuffer = "";
   private String renameTarget = null;
   private final AnimationEasing renameAnim = new EaseOutQuad(300, 1.0);
   private final HashMap<String, Float> sideNameWidths = new HashMap<>();
   private final HashMap<String, AnimationEasing> configToggleAnims = new HashMap<>();
   private String configFlashName = null;
   private long configFlashTime = 0L;
   private static final long CONFIG_FLASH_MS = 650L;
   private ColorSetting draggingColor = null;
   private int draggingColorBar = 0;
   private int draggingThemeColor = -1;
   private int draggingThemeColorBar;
   private int selectedThemeColor;
   private boolean themeCreatorOpen;
   private final Animator themeCreatorAnim = new Animator();
   private int draggingThemeCreatorBar = -1;
   private final float[] themeCreatorHsb = new float[]{0.72F, 0.55F, 1.0F};
   public static boolean searchActive = false;
   private static String searchQuery = "";
   private long searchTypeTime = System.currentTimeMillis();
   private final AnimationEasing animSearchFocus = new EaseOutQuad(300, 1.0, EasingDirection.BACKWARDS);
   private final AnimationEasing animSearchText = new EaseOutQuad(300, 1.0, EasingDirection.BACKWARDS);
   private final AnimationEasing animSearchEmpty = new EaseOutQuad(300, 1.0, EasingDirection.BACKWARDS);
   private static final int SEARCH_LIMIT = 24;
   private final HashMap<String, AnimationEasing> chipAnims = new HashMap<>();
   private final GrayscaleRenderer grayscalePipeline = new GrayscaleRenderer();
   private final ClickGuiDots dotsPipeline = new ClickGuiDots();
   private final ScanlinesShader scanLinesPipeline = new ScanlinesShader();
   private final MenuRaysShader raysPipeline = new MenuRaysShader();
   private final HalftoneDotsShader halftonePipeline = new HalftoneDotsShader();
   private final List<ClickGuiScreen.MoluchClient> particles = new ArrayList<>();
   private long lastParticle;
   private long particleDelay = 90L;
   private final HashMap<String, Float> descHeights = new HashMap<>();
   private final HashMap<String, float[]> smoothVals = new HashMap<>();
   private final IdentityHashMap<Setting<?>, AnimationEasing> visAnims = new IdentityHashMap<>();
   private final IdentityHashMap<Setting<?>, float[]> chipsHeights = new IdentityHashMap<>();
   private AnimatedGifRenderer gif;
   private AnimatedGifRenderer emptySettingsGif;
   private final AnimationEasing emptyGifAnimation = new EaseOutQuad(300, 1.0);

   public ClickGuiScreen() {
      super(Component.literal("MenuNight"));
   }

   private AnimationEasing configToggleAnim(String var1) {
      return this.configToggleAnims.computeIfAbsent(var1, var0 -> new EaseOutQuad(300, 1.0));
   }

   private void flashConfig(String var1) {
      this.configFlashName = var1;
      this.configFlashTime = System.currentTimeMillis();
   }

   private float configFlash(String var1) {
      if (var1 != null && var1.equals(this.configFlashName)) {
         float var2 = (float)(System.currentTimeMillis() - this.configFlashTime) / 650.0F;
         return !(var2 <= 0.0F) && !(var2 >= 1.0F) ? (float)Math.sin(Math.PI * (double)var2) : 0.0F;
      } else {
         return 0.0F;
      }
   }

   private AnimationEasing chipAnim(String var1) {
      return this.chipAnims.computeIfAbsent(var1, var0 -> new EaseOutQuad(300, 1.0));
   }

   private boolean effect(String var1) {
      ClickGuiModule var2 = ru.white.MoluchClient.get().moduleManager().get(ClickGuiModule.class);
      return var2 != null && var2.effect.getValue(var1);
   }

   private boolean categoryAvailable(ModuleCategory var1) {
      return var1 != ModuleCategory.COSMETICS;
   }

   private void drawClickGuiSurface(float var1, float var2, float var3, float var4, float var5, float var6) {
      ClickGuiModule var7 = this.clickGui();
      int var8 = ColorUtils.multAlpha(ColorUtils.multDark(ColorUtils.background(), 0.48F), var5 * 0.55F);
      if (var7 != null && var7.hudEffect.is("Искажение")) {
         DrawUtils.Blur.glass(var1, var2, var3, var4, var5, var6, var8, 105.0F, 52.0F, 0.42F, 0.24F);
      } else {
         RenderUtils.blurPlain(var1, var2, var3, var4, var5, var6, var8);
      }
   }

   private void renderCosmeticsPanel(GuiGraphicsExtractor var1, FontHelper var2, float var3, float var4, float var5, float var6) {
      CosmeticsModule var7 = CosmeticsModule.getInstance();
      if (var7 != null) {
         float var8 = var3 + 6.0F * S + 36.0F * S + 140.0F * S + 6.0F * S;
         float var9 = var4 + 6.0F * S + 26.0F * S;
         float var10 = 460.0F * S - (6.0F * S + 36.0F * S + 6.0F * S + 140.0F * S + 6.0F * S);
         float var11 = var5 - 12.0F * S - 26.0F * S;
         this.drawClickGuiSurface(var8, var9, var10, var11, var6, 8.0F * S);
         DrawUtils.Shape.outline(
            var8, var9, var10, var11, 0.5F * S, ColorUtils.replAlpha(ColorUtils.client(), var6 * 0.42F), 8.0F * S
         );
         var2.draw("Cosmetics", var8 + 12.0F * S, var9 + 11.0F * S, 9.0F * S, ColorUtils.getColor(255, var6 * 0.92F));
         var2.draw("Персональные аксессуары", var8 + 12.0F * S, var9 + 26.0F * S, 6.0F * S, ColorUtils.getColor(255, var6 * 0.42F));
         String[] var12 = new String[]{"Голова", "Тело", "Ноги", "Разное"};
         float var13 = var9 + 40.0F * S;
         float var14 = 4.0F * S;
         float var15 = 48.0F * S;
         float var16 = var8 + (var10 - (var15 * 4.0F + var14 * 3.0F)) / 2.0F;

         for (int var17 = 0; var17 < var12.length; var17++) {
            float var18 = var16 + (float)var17 * (var15 + var14);
            boolean var19 = this.cosmeticsTab == var17;
            DrawUtils.Shape.rect(
               var18,
               var13,
               var15,
               16.0F * S,
               ColorUtils.overCol(
                  ColorUtils.getColor(0, var6 * 0.16F), ColorUtils.replAlpha(ColorUtils.client(), var6 * 0.7F), var19 ? 1.0F : 0.0F
               ),
               5.0F * S
            );
            DrawUtils.Shape.outline(
               var18, var13, var15, 16.0F * S, 0.5F * S, ColorUtils.replAlpha(ColorUtils.client(), var6 * (var19 ? 0.8F : 0.15F)), 5.0F * S
            );
            var2.drawCentered(var12[var17], var18 + var15 / 2.0F, var13 + 4.5F * S, 5.2F * S, ColorUtils.getColor(255, var6 * (var19 ? 0.9F : 0.48F)));
         }

         float var20 = var8 + 8.0F * S;
         float var21 = var13 + 22.0F * S;
         float var22 = var10 - 16.0F * S;
         this.drawClickGuiSurface(var20, var21, var22, var11 - 82.0F * S, var6 * 0.72F, 7.0F * S);
         DrawUtils.Shape.outline(
            var20, var21, var22, var11 - 82.0F * S, 0.5F * S, ColorUtils.replAlpha(ColorUtils.client(), var6 * 0.18F), 7.0F * S
         );
         if (this.cosmeticsTab == 0) {
            this.drawCosmeticToggle(var2, "Шляпка", var20 + 10.0F * S, var21 + 10.0F * S, var22 - 20.0F * S, var6, var7.hat.getValue());
            this.drawCosmeticToggle(var2, "Нимб", var20 + 10.0F * S, var21 + 36.0F * S, var22 - 20.0F * S, var6, var7.halo.getValue());
            this.drawCosmeticToggle(var2, "Размер шляпки", var20 + 10.0F * S, var21 + 62.0F * S, var22 - 20.0F * S, var6, var7.hatSize.getValue() > 1.0F);
         } else if (this.cosmeticsTab == 1) {
            this.drawCosmeticToggle(var2, "Плащ", var20 + 10.0F * S, var21 + 10.0F * S, var22 - 20.0F * S, var6, var7.cape.getValue());
            this.drawCosmeticToggle(var2, "Свечение тела", var20 + 10.0F * S, var21 + 36.0F * S, var22 - 20.0F * S, var6, var7.bodyGlow.getValue());
         } else if (this.cosmeticsTab == 2) {
            this.drawCosmeticToggle(var2, "Ботинки", var20 + 10.0F * S, var21 + 10.0F * S, var22 - 20.0F * S, var6, var7.boots.getValue());
            this.drawCosmeticToggle(var2, "Свечение ног", var20 + 10.0F * S, var21 + 36.0F * S, var22 - 20.0F * S, var6, var7.legGlow.getValue());
         } else {
            this.drawCosmeticToggle(var2, "След", var20 + 10.0F * S, var21 + 10.0F * S, var22 - 20.0F * S, var6, var7.trail.getValue());
            this.drawCosmeticToggle(var2, "Частицы", var20 + 10.0F * S, var21 + 36.0F * S, var22 - 20.0F * S, var6, var7.particles.getValue());
            this.drawCosmeticToggle(var2, "Модель: " + var7.model.getValue(), var20 + 10.0F * S, var21 + 62.0F * S, var22 - 20.0F * S, var6, true);
            var2.draw("Цвет аксессуаров", var20 + 10.0F * S, var21 + 96.0F * S, 6.5F * S, ColorUtils.getColor(255, var6 * 0.55F));
            DrawUtils.Shape.rect(
               var20 + 10.0F * S, var21 + 108.0F * S, var22 - 20.0F * S, 10.0F * S, ColorUtils.replAlpha(var7.color.getValue(), var6), 4.0F * S
            );
         }
      }
   }

   private void drawCosmeticToggle(FontHelper var1, String var2, float var3, float var4, float var5, float var6, boolean var7) {
      DrawUtils.Shape.rect(var3, var4, var5, 20.0F * S, ColorUtils.getColor(0, var6 * (var7 ? 0.24F : 0.12F)), 5.0F * S);
      DrawUtils.Shape.outline(
         var3, var4, var5, 20.0F * S, 0.5F * S, ColorUtils.replAlpha(ColorUtils.client(), var6 * (var7 ? 0.8F : 0.18F)), 5.0F * S
      );
      var1.draw(var2, var3 + 7.0F * S, var4 + 6.0F * S, 6.5F * S, ColorUtils.getColor(255, var6 * (var7 ? 0.85F : 0.45F)));
      var1.draw(
         var7 ? "ON" : "OFF",
         var3 + var5 - 25.0F * S,
         var4 + 6.0F * S,
         5.5F * S,
         ColorUtils.replAlpha(var7 ? ColorUtils.client() : ColorUtils.getColor(255), var6 * 0.7F)
      );
   }

   private void renderModelViewer(GuiGraphicsExtractor var1, float var2, float var3, float var4) {
      if (this.active == ModuleCategory.COSMETICS) {
         this.modelViewerAnim.run(this.modelViewerOpen ? 1.0 : 0.0, 0.3F, EasingFunctions.SINE_OUT, true);
         this.modelViewerAnim.update();
         float var5 = RenderMathUtils.clamp(this.modelViewerAnim.get(), 0.0F, 1.0F);
         if (!(var5 <= 0.01F)) {
            FontHelper var6 = FontRegistry.sf_regular;
            float var7 = 190.0F * S;
            float var8 = 280.0F * S;
            float var9 = 14.0F * S;
            float var10 = var2 - var9 - var7 + (1.0F - var5) * (var7 + 60.0F * S);
            float var11 = (var3 - var8) / 2.0F;
            float var12 = var4 * var5;
            this.drawClickGuiSurface(var10, var11, var7, var8, var12, 8.0F * S);
            DrawUtils.Shape.outline(
               var10, var11, var7, var8, 0.5F * S, ColorUtils.replAlpha(ColorUtils.client(), var12 * 0.45F), 8.0F * S
            );
            var6.draw("Просмотр модели", var10 + 12.0F * S, var11 + 12.0F * S, 8.5F * S, ColorUtils.getColor(255, var12 * 0.92F));
            float var13 = var10 + 10.0F * S;
            float var14 = var11 + 30.0F * S;
            float var15 = var7 - 20.0F * S;
            float var16 = 150.0F * S;
            DrawUtils.Shape.rect(var13, var14, var15, var16, ColorUtils.getColor(0, var12 * 0.16F), 7.0F * S);
            DrawUtils.Shape.outline(
               var13, var14, var15, var16, 0.5F * S, ColorUtils.replAlpha(ColorUtils.client(), var12 * 0.28F), 7.0F * S
            );
            if (mc.player != null && var1 != null) {
               int var17 = Math.round(var13 + var15 * 0.5F);
               int var18 = Math.round(Math.min(var15 - 24.0F * S, var16 - 24.0F * S));
               int var19 = Math.round(var14 + var16 * 0.52F);
               int var20 = var19 - var18 / 2;
               int var21 = var19 + var18 / 2;
               float var22 = (float)Math.tan(Math.toRadians((double)(this.modelViewerYaw / 20.0F)));
               float var23 = (float)Math.tan(Math.toRadians((double)(this.modelViewerPitch / 20.0F)));
               float var24 = (float)var17 - var22 * 40.0F;
               float var25 = (float)var19 + var23 * 40.0F;
               CosmeticsModule.setPreviewRendering(true);
               CosmeticsModule.setViewerRendering(true);

               try {
                  var1.pose().pushMatrix();
                  InventoryScreen.extractEntityInInventoryFollowsMouse(
                     var1, var17 - var18 / 2, var20, var17 + var18 / 2, var21, Math.max(18, var18 / 2), var24, var25, 0.0F, mc.player
                  );
                  var1.pose().popMatrix();
               } finally {
                  CosmeticsModule.setViewerRendering(false);
                  CosmeticsModule.setPreviewRendering(false);
               }
            }

            var6.draw("Зажми ЛКМ на модели и потяни", var10 + 10.0F * S, var11 + var8 - 15.0F * S, 5.5F * S, ColorUtils.getColor(255, var12 * 0.35F));
         }
      }
   }

   private void renderModelViewerButton(float var1, float var2, float var3) {
      if (this.active == ModuleCategory.COSMETICS) {
         float var4 = 12.0F * S;
         float var5 = var1 / 2.0F - 210.0F * S;
         float var6 = var2 / 2.0F - 140.0F * S;
         float var7 = var5 + 460.0F * S - 22.0F * S;
         float var8 = var6 + 10.0F * S;
         boolean var9 = RenderMathUtils.isHovered((float)this.lastMouseX, (float)this.lastMouseY, var7, var8, var4, var4);
         this.modelViewerBtnAnim.run(!var9 && !this.modelViewerOpen ? 0.0 : 1.0, 0.18F, EasingFunctions.QUAD_OUT, true);
         this.modelViewerBtnAnim.update();
         float var10 = RenderMathUtils.clamp(this.modelViewerBtnAnim.get(), 0.0F, 1.0F);
         this.drawGifIconCentered(
            "eye",
            "gif:modelviewer",
            var9 || this.modelViewerOpen,
            var7 + var4 / 2.0F,
            var8 + var4 / 2.0F,
            var4,
            ColorUtils.replAlpha(ColorUtils.client(), var3 * (0.55F + 0.45F * var10))
         );
      }
   }

   private boolean handleModelViewerClick(float var1, float var2, int var3, float var4, float var5) {
      if (this.active != ModuleCategory.COSMETICS) {
         return false;
      } else {
         float var6 = 12.0F * S;
         float var7 = var4 / 2.0F - 210.0F * S;
         float var8 = var5 / 2.0F - 140.0F * S;
         float var9 = var7 + 460.0F * S - 22.0F * S;
         float var10 = var8 + 10.0F * S;
         if (RenderMathUtils.isHovered(var1, var2, var9, var10, var6, var6) && var3 == 0) {
            this.modelViewerOpen = !this.modelViewerOpen;
            GuiSounds.expand(this.modelViewerOpen);
            return true;
         } else if (!this.modelViewerOpen) {
            return false;
         } else {
            float var11 = RenderMathUtils.clamp(this.modelViewerAnim.get(), 0.0F, 1.0F);
            if (var11 < 0.5F) {
               return false;
            } else {
               float var12 = 190.0F * S;
               float var13 = 280.0F * S;
               float var14 = 14.0F * S;
               float var15 = var4 - var14 - var12 + (1.0F - var11) * (var12 + 60.0F * S);
               float var16 = (var5 - var13) / 2.0F;
               if (!RenderMathUtils.isHovered(var1, var2, var15, var16, var12, var13)) {
                  return false;
               } else {
                  if (var3 == 0) {
                     float var17 = var15 + 10.0F * S;
                     float var18 = var16 + 30.0F * S;
                     float var19 = var12 - 20.0F * S;
                     float var20 = 150.0F * S;
                     if (RenderMathUtils.isHovered(var1, var2, var17, var18, var19, var20)) {
                        this.modelViewerDragging = true;
                        this.modelViewerLastX = var1;
                        this.modelViewerLastY = var2;
                        return true;
                     }
                  }

                  return true;
               }
            }
         }
      }
   }

   private boolean handleCosmeticsClick(float var1, float var2, int var3, float var4, float var5, float var6) {
      if (var3 != 0) {
         return false;
      } else {
         CosmeticsModule var7 = CosmeticsModule.getInstance();
         if (var7 == null) {
            return false;
         } else {
            float var8 = var4 + 6.0F * S + 36.0F * S + 140.0F * S + 6.0F * S;
            float var9 = var5 + 6.0F * S + 26.0F * S;
            float var10 = 460.0F * S - (6.0F * S + 36.0F * S + 6.0F * S + 140.0F * S + 6.0F * S);
            float var11 = var6 - 12.0F * S - 26.0F * S;
            float var12 = var9 + 40.0F * S;
            float var13 = 5.0F * S;
            float var14 = (var10 - 24.0F * S - var13 * 3.0F) / 4.0F;
            if (RenderMathUtils.isHovered(var1, var2, var8 + 12.0F * S, var12, var10 - 24.0F * S, 20.0F * S)) {
               this.cosmeticsTab = Mth.clamp((int)((var1 - (var8 + 12.0F * S)) / (var14 + var13)), 0, 3);
               GuiSounds.expand(true);
               return true;
            } else {
               float var15 = var8 + 12.0F * S;
               float var16 = var12 + 28.0F * S;
               float var17 = var10 - 24.0F * S;
               float var18 = var15 + 10.0F * S;
               float var19 = var17 - 20.0F * S;
               if (this.cosmeticsTab == 0) {
                  if (RenderMathUtils.isHovered(var1, var2, var18, var16 + 10.0F * S, var19, 20.0F * S)) {
                     var7.hat.set(!var7.hat.getValue());
                  } else {
                     if (!RenderMathUtils.isHovered(var1, var2, var18, var16 + 36.0F * S, var19, 20.0F * S)) {
                        return false;
                     }

                     var7.halo.set(!var7.halo.getValue());
                  }
               } else if (this.cosmeticsTab == 1) {
                  if (RenderMathUtils.isHovered(var1, var2, var18, var16 + 10.0F * S, var19, 20.0F * S)) {
                     var7.cape.set(!var7.cape.getValue());
                  } else {
                     if (!RenderMathUtils.isHovered(var1, var2, var18, var16 + 36.0F * S, var19, 20.0F * S)) {
                        return false;
                     }

                     var7.bodyGlow.set(!var7.bodyGlow.getValue());
                  }
               } else if (this.cosmeticsTab == 2) {
                  if (RenderMathUtils.isHovered(var1, var2, var18, var16 + 10.0F * S, var19, 20.0F * S)) {
                     var7.boots.set(!var7.boots.getValue());
                  } else {
                     if (!RenderMathUtils.isHovered(var1, var2, var18, var16 + 36.0F * S, var19, 20.0F * S)) {
                        return false;
                     }

                     var7.legGlow.set(!var7.legGlow.getValue());
                  }
               } else if (RenderMathUtils.isHovered(var1, var2, var18, var16 + 10.0F * S, var19, 20.0F * S)) {
                  var7.trail.set(!var7.trail.getValue());
               } else {
                  if (!RenderMathUtils.isHovered(var1, var2, var18, var16 + 36.0F * S, var19, 20.0F * S)) {
                     if (RenderMathUtils.isHovered(var1, var2, var18, var16 + 62.0F * S, var19, 20.0F * S)) {
                        int var20 = (var7.model.values.indexOf(var7.model.getValue()) + 1) % var7.model.values.size();
                        var7.model.set(var7.model.values.get(var20));
                        GuiSounds.toggle(true);
                        return true;
                     }

                     return false;
                  }

                  var7.particles.set(!var7.particles.getValue());
               }

               GuiSounds.toggle(true);
               return true;
            }
         }
      }
   }

   private ClickGuiModule clickGui() {
      return ru.white.MoluchClient.get().moduleManager().get(ClickGuiModule.class);
   }

   private void spawnParticle(int var1, int var2) {
      if (System.currentTimeMillis() - this.lastParticle >= this.particleDelay) {
         this.lastParticle = System.currentTimeMillis();
         this.particleDelay = 70L + (long)(Math.random() * 90.0);
         if (this.particles.size() <= 60) {
            this.particles
               .add(
                  new ClickGuiScreen.MoluchClient(
                     (float)(Math.random() * (double)var1), (float)(Math.random() * (double)var2)
                  )
               );
         }
      }
   }

   private static float smoothstep(float var0, float var1, float var2) {
      float var3 = Mth.clamp((var2 - var0) / (var1 - var0), 0.0F, 1.0F);
      return var3 * var3 * (3.0F - 2.0F * var3);
   }

   private void renderParticles(float var1) {
      for (int var2 = this.particles.size() - 1; var2 >= 0; var2--) {
         ClickGuiScreen.MoluchClient var3 = this.particles.get(var2);
         float var4 = var3.progress();
         if (var4 >= 1.0F) {
            this.particles.remove(var2);
         } else {
            float var5 = 1.0F - (1.0F - var4) * (1.0F - var4) * (1.0F - var4);
            float var6 = var3.maxRadius * var5 * S;
            if (!(var6 < 0.4F)) {
               float var7 = smoothstep(0.0F, 0.18F, var4) * (1.0F - smoothstep(0.45F, 1.0F, var4));
               float var8 = var7 * var1 * 0.75F;
               if (!(var8 < 0.004F)) {
                  float var9 = 1.1F + 2.6F * (1.0F - var5);
                  float var10 = var3.y - var3.drift * var5 * S;
                  DrawUtils.Shape.outline(
                     var3.x - var6, var10 - var6, var6 * 2.0F, var6 * 2.0F, var9, ColorUtils.replAlpha(ColorUtils.client(), var8), var6
                  );
               }
            }
         }
      }
   }

   private void drawScanLines(int var1, int var2, float var3) {
      if (!(var3 <= 0.01F)) {
         this.scanLinesPipeline.draw((float)var1, (float)var2, var3 * 0.18F, ColorUtils.getColor(255), 4.0F * S, 1.0F, 50.0F, 3000.0F, 100.0F);
      }
   }

   private float descHeight(FontHelper var1, String var2) {
      return this.descHeights.computeIfAbsent(var2 + "_" + S, var2x -> var1.getWrappedHeight(var2, 125.0F * S, 6.0F * S));
   }

   private float smooth(String var1, float var2) {
      float[] var3 = this.smoothVals.computeIfAbsent(var1, var1x -> new float[]{var2});
      var3[0] += (var2 - var3[0]) * 0.2F;
      return var3[0];
   }

   private float visAnim(Module var1, Setting<?> var2) {
      AnimationEasing var3 = this.visAnims.computeIfAbsent(var2, var0 -> new EaseOutQuad(300, 1.0));
      var3.setDirection(var2.getVisible().get() ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
      return var3.getOutput();
   }

   private float chipsHeight(Iterable<String> var1, float var2) {
      FontHelper var3 = FontRegistry.sf_regular;
      float var4 = 0.0F;
      float var5 = 0.0F;

      for (String var7 : var1) {
         float var8 = var3.getWidth(var7, 6.0F * S) + 8.0F * S;
         if (var4 + var8 > var2 && var4 > 0.0F) {
            var4 = 0.0F;
            var5 += 12.0F * S;
         }

         var4 += var8 + 3.0F * S;
      }

      return var5 + 10.0F * S;
   }

   private float chipsHeight(Setting<?> var1, Iterable<String> var2, float var3) {
      float[] var4 = this.chipsHeights.get(var1);
      if (var4 != null && var4[0] == var3) {
         return var4[1];
      } else {
         float var5 = this.chipsHeight(var2, var3);
         this.chipsHeights.put(var1, new float[]{var3, var5});
         return var5;
      }
   }

   private float modeChipsHeight(ModeSetting var1, float var2) {
      return this.chipsHeight(var1, var1.values, var2);
   }

   private float multiChipsHeight(MultiBoolSetting var1, float var2) {
      float[] var3 = this.chipsHeights.get(var1);
      return var3 != null && var3[0] == var2 ? var3[1] : this.chipsHeight(var1, this.multiNames(var1), var2);
   }

   private String query() {
      return searchQuery.trim().toLowerCase();
   }

   private boolean searching() {
      return !this.query().isEmpty();
   }

   private boolean moduleVisible(Module var1) {
      if (var1.isHidden()) {
         return false;
      } else {
         String var2 = this.query();
         return var2.isEmpty()
            ? var1.getCategory() == this.active
            : var1.getName().toLowerCase().contains(var2)
               || var1.getBigName().toLowerCase().contains(var2)
               || var1.getDesc().toLowerCase().contains(var2)
               || var1.getCategory().getName().toLowerCase().contains(var2);
      }
   }

   private int searchResults() {
      int var1 = 0;

      for (Module var3 : ru.white.MoluchClient.get().moduleManager().values()) {
         if (this.moduleVisible(var3)) {
            var1++;
         }
      }

      return var1;
   }

   private void searchChanged() {
      this.searchTypeTime = System.currentTimeMillis();
      this.scrollTarget = 0.0F;
   }

   private void clearSearch() {
      if (!searchQuery.isEmpty()) {
         searchQuery = "";
         this.searchChanged();
      }
   }

   private void updateTextInput() {
      if (searchActive || this.panelInputActive || this.renameActive || this.activeString != null) {
         mc.textInputManager().startTextInput(this);
      } else {
         mc.textInputManager().stopTextInput(this);
      }
   }

   private List<String> multiNames(MultiBoolSetting var1) {
      ArrayList var2 = new ArrayList();

      for (BoolSetting var4 : var1.getValues()) {
         var2.add(var4.getName());
      }

      return var2;
   }

   protected void init() {
      this.exit = false;
      searchActive = false;
      this.searchTypeTime = System.currentTimeMillis();
      this.bindingModule = null;
      this.panelInputActive = false;
      this.panelInputBuffer = "";
      this.renameActive = false;
      this.renameBuffer = "";
      this.renameTarget = null;
      GuiSounds.open();
      BackgroundMusic.start(0.15F);
      this.glomalAnim.run(1.0, 0.25, EasingFunctions.SINE_OUT);
      selectedTheme = ru.white.MoluchClient.get().guiManager().getCurrentTheme();
      preSelectedTheme = ru.white.MoluchClient.get().guiManager().getCurrentTheme();
      themes = ThemeManager.get().getThemes().toArray(Theme[]::new);
      this.updateTextInput();
   }

   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
   }

   private void loadGif() {
      if (this.gif == null) {
         try {
            Optional var1 = mc.getResourceManager().getResource(Identifier.fromNamespaceAndPath("client", "textures/gui.gif"));
            if (var1.isPresent()) {
               try (InputStream var2 = ((Resource)var1.get()).open()) {
                  this.gif = new AnimatedGifRenderer(var2);
               }
            }
         } catch (Exception var7) {
            var7.printStackTrace();
         }
      }
   }

   private void loadEmptySettingsGif() {
      if (this.emptySettingsGif == null) {
         try {
            Optional var1 = mc.getResourceManager().getResource(Identifier.fromNamespaceAndPath("client", "textures/tenor.gif"));
            if (var1.isPresent()) {
               try (InputStream var2 = ((Resource)var1.get()).open()) {
                  this.emptySettingsGif = new AnimatedGifRenderer(var2);
               }
            }
         } catch (Exception var7) {
            var7.printStackTrace();
         }
      }
   }

   private AnimatedGifRenderer uiGif(String var1) {
      AnimatedGifRenderer var2 = "friends".equals(var1) ? this.loadUiGif("friend") : null;
      AnimatedGifRenderer var3 = this.loadUiGif(var1);
      return var3 != null ? var3 : var2;
   }

   private AnimatedGifRenderer loadUiGif(String var1) {
      String var2 = "textures/ui/" + var1 + ".gif";
      String var3 = "textures/ui/" + var1 + ".png";
      if (this.missingGifs.contains(var2) && this.missingGifs.contains(var3)) {
         return null;
      } else {
         AnimatedGifRenderer var4 = this.uiGifs.get(var3);
         if (var4 != null) {
            return var4;
         } else {
            var4 = this.uiGifs.get(var2);
            if (var4 != null) {
               return var4;
            } else {
               try {
                  Optional var5 = mc.getResourceManager().getResource(Identifier.fromNamespaceAndPath("client", var3));
                  if (var5.isPresent()) {
                     try (InputStream var6 = ((Resource)var5.get()).open()) {
                        BufferedImage var7 = ImageIO.read(var6);
                        if (var7 != null) {
                           AnimatedGifRenderer var20 = AnimatedGifRenderer.ofStatic(var7);
                           this.uiGifs.put(var3, var20);
                           return var20;
                        }
                     }
                  }
               } catch (Exception var15) {
                  var15.printStackTrace();
               }

               try {
                  Optional var17 = mc.getResourceManager().getResource(Identifier.fromNamespaceAndPath("client", var2));
                  if (var17.isPresent()) {
                     AnimatedGifRenderer var8;
                     try (InputStream var18 = ((Resource)var17.get()).open()) {
                        AnimatedGifRenderer var19 = new AnimatedGifRenderer(var18, true, true);
                        this.uiGifs.put(var2, var19);
                        var8 = var19;
                     }

                     return var8;
                  }
               } catch (Exception var13) {
                  var13.printStackTrace();
               }

               this.missingGifs.add(var2);
               this.missingGifs.add(var3);
               return null;
            }
         }
      }
   }

   private void drawGifIcon(String var1, String var2, boolean var3, float var4, float var5, float var6, int var7) {
      AnimatedGifRenderer var8 = this.uiGif(var1);
      if (var8 != null && var8.isLoaded()) {
         Identifier var9;
         if (var3) {
            if (this.playingGifs.add(var2)) {
               var8.reset();
            }

            var9 = var8.currentFrame();
         } else {
            this.playingGifs.remove(var2);
            var9 = var8.firstFrame();
         }

         if (var9 != null) {
            DrawUtils.Texture.texture(var9, var4, var5, var6, var6, var7);
         }
      } else {
         this.playingGifs.remove(var2);
      }
   }

   private void drawGifIconCentered(String var1, String var2, boolean var3, float var4, float var5, float var6, int var7) {
      this.drawGifIcon(var1, var2, var3, var4 - var6 / 2.0F, var5 - var6 / 2.0F, var6, var7);
   }

   private static String categoryGifName(ModuleCategory var0) {
      return switch (var0) {
         case COMBAT -> "combat";
         case MOVEMENT -> "movement";
         case PLAYER -> "player";
         case OTHER -> "misc";
         case RENDER -> "render";
         default -> null;
      };
   }

   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      this.closeCheck();
      this.updateTextInput();
      this.glomalAnim.update();
      var2 = (int)((float)var2 / this.scaleFix);
      var3 = (int)((float)var3 / this.scaleFix);
      this.lastMouseX = (double)var2;
      this.lastMouseY = (double)var3;
   }

   public void renderOverlay(GuiGraphicsExtractor var1, DeltaTracker var2) {
      ClickGuiModule var3 = this.clickGui();
      this.renderOverlayContent(var1, var2);
   }

   private void renderOverlayContent(GuiGraphicsExtractor var1, DeltaTracker var2) {
      float var3 = 2.0F;
      float var4 = (float)mc.getWindow().getGuiScale();
      this.scaleFix = var3 / var4;
      int var5 = (int)((float)mc.getWindow().getGuiScaledWidth() / this.scaleFix);
      int var6 = (int)((float)mc.getWindow().getGuiScaledHeight() / this.scaleFix);
      float var7 = this.glomalAnim.get();
      if (var1 != null) {
         var1.pose().pushMatrix();
      }

      Render2D.beginOverlay();
      GuiEditor var8 = GuiEditorRegistry.active();
      if (var8 != null) {
         ScreenBlur.capture(3);
         float var103 = (float)(mc.mouseHandler.getScaledXPos(mc.getWindow()) / (double)this.scaleFix);
         float var104 = (float)(mc.mouseHandler.getScaledYPos(mc.getWindow()) / (double)this.scaleFix);
         var8.render((float)var5, (float)var6, var103, var104, var7);
         Render2D.endOverlay();
         if (var1 != null) {
            var1.pose().popMatrix();
         }
      } else {
         if (this.effect("Серый фон")) {
            this.grayscalePipeline.draw(var7);
         }

         ClickGuiModule var9 = this.clickGui();
         if (this.effect("Затемнять фон")) {
            DrawUtils.Texture.texture(
               Identifier.fromNamespaceAndPath("client", "textures/frame/background.png"),
               0.0F,
               0.0F,
               (float)var5,
               (float)var6,
               ColorUtils.multAlpha(ColorUtils.client(), var7 * 0.22F)
            );
         }

         float var10 = (float)(mc.mouseHandler.getScaledXPos(mc.getWindow()) / (double)this.scaleFix);
         float var11 = (float)(mc.mouseHandler.getScaledYPos(mc.getWindow()) / (double)this.scaleFix);
         if (this.effect("Шейдер")) {
            int var12 = ColorUtils.client();
            this.raysPipeline
               .draw(
                  var7,
                  ColorUtils.replAlpha(ColorUtils.multDark(var12, 0.5F), 0.9F * var7),
                  ColorUtils.replAlpha(var12, 0.9F * var7),
                  0.1F,
                  0.08F,
                  0.26F
               );
         }

         if (this.effect("Точки")) {
            this.halftonePipeline.draw((float)var5, (float)var6, var10, var11, var7 * 0.1F, ColorUtils.getColor(255), 6.0F, 0.7F, 3.0F, 100.0F);
         }

         if (this.effect("Скан линии")) {
            this.drawScanLines(var5, var6, var7);
         }

         if (this.effect("Свечение")) {
            int var105 = ColorUtils.replAlpha(ColorUtils.client(), var7 * 0.5F);
            DrawUtils.Texture.texture(
               Identifier.fromNamespaceAndPath("client", "textures/effects/circles_effect.png"), 0.0F, 30.0F - 30.0F * var7, (float)var5, (float)var6, var105
            );
            DrawUtils.Texture.texture(
               Identifier.fromNamespaceAndPath("client", "textures/effects/top_glow.png"), 0.0F, -30.0F + 30.0F * var7, (float)var5, (float)var6, var105
            );
            if (!this.exit && var7 > 0.01F && var7 < 0.99F) {
               float var13 = (var7 > 0.5F ? 1.0F - var7 : var7) * 2.0F;
               float var14 = (float)var5 / 1.75F * var7;
               float var15 = (float)var5 / 2.0F;
               float var16 = (float)var6 / 2.0F;
               DrawUtils.Shape.rect(
                  var15 - var14, var16 - var14, var14 * 2.0F, var14 * 2.0F, ColorUtils.getColor(255, 0.2F * var13), var14
               );
               DrawUtils.Shape.glow(
                  var15 - var14,
                  var16 - var14,
                  var14 * 2.0F,
                  var14 * 2.0F,
                  ColorUtils.replAlpha(ColorUtils.client(), 0.15F * var13),
                  var14,
                  12.0F,
                  1.0F
               );
            }
         }

         if (this.effect("Частицы")) {
            this.spawnParticle(var5, var6);
            this.renderParticles(var7);
         } else if (!this.particles.isEmpty()) {
            this.particles.clear();
         }

         ScreenBlur.capture(3);
         this.renderModelViewer(var1, (float)var5, (float)var6, var7);
         S = ru.white.MoluchClient.get().moduleManager().get(ClickGuiModule.class).size.getValue();
         float var106 = 460.0F * S;
         float var107 = 280.0F * S;
         float var108 = (float)var5 / 2.0F - var106 / 2.0F;
         float var109 = (float)var6 / 2.0F - var107 / 2.0F + (this.exit ? 60.0F * S - 60.0F * S * var7 : -60.0F * S + 60.0F * S * var7);
         FontHelper var110 = FontRegistry.sf_regular;
         FontHelper var17 = FontRegistry.sf_regular;
         FontHelper var18 = FontRegistry.icon;
         FontHelper var19 = FontRegistry.gui;
         float var20 = 20.0F * S;
         boolean var21 = Arrays.stream(themes).anyMatch(var0 -> !var0.builtin);
         float var22 = (22.0F + (float)themes.length * 14.0F) * S;
         float var23 = var108 + 6.0F * S;
         float var24 = var109 - 5.0F * S - var20;
         DrawUtils.Shape.glow(
            var23, var24, var22, var20 - 0.5F * S, ColorUtils.getColor(0, 0.15F * var7), 7.5F * S, 15.0F, 1.0F
         );
         this.drawClickGuiSurface(var23, var24, var22, var20, var7, 7.5F * S);
         float var25 = var108 + 12.5F * S;
         float var26 = var24 + 6.0F * S;
         boolean var27 = false;

         for (Theme var31 : themes) {
            if (!var31.builtin && !var27) {
               DrawUtils.Shape.rect(
                  var25 - 3.0F * S, var26 - 1.0F * S, 1.0F * S, 10.0F * S, ColorUtils.getColor(255, var7 * 0.18F), 0.5F * S
               );
               var27 = true;
            }

            var31.animation.setDirection(var31 == selectedTheme ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
            float var32 = var31.animation.getOutput();
            int var33 = var31.get(0);
            DrawUtils.Shape.rect(
               var25 + 0.75F * S * var32,
               var26 + 0.75F * S * var32,
               8.0F * S - 1.5F * S * var32,
               8.0F * S - 1.5F * S * var32,
               ColorUtils.replAlpha(var33, (0.5F + 0.5F * var32) * var7),
               8.0F * S
            );
            DrawUtils.Shape.outline(
               var25 - 0.5F * S * var32,
               var26 - 0.5F * S * var32,
               8.0F * S + 1.0F * S * var32,
               8.0F * S + 1.0F * S * var32,
               0.25F * S,
               ColorUtils.replAlpha(var33, 1.0F * var32 * var7),
               8.0F * S
            );
            DrawUtils.Shape.glow(
               var25 + 0.75F * S * var32,
               var26 + 0.75F * S * var32,
               8.0F * S - 1.5F * S * var32,
               8.0F * S - 1.5F * S * var32,
               ColorUtils.replAlpha(var33, 0.1F * var32 * var7),
               8.0F * S,
               7.0F,
               1.0F
            );
            var25 += 14.0F * S;
         }

         if (ThemeManager.get().canCreate()) {
            int var111 = ColorUtils.replAlpha(ThemeColors.getTextColor(), 0.75F * var7);
            DrawUtils.Shape.outline(var25, var26, 8.0F * S, 8.0F * S, 0.7F * S, var111, 4.0F * S);
            DrawUtils.Shape.rect(var25 + 2.0F * S, var26 + 3.5F * S, 4.0F * S, 1.0F * S, var111, 0.5F * S);
            DrawUtils.Shape.rect(var25 + 3.5F * S, var26 + 2.0F * S, 1.0F * S, 4.0F * S, var111, 0.5F * S);
            this.renderThemeCreator(var108 + var106 + 12.0F * S, var109 + 6.0F * S, var7);
         }

         DrawUtils.Shape.glow(
            var108, var109, var106, var107 - 0.5F * S, ColorUtils.getColor(0, 0.15F * var7), 8.0F * S, 15.0F, 1.0F
         );
         this.drawClickGuiSurface(var108, var109, var106, var107, var7, 8.0F * S);
         DrawUtils.Shape.glow(
            var108 + 6.0F * S, var109 + 6.0F * S, 30.0F * S, var107 - 12.0F * S, ColorUtils.getColor(0, 0.04F * var7), 6.0F * S, 8.0F, 1.0F
         );
         DrawUtils.Shape.rect(
            var108 + 6.0F * S, var109 + 6.0F * S, 30.0F * S, var107 - 12.0F * S, ColorUtils.getColor(0, 0.15F * var7), 6.0F * S
         );
         float var112 = var108 + 6.0F * S;
         float var113 = var109 + 6.0F * S;
         float var114 = 0.0F;

         for (ModuleCategory var34 : ModuleCategory.values()) {
            if (this.categoryAvailable(var34)) {
               var114 += 20.0F * S;
            }
         }

         var114 += 54.0F * S;
         float var117 = var109 + var107 / 2.0F - var114 / 2.0F;

         for (ModuleCategory var35 : ModuleCategory.values()) {
            if (this.categoryAvailable(var35)) {
               var35.alphaS.setDirection(this.active == var35 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
               float var36 = var35.alphaS.getOutput();
               AnimationEasing var37 = var35.alphaS2;
               boolean var38 = RenderMathUtils.isHovered(
                  (float)this.lastMouseX, (float)this.lastMouseY, var112 + 30.0F * S / 2.0F - 16.0F * S / 2.0F, var117, 16.0F * S, 16.0F * S
               );
               var37.setDirection(var38 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
               float var39 = var37.getOutput();
               String var40 = var35.getIcon();
               DrawUtils.Shape.outline(
                  var112 + 30.0F * S / 2.0F - 16.0F * S / 2.0F - 1.0F * S * var36 + 1.0F * S,
                  var117 - 1.0F * S * var36 + 1.0F * S,
                  16.0F * S + 2.0F * S * var36 - 2.0F * S,
                  16.0F * S + 2.0F * S * var36 - 2.0F * S,
                  0.5F * S,
                  ColorUtils.replAlpha(ColorUtils.client(), var7 * var36),
                  5.0F * S
               );
               DrawUtils.Shape.glow(
                  var112 + 30.0F * S / 2.0F - 12.0F * S / 2.0F + 5.8F * S,
                  var117 + 7.8F * S,
                  0.1F * S,
                  0.1F * S,
                  ColorUtils.replAlpha(ColorUtils.client(), var7 * var39 * 0.15F * var36),
                  8.0F * S,
                  9.0F,
                  1.0F
               );
               String var41 = categoryGifName(var35);
               if (var41 != null && this.uiGif(var41) != null) {
                  this.drawGifIconCentered(
                     var41,
                     "gif:cat:" + var35.name(),
                     var38,
                     var112 + 30.0F * S / 2.0F,
                     var117 + 8.0F * S,
                     12.0F * S,
                     ColorUtils.replAlpha(ColorUtils.client(), var7 * (0.45F + 0.55F * Math.max(var39, var36)))
                  );
               } else {
                  FontRegistry.nightix_2
                     .drawCentered(
                        var40,
                        var112 + 30.0F * S / 2.0F,
                        var117 + 4.5F * S,
                        8.0F * S,
                        ColorUtils.multAlpha(
                           ColorUtils.overCol(ColorUtils.getColor(255, 0.15F * var7 + 0.5F * var39), ColorUtils.client(), var36),
                           var7
                        )
                     );
               }

               String var42 = var35.getName();
               float var43 = 16.0F * S - 16.0F * S * var39;
               DrawUtils.Shape.glow(
                  var112 - var110.getWidth(var42, 8.0F * S) - 4.0F * S + var43,
                  var117 + 7.0F * S - 6.0F * S,
                  7.0F * S + var110.getWidth(var42, 8.0F * S),
                  14.0F * S,
                  ColorUtils.multAlpha(ColorUtils.getColor(0), var7 * var39 * 0.1F),
                  4.0F * S,
                  6.0F,
                  1.0F
               );
               DrawUtils.Blur.blur(
                  var112 - var110.getWidth(var42, 8.0F * S) - 4.0F * S + var43,
                  var117 + 7.0F * S - 6.0F * S,
                  7.0F * S + var110.getWidth(var42, 8.0F * S),
                  14.0F * S,
                  var7 * var39,
                  4.0F * S,
                  ColorUtils.multAlpha(ColorUtils.background(), var7 * var39 * 0.2F)
               );
               var110.draw(
                  var42,
                  var112 - var110.getWidth(var42, 8.0F * S) + var43,
                  var117 + 9.0F * S - 6.0F * S,
                  8.0F * S,
                  ColorUtils.getColor(200, var7 * var39)
               );
               var117 += 20.0F * S;
            }
         }

         DrawUtils.Shape.rect(
            var112 + 8.0F * S, var117 + 6.0F * S, 14.0F * S, 1.0F * S, ColorUtils.getColor(255, var7 * 0.12F), 0.5F * S
         );
         var117 += 14.0F * S;

         for (ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli var130 : SIDE_PANELS) {
            this.drawSideRailButton(this.chipAnim("side:rail:" + var130), var130, var112 + 30.0F * S / 2.0F - 16.0F * S / 2.0F, var117, var7);
            var117 += 20.0F * S;
         }

         float var122 = var108 + 6.0F * S + 36.0F * S;
         float var126 = var109 + 6.0F * S;
         boolean var129 = RenderMathUtils.isHovered((float)this.lastMouseX, (float)this.lastMouseY, var122, var126, 140.0F * S, 20.0F * S);
         animation3.setDirection(!var129 && !searchActive ? EasingDirection.BACKWARDS : EasingDirection.FORWARDS);
         this.animSearchFocus.setDirection(searchActive ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
         this.animSearchText.setDirection(!searchQuery.isEmpty() ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
         float var131 = animation3.getOutput();
         float var132 = this.animSearchFocus.getOutput();
         float var133 = this.animSearchText.getOutput();
         DrawUtils.Shape.glow(
            var122, var126, 140.0F * S, 20.0F * S, ColorUtils.getColor(0, 0.04F * var7), 6.0F * S, 8.0F, 1.0F
         );
         DrawUtils.Shape.rect(
            var122,
            var126,
            140.0F * S,
            20.0F * S,
            ColorUtils.overCol(ColorUtils.getColor(0, 0.15F * var7), ColorUtils.getColor(25, 0.3F * var7), Math.max(var131, var132)),
            6.0F * S
         );
         DrawUtils.Shape.outline(
            var122, var126, 140.0F * S, 20.0F * S, 0.5F * S, ColorUtils.replAlpha(ColorUtils.client(), var7 * var132), 6.0F * S
         );
         this.drawGifIconCentered(
            "poisk",
            "gif:search",
            var129 || searchActive,
            var122 + 10.0F * S,
            var126 + 10.0F * S,
            9.0F * S,
            ColorUtils.replAlpha(ColorUtils.client(), var7 * (0.45F + 0.55F * Math.max(var131, var132)))
         );
         float var134 = var122 + 6.5F * S + 11.0F * S;
         float var135 = 140.0F * S - (var134 - var122) - 8.0F * S;
         float var136 = Math.max(var133, var132);
         if (var136 < 0.99F) {
            var17.draw(
               "Search",
               var134,
               var126 + 5.5F * S + 4.0F * S * var136,
               7.0F * S,
               ColorUtils.getColor(255, var7 * (1.0F - var136) * (0.3F + 0.5F * var131))
            );
         }

         if (var133 > 0.01F) {
            var17.drawFadingTextReverse(
               searchQuery,
               var134,
               var126 + 5.5F * S - 4.0F * S * (1.0F - var133),
               var135,
               ColorUtils.getColor(255, var7 * var133 * (0.5F + 0.5F * Math.max(var131, var132))),
               7.0F * S
            );
         }

         boolean var137 = System.currentTimeMillis() - this.searchTypeTime < 500L;
         float var138 = var132 * (!var137 && System.currentTimeMillis() / 500L % 2L != 0L ? 0.0F : 1.0F);
         float var139 = this.smooth("search:caret", var138);
         float var44 = this.smooth("search:caretx", var134 + Math.min(var17.getWidth(searchQuery, 7.0F * S), var135) + 1.5F * S);
         DrawUtils.Shape.rect(
            var44, var126 + 6.5F * S, 0.6F * S, 6.5F * S, ColorUtils.replAlpha(ColorUtils.client(), var7 * var139), 0.3F * S
         );
         float var45 = var108 + 6.0F * S + 36.0F * S + 6.0F * S + 140.0F * S;
         float var46 = var106 + (6.0F * S - 36.0F * S - 6.0F * S - 140.0F * S - 12.0F * S - 6.0F * S);
         DrawUtils.Shape.glow(
            var45, var109 + 6.0F * S, var46, 20.0F * S, ColorUtils.getColor(0, 0.04F * var7), 6.0F * S, 8.0F, 1.0F
         );
         DrawUtils.Shape.rect(
            var45, var109 + 6.0F * S, var46, 20.0F * S, ColorUtils.getColor(0, 0.15F * var7), 6.0F * S
         );
         if (this.sidePanelMode()) {
            boolean var47 = this.sidePanel == ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli.CONFIGS;
            boolean var48 = RenderMathUtils.isHovered((float)this.lastMouseX, (float)this.lastMouseY, var45, var109 + 6.0F * S, 26.0F * S, 20.0F * S);
            this.drawGifIconCentered(
               var47 ? "configs" : "friends",
               "gif:header:" + this.sidePanel,
               var48,
               var45 + 13.0F * S,
               var109 + 16.2F * S,
               10.0F * S,
               ColorUtils.replAlpha(ColorUtils.client(), var7)
            );
            var110.draw(
               var47 ? "Configs" : "Friends",
               var45 + 22.0F * S,
               var109 + 11.8F * S + 5.0F * S - 5.0F * S * animCategoryReset.getOutput(),
               7.0F * S,
               ColorUtils.getColor(200, var7 * animCategoryReset.getOutput())
            );
         } else {
            String var140 = categoryGifName(this.active);
            boolean var142 = RenderMathUtils.isHovered((float)this.lastMouseX, (float)this.lastMouseY, var45, var109 + 6.0F * S, 26.0F * S, 20.0F * S);
            if (var140 != null && this.uiGif(var140) != null) {
               this.drawGifIconCentered(
                  var140,
                  "gif:header:cat",
                  var142,
                  var45 + 13.0F * S,
                  var109 + 16.2F * S,
                  10.0F * S,
                  ColorUtils.replAlpha(ColorUtils.client(), var7)
               );
            } else {
               FontRegistry.nightix_2
                  .draw(
                     this.active.getIcon(),
                     var45 + 8.0F * S,
                     var109 + 12.7F * S + 5.0F * S - 5.0F * S * animCategoryReset.getOutput(),
                     7.0F * S,
                     ColorUtils.multAlpha(ColorUtils.client(), var7 * animCategoryReset.getOutput())
                  );
            }

            var110.draw(
               this.active.getName(),
               var45 + 20.0F * S,
               var109 + 11.8F * S + 5.0F * S - 5.0F * S * animCategoryReset.getOutput(),
               7.0F * S,
               ColorUtils.getColor(200, var7 * animCategoryReset.getOutput())
            );
         }

         int var141 = this.searchResults();
         String var143 = var141 + (var141 == 1 ? " result" : " results");
         var110.draw(
            var143,
            var45 + var46 - 8.0F * S - var110.getWidth(var143, 6.5F * S),
            var109 + 12.2F * S + 5.0F * S - 5.0F * S * var133,
            6.5F * S,
            ColorUtils.replAlpha(ColorUtils.client(), var7 * var133)
         );
         if (!this.sidePanelMode() && this.active == ModuleCategory.COSMETICS && !this.searching()) {
            this.renderCosmeticsPanel(var1, var110, var108, var109, var107, var7);
            this.renderModelViewerButton((float)var5, (float)var6, var7);
            Render2D.endOverlay();
            if (var1 != null) {
               var1.pose().popMatrix();
            }
         } else {
            if (!this.sidePanelMode() || !this.fullSidePanels()) {
               DrawUtils.Shape.glow(
                  var108 + 6.0F * S + 36.0F * S,
                  var109 + 6.0F * S + 26.0F * S,
                  140.0F * S,
                  var107 - 12.0F * S - 26.0F * S,
                  ColorUtils.getColor(0, 0.04F * var7),
                  7.0F * S,
                  8.0F,
                  1.0F
               );
               DrawUtils.Shape.rect(
                  var108 + 6.0F * S + 36.0F * S,
                  var109 + 6.0F * S + 26.0F * S,
                  140.0F * S,
                  var107 - 12.0F * S - 26.0F * S,
                  ColorUtils.getColor(0, 0.15F * var7),
                  7.0F * S
               );
               GlScissorStack.enable(var108 + 6.0F * S + 36.0F * S, var109 + 6.0F * S + 26.0F * S, 140.0F * S, var107 - 12.0F * S - 26.0F * S, 2.0F);
               this.scrollAnim = this.scrollAnim + (this.scrollTarget - this.scrollAnim) * 0.2F;
               float var51 = var108 + 6.0F * S + 36.0F * S + 5.0F * S;
               float var52 = var109 + 6.0F * S + 30.0F * S - this.scrollAnim;
               float var53 = animCategoryReset.getOutput();
               float var54 = var109 + 6.0F * S + 26.0F * S;
               float var55 = var54 + (var107 - 12.0F * S - 26.0F * S);

               for (Module var57 : ru.white.MoluchClient.get().moduleManager().values()) {
                  var57.getAnimation14().setDirection(this.moduleVisible(var57) ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                  float var58 = var57.getAnimation14().getOutput();
                  if (var58 > 0.001F) {
                     float var59 = this.descHeight(var110, var57.getDesc());
                     float var60 = Math.max(20.0F * S, 16.0F * S + var59 + 4.0F * S);
                     float var61 = var60 * var58;
                     var57.getAnimation16().setDirection(var57.isEnabled() ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                     float var62 = var57.getAnimation16().getOutput();
                     boolean var63 = var52 + var61 >= var54 && var52 <= var55;
                     boolean var64 = var63 && RenderMathUtils.isHovered((float)this.lastMouseX, (float)this.lastMouseY, var51, var52, 130.0F * S, var61);
                     var57.getAnimation12().setDirection(var64 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                     float var65 = var57.getAnimation12().getOutput();
                     var57.animation1.setDirection(var57 == this.select ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                     float var66 = var57.animation1.getOutput();
                     if (!var63) {
                        var52 += var61 + 5.0F * S * var58;
                     } else {
                        DrawUtils.Shape.rect(
                           var51,
                           var52,
                           130.0F * S,
                           var61,
                           ColorUtils.overCol(
                              ColorUtils.getColor(0, 0.15F * var7 * var58), ColorUtils.getColor(25, 0.3F * var7 * var58), var65
                           ),
                           5.0F * S
                        );
                        DrawUtils.Shape.outline(
                           var51 - 1.0F * S * var62 + 1.0F * S,
                           var52 - 1.0F * S * var62 + 1.0F * S,
                           130.0F * S + 2.0F * S * var62 - 2.0F * S,
                           var61 + 2.0F * S * var62 - 2.0F * S,
                           0.5F * S,
                           ColorUtils.replAlpha(ColorUtils.client(), var7 * var58 * var62 * (1.0F - 0.3F * var65)),
                           5.0F * S
                        );
                        GlScissorStack.enable(var51, var52, 130.0F * S, var61, 2.0F);
                        DrawUtils.Shape.rect(
                           var51 + 130.0F * S - 14.0F * S - 5.0F * S,
                           var52 + 5.0F * S,
                           14.0F * S,
                           8.0F * S,
                           ColorUtils.overCol(
                              ColorUtils.getColor(0, 0.2F * var7 * var58),
                              ColorUtils.replAlpha(ColorUtils.client(), var7 * var58 * (1.0F - 0.3F * var65)),
                              var62
                           ),
                           4.0F * S
                        );
                        DrawUtils.Shape.rect(
                           var51 + 130.0F * S - 14.0F * S - 5.0F * S + 1.5F * S + 5.5F * S * var62,
                           var52 + 5.0F * S + 1.25F * S,
                           5.5F * S,
                           5.5F * S,
                           ColorUtils.getColor(255, var7 * (0.3F + 0.7F * var62) * var58),
                           4.0F * S
                        );
                        boolean var67 = this.bindingModule == var57;
                        AnimationEasing var68 = this.chipAnim(var57.getName() + ":modbind");
                        var68.setDirection(var67 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                        float var69 = var68.getOutput();
                        String var70 = var67
                           ? "..."
                           : (var57.getKey() == -1 ? "n/a" : KeyName.keyName(var57.getKey()).replace("NONE", "n/a"));
                        float var71 = this.smooth(var57.getName() + ":modbindw", var110.getWidth(var70, 6.0F * S) + 9.0F * S);
                        float var72 = var51 + 130.0F * S - 14.0F * S - 5.0F * S - 5.0F * S - var71;
                        float var73 = var52 + 4.0F * S;
                        boolean var74 = RenderMathUtils.isHovered((float)this.lastMouseX, (float)this.lastMouseY, var72, var73, var71, 10.0F * S);
                        AnimationEasing var75 = this.chipAnim(var57.getName() + ":modbindhov");
                        var75.setDirection(var74 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                        float var76 = var75.getOutput();
                        float var77 = var67
                           ? 0.55F + 0.45F * (float)Math.sin((double)((float)(System.currentTimeMillis() % 1000L) / 1000.0F) * Math.PI * 2.0)
                           : 0.0F;
                        float var78 = Math.max(var76 * 0.5F, var69);
                        DrawUtils.Shape.rect(
                           var72,
                           var73,
                           var71,
                           10.0F * S,
                           ColorUtils.overCol(
                              ColorUtils.getColor(0, (0.12F + 0.13F * var76) * var7 * var58),
                              ColorUtils.replAlpha(ColorUtils.client(), (0.15F + 0.2F * var77) * var7 * var58),
                              var69
                           ),
                           3.0F * S
                        );
                        DrawUtils.Shape.outline(
                           var72,
                           var73,
                           var71,
                           10.0F * S,
                           0.5F * S,
                           ColorUtils.replAlpha(ColorUtils.client(), var7 * var58 * var78 * (var67 ? 0.4F + 0.6F * var77 : 1.0F)),
                           3.0F * S
                        );
                        DrawUtils.Shape.glow(
                           var72,
                           var73,
                           var71,
                           10.0F * S,
                           ColorUtils.replAlpha(ColorUtils.client(), 0.12F * var7 * var58 * var69 * var77),
                           3.0F * S,
                           6.0F,
                           1.0F
                        );
                        var17.drawCentered(
                           var70,
                           var72 + var71 / 2.0F,
                           var73 + 1.5F * S,
                           6.0F * S,
                           ColorUtils.replAlpha(
                              ColorUtils.overCol(ColorUtils.getColor(255), ColorUtils.client(), Math.max(var69, var62)),
                              var7 * var58 * (0.35F + 0.35F * var62 + 0.3F * Math.max(var76, var69))
                           )
                        );
                        var110.draw(
                           var57.getBigName(),
                           var51 + 5.0F * S,
                           var52 + 5.0F * S,
                           7.0F * S,
                           ColorUtils.getColor(255, var7 * var58 * (0.2F + 0.6F * var62 + 0.2F * var65))
                        );
                        var110.drawWrappedText(
                           var57.getDesc(),
                           var51 + 5.0F * S,
                           var52 + 4.0F * S + 12.0F * S,
                           125.0F * S,
                           ColorUtils.getColor(255, var7 * var58 * (0.1F + 0.5F * var62 + 0.2F * var65)),
                           6.0F * S
                        );
                        DrawUtils.Shape.rect(
                           var51,
                           var52,
                           130.0F * S,
                           var61,
                           ColorUtils.replAlpha(ColorUtils.client(), 0.3F * var7 * var66 * (0.2F + 0.5F * var62) * var58),
                           5.0F * S
                        );
                        GlScissorStack.disable();
                        var52 += var61 + 5.0F * S * var58;
                     }
                  }
               }

               this.animSearchEmpty.setDirection(this.searching() && var141 == 0 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
               float var153 = this.animSearchEmpty.getOutput();
               if (var153 > 0.01F) {
                  float var154 = var108 + 6.0F * S + 36.0F * S + 70.0F * S;
                  float var156 = var109 + 6.0F * S + 26.0F * S + (var107 - 12.0F * S - 26.0F * S) / 2.0F - 8.0F * S + 6.0F * S - 6.0F * S * var153;
                  var19.drawCentered("A", var154, var156, 8.0F * S, ColorUtils.replAlpha(ColorUtils.client(), var7 * var153 * 0.4F));
                  var110.drawCentered("Ничего не найдено", var154, var156 + 14.0F * S, 7.0F * S, ColorUtils.getColor(255, var7 * var153 * 0.5F));
               }

               float var155 = var52 + this.scrollAnim - (var109 + 6.0F * S + 30.0F * S);
               float var157 = var107 - 12.0F * S - 26.0F * S - 4.0F * S;
               this.maxScroll = Math.max(0.0F, var155 - var157);
               if (this.scrollTarget > this.maxScroll) {
                  this.scrollTarget = this.maxScroll;
               }

               GlScissorStack.reset();
            }

            if (this.sidePanelMode()) {
               float[] var145 = this.sidePanelRect(var108, var109, var106, var107);
               float var147 = var145[0];
               float var149 = var145[1];
               float var151 = var145[2];
               float var152 = var145[3];
               DrawUtils.Shape.glow(
                  var147, var149, var151, var152, ColorUtils.getColor(0, 0.04F * var7), 7.0F * S, 8.0F, 1.0F
               );
               DrawUtils.Shape.rect(var147, var149, var151, var152, ColorUtils.getColor(0, 0.15F * var7), 7.0F * S);
               GlScissorStack.enable(var147, var149, var151, var152, 2.0F);
               this.renderSidePanel(var1, var110, var7, var147, var149, var151, var152);
               GlScissorStack.reset();
               this.renderModelViewerButton((float)var5, (float)var6, var7);
               Render2D.endOverlay();
               if (var1 != null) {
                  var1.pose().popMatrix();
               }
            } else {
               float var144 = var108 + 6.0F * S + 36.0F * S + 140.0F * S + 6.0F * S;
               float var146 = var106 - (6.0F * S + 36.0F * S + 6.0F * S + 140.0F * S + 6.0F * S);
               float var148 = var109 + 6.0F * S + 26.0F * S;
               float var150 = var107 - 12.0F * S - 26.0F * S;
               DrawUtils.Shape.glow(
                  var144, var148, var146, var150, ColorUtils.getColor(0, 0.04F * var7), 7.0F * S, 8.0F, 1.0F
               );
               DrawUtils.Shape.rect(var144, var148, var146, var150, ColorUtils.getColor(0, 0.15F * var7), 7.0F * S);
               GlScissorStack.enable(var144, var148, var146, var150, 2.0F);
               animation2.setDirection(this.select != null ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
               var110.drawCentered(
                  "Выберите модуль",
                  var144 + var146 / 2.0F,
                  var148 + 140.0F * S + 30.0F * S * animation2.getOutput(),
                  7.0F * S,
                  ColorUtils.getColor(255, (var7 - animation2.getOutput()) * 0.8F)
               );
               this.loadGif();
               if (this.gif != null && this.select == null) {
                  this.gif
                     .draw(
                        var1,
                        (int)(var144 + var146 / 2.0F - 78.0F * S / 2.0F - 2.0F * S),
                        (int)(var148 + 35.0F * S + 30.0F * S - 30.0F * S * animation2.getOutput()),
                        (int)(78.0F * S),
                        (int)(70.0F * S),
                        ColorUtils.replAlpha(ColorUtils.WHITE, var7 - animation2.getOutput())
                     );
               }

               boolean var158 = this.select != null && this.select.getSettings().isEmpty();
               this.emptyGifAnimation.setDirection(var158 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
               if (var158) {
                  float var159 = this.emptyGifAnimation.getOutput();
                  this.loadEmptySettingsGif();
                  if (this.emptySettingsGif != null) {
                     float var161 = var7 * animation2.getOutput() * var159;
                     this.emptySettingsGif
                        .draw(
                           var1,
                           (int)(var144 + var146 / 2.0F - 45.0F * S * var159),
                           (int)(var148 + var150 / 2.0F - 45.0F * S * var159),
                           (int)(90.0F * S * var159),
                           (int)(90.0F * S * var159),
                           ColorUtils.replAlpha(ColorUtils.WHITE, var161)
                        );
                  }

                  var110.drawCentered(
                     "У модуля нет настроек",
                     var144 + var146 / 2.0F,
                     var148 + var150 / 2.0F + 52.0F * S,
                     7.0F * S,
                     ColorUtils.getColor(255, var7 * animation2.getOutput() * 0.65F)
                  );
               }

               this.settingScrollAnim = this.settingScrollAnim + (this.settingScrollTarget - this.settingScrollAnim) * 0.2F;
               float var160 = var144 + 10.0F * S;
               float var162 = var148 + 10.0F * S - this.settingScrollAnim;
               float var163 = var146 - 20.0F * S;
               float var164 = var148;
               float var165 = var148 + var150;

               for (Module var168 : ru.white.MoluchClient.get().moduleManager().values()) {
                  var168.animation3.setDirection(var168 == this.select ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                  float var169 = var168.animation3.getOutput();
                  if (var169 > 0.0F) {
                     for (Setting var171 : var168.getSettings()) {
                        if (var171 instanceof FloatSetting var172) {
                           float var180 = this.visAnim(var168, var172);
                           if (var180 > 0.01F) {
                              float var188 = var169 * var180;
                              float var196 = Mth.clamp((var172.getValue() - var172.min) / (var172.max - var172.min), 0.0F, 1.0F);
                              var172.getAnimation().update();
                              var172.getAnimation().run((double)var196, 0.06F, EasingFunctions.LINEAR);
                              boolean var204 = var162 + 25.0F * S >= var164 && var162 <= var165;
                              boolean var212 = var204
                                 && RenderMathUtils.isHovered((float)this.lastMouseX, (float)this.lastMouseY, var160, var162, var163, 24.0F * S);
                              var172.animation.setDirection(var212 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                              float var220 = var172.animation.getOutput();
                              float var228 = var163 - 12.0F * S;
                              if (var204) {
                                 DrawUtils.Shape.glow(
                                    var160, var162, var163, 25.0F * S, ColorUtils.getColor(0, 0.06F * var7 * var188), 5.0F * S, 7.0F, 1.0F
                                 );
                                 DrawUtils.Shape.rect(
                                    var160, var162, var163, 25.0F * S, ColorUtils.getColor(40, 0.15F * var7 * var188), 5.0F * S
                                 );
                                 DrawUtils.Shape.outline(
                                    var160,
                                    var162,
                                    var163,
                                    25.0F * S,
                                    0.5F * S,
                                    ColorUtils.replAlpha(ColorUtils.client(), var7 * var188 * var220),
                                    5.0F * S
                                 );
                                 var110.draw(
                                    var172.getName(),
                                    var160 + 6.0F * S,
                                    var162 + 5.0F * S,
                                    6.5F * S,
                                    ColorUtils.getColor(255, var7 * var188 * (0.5F + 0.5F * var220))
                                 );
                                 String var235 = String.valueOf((double)Math.round((double)var172.getValue().floatValue() * 100.0) / 100.0);
                                 var110.draw(
                                    var235,
                                    var160 + var163 - 6.0F * S - var110.getWidth(var235, 6.0F * S),
                                    var162 + 5.25F * S,
                                    6.0F * S,
                                    ColorUtils.replAlpha(ColorUtils.client(), var7 * var188 * (0.6F + 0.4F * var220))
                                 );
                                 DrawUtils.Shape.rect(
                                    var160 + 6.0F * S, var162 + 16.5F * S, var228, 3.0F * S, ColorUtils.getColor(0, var7 * var188 * 0.15F), 1.5F * S
                                 );
                                 DrawUtils.Shape.rect(
                                    var160 + 6.0F * S,
                                    var162 + 16.5F * S,
                                    var228 * var172.getAnimation().get(),
                                    3.0F * S,
                                    ColorUtils.replAlpha(ColorUtils.client(), var7 * var188 * (0.5F + 0.5F * var220)),
                                    1.5F * S
                                 );
                                 DrawUtils.Shape.rect(
                                    var160 + 6.0F * S + var228 * var172.getAnimation().get() - 3.0F * S,
                                    var162 + 15.0F * S,
                                    6.0F * S,
                                    6.0F * S,
                                    ColorUtils.getColor((int)(200.0F + 55.0F * var220), var7 * var188),
                                    6.0F * S
                                 );
                                 DrawUtils.Shape.rect(
                                    var160 + 6.0F * S + var228 * var172.getAnimation().get() - 2.0F * S,
                                    var162 + 16.0F * S,
                                    4.0F * S,
                                    4.0F * S,
                                    ColorUtils.replAlpha(ColorUtils.client(), var7 * var188 * (0.7F + 0.3F * var220)),
                                    6.0F * S
                                 );
                              }

                              if (this.draggingSlider == var172) {
                                 float var236 = RenderMathUtils.clamp(((float)this.lastMouseX - (var160 + 6.0F * S)) / var228, 0.0F, 1.0F);
                                 float var79 = RenderMathUtils.clamp(
                                    RenderMathUtils.round(var172.min + (var172.max - var172.min) * var236, var172.increment), var172.min, var172.max
                                 );
                                 if (var172.getValue() != var79) {
                                    var172.set(var79);
                                    GuiSounds.sliderTick(var236);
                                 }
                              }

                              var162 += 30.0F * S * var169 * var180;
                           }
                        }

                        if (var171 instanceof ModeSetting var173) {
                           float var181 = this.visAnim(var168, var173);
                           if (var181 > 0.01F) {
                              float var189 = var169 * var181;
                              float var197 = 15.0F * S + this.modeChipsHeight(var173, var163 - 12.0F * S) + 4.0F * S;
                              boolean var205 = var162 + var197 >= var164 && var162 <= var165;
                              boolean var213 = var205
                                 && RenderMathUtils.isHovered((float)this.lastMouseX, (float)this.lastMouseY, var160, var162, var163, var197);
                              var173.animation.setDirection(var213 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                              float var221 = var173.animation.getOutput();
                              if (var205) {
                                 DrawUtils.Shape.glow(
                                    var160, var162, var163, var197, ColorUtils.getColor(0, 0.06F * var7 * var189), 5.0F * S, 7.0F, 1.0F
                                 );
                                 DrawUtils.Shape.rect(
                                    var160, var162, var163, var197, ColorUtils.getColor(40, 0.15F * var7 * var189), 5.0F * S
                                 );
                                 DrawUtils.Shape.outline(
                                    var160,
                                    var162,
                                    var163,
                                    var197,
                                    0.5F * S,
                                    ColorUtils.replAlpha(ColorUtils.client(), var7 * var189 * var221),
                                    5.0F * S
                                 );
                                 String var229 = var173.getValue();
                                 var110.drawFadingText(
                                    var173.getName(),
                                    var160 + 6.0F * S,
                                    var162 + 4.5F * S,
                                    var163 - var110.getWidth(var229, 6.0F * S) - 16.0F * S,
                                    ColorUtils.getColor(255, var7 * var189 * (0.5F + 0.5F * var221)),
                                    6.5F * S
                                 );
                                 var110.draw(
                                    var229,
                                    var160 + var163 - 6.0F * S - var110.getWidth(var229, 6.0F * S),
                                    var162 + 4.75F * S,
                                    6.0F * S,
                                    ColorUtils.replAlpha(ColorUtils.client(), var7 * var189 * (0.6F + 0.4F * var221))
                                 );
                                 float var237 = var163 - 12.0F * S;
                                 float var243 = 0.0F;
                                 float var80 = 0.0F;

                                 for (String var82 : var173.values) {
                                    float var83 = var110.getWidth(var82, 6.0F * S) + 8.0F * S;
                                    if (var243 + var83 > var237 && var243 > 0.0F) {
                                       var243 = 0.0F;
                                       var80 += 12.0F * S;
                                    }

                                    float var84 = var160 + 6.0F * S + var243;
                                    float var85 = var162 + 15.0F * S + var80;
                                    AnimationEasing var86 = this.chipAnim(var168.getName() + ":" + var173.getName() + ":" + var82);
                                    var86.setDirection(var82.equals(var229) ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                                    float var87 = var86.getOutput();
                                    DrawUtils.Shape.rect(
                                       var84,
                                       var85,
                                       var83,
                                       10.0F * S,
                                       ColorUtils.overCol(
                                          ColorUtils.getColor(0, 0.25F * var7 * var189),
                                          ColorUtils.replAlpha(ColorUtils.client(), var7 * var189 * (0.5F + 0.5F * var221)),
                                          var87
                                       ),
                                       3.0F * S
                                    );
                                    var17.drawCentered(
                                       var82,
                                       var84 + var83 / 2.0F,
                                       var85 + 1.5F * S,
                                       6.0F * S,
                                       ColorUtils.getColor(255, var7 * var189 * (0.35F + 0.65F * var87) * (0.7F + 0.3F * var221))
                                    );
                                    var243 += var83 + 3.0F * S;
                                 }
                              }

                              var162 += (var197 + 5.0F * S) * var169 * var181;
                           }
                        }

                        if (var171 instanceof MultiBoolSetting var174) {
                           float var182 = this.visAnim(var168, var174);
                           if (var182 > 0.01F) {
                              float var190 = var169 * var182;
                              float var198 = 15.0F * S + this.multiChipsHeight(var174, var163 - 12.0F * S) + 4.0F * S;
                              boolean var206 = var162 + var198 >= var164 && var162 <= var165;
                              boolean var214 = var206
                                 && RenderMathUtils.isHovered((float)this.lastMouseX, (float)this.lastMouseY, var160, var162, var163, var198);
                              var174.getAnimation1().setDirection(var214 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                              float var222 = var174.getAnimation1().getOutput();
                              if (var206) {
                                 DrawUtils.Shape.glow(
                                    var160, var162, var163, var198, ColorUtils.getColor(0, 0.06F * var7 * var190), 5.0F * S, 7.0F, 1.0F
                                 );
                                 DrawUtils.Shape.rect(
                                    var160, var162, var163, var198, ColorUtils.getColor(40, 0.15F * var7 * var190), 5.0F * S
                                 );
                                 DrawUtils.Shape.outline(
                                    var160,
                                    var162,
                                    var163,
                                    var198,
                                    0.5F * S,
                                    ColorUtils.replAlpha(ColorUtils.client(), var7 * var190 * var222),
                                    5.0F * S
                                 );
                                 int var230 = var174.getValues().size();
                                 int var238 = 0;

                                 for (BoolSetting var249 : var174.getValues()) {
                                    if (var249.getValue()) {
                                       var238++;
                                    }
                                 }

                                 String var245 = var238 + " / " + var230;
                                 var110.drawFadingText(
                                    var174.getName(),
                                    var160 + 6.0F * S,
                                    var162 + 4.5F * S,
                                    var163 - var110.getWidth(var245, 6.0F * S) - 16.0F * S,
                                    ColorUtils.getColor(255, var7 * var190 * (0.5F + 0.5F * var222)),
                                    6.5F * S
                                 );
                                 var110.draw(
                                    var245,
                                    var160 + var163 - 6.0F * S - var110.getWidth(var245, 6.0F * S),
                                    var162 + 4.75F * S,
                                    6.0F * S,
                                    ColorUtils.replAlpha(ColorUtils.client(), var7 * var190 * (0.6F + 0.4F * var222))
                                 );
                                 float var250 = var163 - 12.0F * S;
                                 float var254 = 0.0F;
                                 float var256 = 0.0F;

                                 for (BoolSetting var262 : var174.getValues()) {
                                    float var265 = var110.getWidth(var262.getName(), 6.0F * S) + 8.0F * S;
                                    if (var254 + var265 > var250 && var254 > 0.0F) {
                                       var254 = 0.0F;
                                       var256 += 12.0F * S;
                                    }

                                    float var268 = var160 + 6.0F * S + var254;
                                    float var271 = var162 + 15.0F * S + var256;
                                    AnimationEasing var88 = this.chipAnim(
                                       var168.getName() + ":" + var174.getName() + ":" + var262.getName()
                                    );
                                    var88.setDirection(var262.getValue() ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                                    float var89 = var88.getOutput();
                                    DrawUtils.Shape.rect(
                                       var268,
                                       var271,
                                       var265,
                                       10.0F * S,
                                       ColorUtils.overCol(
                                          ColorUtils.getColor(0, 0.25F * var7 * var190),
                                          ColorUtils.replAlpha(ColorUtils.client(), var7 * var190 * (0.5F + 0.5F * var222)),
                                          var89
                                       ),
                                       3.0F * S
                                    );
                                    var17.drawCentered(
                                       var262.getName(),
                                       var268 + var265 / 2.0F,
                                       var271 + 1.5F * S,
                                       6.0F * S,
                                       ColorUtils.getColor(255, var7 * var190 * (0.35F + 0.65F * var89) * (0.7F + 0.3F * var222))
                                    );
                                    var254 += var265 + 3.0F * S;
                                 }
                              }

                              var162 += (var198 + 5.0F * S) * var169 * var182;
                           }
                        }

                        if (var171 instanceof BoolSetting var175) {
                           float var183 = this.visAnim(var168, var175);
                           if (var183 > 0.01F) {
                              float var191 = var169 * var183;
                              boolean var199 = var162 + 16.0F * S >= var164 && var162 <= var165;
                              boolean var207 = var199
                                 && RenderMathUtils.isHovered((float)this.lastMouseX, (float)this.lastMouseY, var160, var162, var163, 16.0F * S);
                              var175.animation.setDirection(var207 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                              float var215 = var175.animation.getOutput();
                              var175.animation2.setDirection(var175.getValue() ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                              float var223 = var175.animation2.getOutput();
                              if (var199) {
                                 DrawUtils.Shape.glow(
                                    var160, var162, var163, 16.0F * S, ColorUtils.getColor(0, 0.06F * var7 * var191), 5.0F * S, 7.0F, 1.0F
                                 );
                                 DrawUtils.Shape.rect(
                                    var160, var162, var163, 16.0F * S, ColorUtils.getColor(40, 0.15F * var7 * var191), 5.0F * S
                                 );
                                 DrawUtils.Shape.outline(
                                    var160,
                                    var162,
                                    var163,
                                    16.0F * S,
                                    0.5F * S,
                                    ColorUtils.replAlpha(ColorUtils.client(), var7 * var191 * var215),
                                    5.0F * S
                                 );
                                 var110.draw(
                                    var175.getName(),
                                    var160 + 6.0F * S,
                                    var162 + 4.0F * S,
                                    6.5F * S,
                                    ColorUtils.getColor(255, var7 * var191 * (0.5F + 0.5F * var215))
                                 );
                                 DrawUtils.Shape.rect(
                                    var160 + var163 - 6.0F * S - 12.0F * S,
                                    var162 + 4.5F * S,
                                    12.0F * S,
                                    7.0F * S,
                                    ColorUtils.overCol(
                                       ColorUtils.getColor(0, 0.2F * var7 * var191),
                                       ColorUtils.replAlpha(ColorUtils.client(), var7 * var191 * (0.5F + 0.5F * var215)),
                                       var223
                                    ),
                                    3.5F * S
                                 );
                                 DrawUtils.Shape.rect(
                                    var160 + var163 - 6.0F * S - 12.0F * S + 1.25F * S + 4.5F * S * var223,
                                    var162 + 5.75F * S,
                                    4.5F * S,
                                    4.5F * S,
                                    ColorUtils.getColor(255, var7 * var191 * (0.2F + 0.4F * var223 + 0.4F * var215)),
                                    2.5F * S
                                 );
                              }

                              var162 += 21.0F * S * var169 * var183;
                           }
                        }

                        if (var171 instanceof ButtonSetting var176) {
                           float var184 = this.visAnim(var168, var176);
                           if (var184 > 0.01F) {
                              float var192 = var169 * var184;
                              boolean var200 = var162 + 16.0F * S >= var164 && var162 <= var165;
                              boolean var208 = var200
                                 && RenderMathUtils.isHovered((float)this.lastMouseX, (float)this.lastMouseY, var160, var162, var163, 16.0F * S);
                              AnimationEasing var216 = this.chipAnim(var168.getName() + ":" + var176.getName() + ":btn");
                              var216.setDirection(var208 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                              float var224 = var216.getOutput();
                              var176.pressAnim.update();
                              float var231 = var176.pressAnim.get();
                              float var239 = Math.max(var224, var231);
                              if (var200) {
                                 DrawUtils.Shape.glow(
                                    var160, var162, var163, 16.0F * S, ColorUtils.getColor(0, 0.06F * var7 * var192), 5.0F * S, 7.0F, 1.0F
                                 );
                                 DrawUtils.Shape.rect(
                                    var160,
                                    var162,
                                    var163,
                                    16.0F * S,
                                    ColorUtils.overCol(
                                       ColorUtils.getColor(40, 0.15F * var7 * var192),
                                       ColorUtils.replAlpha(ColorUtils.client(), 0.25F * var7 * var192),
                                       var239
                                    ),
                                    5.0F * S
                                 );
                                 DrawUtils.Shape.outline(
                                    var160,
                                    var162,
                                    var163,
                                    16.0F * S,
                                    0.5F * S,
                                    ColorUtils.replAlpha(ColorUtils.client(), var7 * var192 * var239),
                                    5.0F * S
                                 );
                                 DrawUtils.Shape.glow(
                                    var160,
                                    var162,
                                    var163,
                                    16.0F * S,
                                    ColorUtils.replAlpha(ColorUtils.client(), 0.15F * var7 * var192 * var231),
                                    5.0F * S,
                                    8.0F,
                                    1.0F
                                 );
                                 var110.drawCentered(
                                    var176.getName(),
                                    var160 + var163 / 2.0F,
                                    var162 + 4.0F * S,
                                    6.5F * S,
                                    ColorUtils.overCol(
                                       ColorUtils.getColor(255, var7 * var192 * (0.5F + 0.5F * var224)),
                                       ColorUtils.replAlpha(ColorUtils.client(), var7 * var192),
                                       var231
                                    )
                                 );
                              }

                              var162 += 21.0F * S * var169 * var184;
                           }
                        }

                        if (var171 instanceof KeybindSetting var177) {
                           float var185 = this.visAnim(var168, var177);
                           if (var185 > 0.01F) {
                              float var193 = var169 * var185;
                              boolean var201 = var162 + 16.0F * S >= var164 && var162 <= var165;
                              boolean var209 = var201
                                 && RenderMathUtils.isHovered((float)this.lastMouseX, (float)this.lastMouseY, var160, var162, var163, 16.0F * S);
                              var177.animation.setDirection(var209 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                              float var217 = var177.animation.getOutput();
                              if (var201) {
                                 DrawUtils.Shape.glow(
                                    var160, var162, var163, 16.0F * S, ColorUtils.getColor(0, 0.06F * var7 * var193), 5.0F * S, 7.0F, 1.0F
                                 );
                                 DrawUtils.Shape.rect(
                                    var160, var162, var163, 16.0F * S, ColorUtils.getColor(40, 0.15F * var7 * var193), 5.0F * S
                                 );
                                 DrawUtils.Shape.outline(
                                    var160,
                                    var162,
                                    var163,
                                    16.0F * S,
                                    0.5F * S,
                                    ColorUtils.replAlpha(ColorUtils.client(), var7 * var193 * var217),
                                    5.0F * S
                                 );
                                 boolean var225 = this.activeBind == var177;
                                 AnimationEasing var232 = this.chipAnim(var168.getName() + ":" + var177.getName() + ":act");
                                 var232.setDirection(var225 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                                 float var240 = var232.getOutput();
                                 String var246 = var225 ? "..." : (var177.get() == -1 ? "n/a" : KeyName.keyName(var177.get()));
                                 float var251 = this.smooth(var168.getName() + ":" + var177.getName() + ":bw", var110.getWidth(var246, 6.0F * S) + 10.0F * S);
                                 var110.drawFadingText(
                                    var177.getName(),
                                    var160 + 6.0F * S,
                                    var162 + 4.0F * S,
                                    var163 - var251 - 16.0F * S,
                                    ColorUtils.getColor(255, var7 * var193 * (0.5F + 0.5F * var217)),
                                    6.5F * S
                                 );
                                 DrawUtils.Shape.rect(
                                    var160 + var163 - 6.0F * S - var251,
                                    var162 + 3.0F * S,
                                    var251,
                                    10.0F * S,
                                    ColorUtils.overCol(
                                       ColorUtils.getColor(0, 0.25F * var7 * var193),
                                       ColorUtils.replAlpha(ColorUtils.client(), 0.15F * var7 * var193),
                                       var240
                                    ),
                                    3.0F * S
                                 );
                                 DrawUtils.Shape.outline(
                                    var160 + var163 - 6.0F * S - var251,
                                    var162 + 3.0F * S,
                                    var251,
                                    10.0F * S,
                                    0.5F * S,
                                    ColorUtils.replAlpha(ColorUtils.client(), var7 * var193 * var240),
                                    3.0F * S
                                 );
                                 DrawUtils.Shape.glow(
                                    var160 + var163 - 6.0F * S - var251,
                                    var162 + 3.0F * S,
                                    var251,
                                    10.0F * S,
                                    ColorUtils.replAlpha(ColorUtils.client(), 0.12F * var7 * var193 * var240),
                                    3.0F * S,
                                    6.0F,
                                    1.0F
                                 );
                                 var17.drawCentered(
                                    var246,
                                    var160 + var163 - 6.0F * S - var251 / 2.0F,
                                    var162 + 4.5F * S,
                                    6.0F * S,
                                    ColorUtils.replAlpha(
                                       ColorUtils.overCol(ColorUtils.getColor(255), ColorUtils.client(), var240),
                                       var7 * var193 * (0.45F + 0.55F * Math.max(var240, var217))
                                    )
                                 );
                              }

                              var162 += 21.0F * S * var169 * var185;
                           }
                        }

                        if (var171 instanceof StringSetting var178) {
                           float var186 = this.visAnim(var168, var178);
                           if (var186 > 0.01F) {
                              float var194 = var169 * var186;
                              boolean var202 = var162 + 16.0F * S >= var164 && var162 <= var165;
                              boolean var210 = var202
                                 && RenderMathUtils.isHovered((float)this.lastMouseX, (float)this.lastMouseY, var160, var162, var163, 16.0F * S);
                              var178.getAnimation1().setDirection(var210 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                              float var218 = var178.getAnimation1().getOutput();
                              if (var202) {
                                 DrawUtils.Shape.glow(
                                    var160, var162, var163, 16.0F * S, ColorUtils.getColor(0, 0.06F * var7 * var194), 5.0F * S, 7.0F, 1.0F
                                 );
                                 DrawUtils.Shape.rect(
                                    var160, var162, var163, 16.0F * S, ColorUtils.getColor(40, 0.15F * var7 * var194), 5.0F * S
                                 );
                                 DrawUtils.Shape.outline(
                                    var160,
                                    var162,
                                    var163,
                                    16.0F * S,
                                    0.5F * S,
                                    ColorUtils.replAlpha(ColorUtils.client(), var7 * var194 * var218),
                                    5.0F * S
                                 );
                                 boolean var226 = this.activeString == var178;
                                 AnimationEasing var233 = this.chipAnim(var168.getName() + ":" + var178.getName() + ":act");
                                 var233.setDirection(var226 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                                 float var241 = var233.getOutput();
                                 String var247 = var226 ? this.stringBuffer + (System.currentTimeMillis() / 400L % 2L == 0L ? "_" : "") : var178.getValue();
                                 if (var247.isEmpty()) {
                                    var247 = "...";
                                 }

                                 float var252 = this.smooth(
                                    var168.getName() + ":" + var178.getName() + ":bw", Math.min(var110.getWidth(var247, 6.0F * S) + 10.0F * S, var163 * 0.55F)
                                 );
                                 var110.drawFadingText(
                                    var178.getName(),
                                    var160 + 6.0F * S,
                                    var162 + 4.0F * S,
                                    var163 - var252 - 16.0F * S,
                                    ColorUtils.getColor(255, var7 * var194 * (0.5F + 0.5F * var218)),
                                    6.5F * S
                                 );
                                 DrawUtils.Shape.rect(
                                    var160 + var163 - 6.0F * S - var252,
                                    var162 + 3.0F * S,
                                    var252,
                                    10.0F * S,
                                    ColorUtils.overCol(
                                       ColorUtils.getColor(0, 0.25F * var7 * var194),
                                       ColorUtils.replAlpha(ColorUtils.client(), 0.15F * var7 * var194),
                                       var241
                                    ),
                                    3.0F * S
                                 );
                                 DrawUtils.Shape.outline(
                                    var160 + var163 - 6.0F * S - var252,
                                    var162 + 3.0F * S,
                                    var252,
                                    10.0F * S,
                                    0.5F * S,
                                    ColorUtils.replAlpha(ColorUtils.client(), var7 * var194 * var241),
                                    3.0F * S
                                 );
                                 DrawUtils.Shape.glow(
                                    var160 + var163 - 6.0F * S - var252,
                                    var162 + 3.0F * S,
                                    var252,
                                    10.0F * S,
                                    ColorUtils.replAlpha(ColorUtils.client(), 0.12F * var7 * var194 * var241),
                                    3.0F * S,
                                    6.0F,
                                    1.0F
                                 );
                                 var17.drawFadingText(
                                    var247,
                                    var160 + var163 - 6.0F * S - var252 + 5.0F * S,
                                    var162 + 4.5F * S,
                                    var252 - 8.0F * S,
                                    ColorUtils.getColor(255, var7 * var194 * (0.45F + 0.55F * Math.max(var241, var218))),
                                    6.0F * S
                                 );
                              }

                              var162 += 21.0F * S * var169 * var186;
                           }
                        }

                        if (var171 instanceof ColorSetting var179) {
                           float var187 = this.visAnim(var168, var179);
                           if (var187 > 0.01F) {
                              float var195 = var169 * var187;
                              var179.pickerAnim.setDirection(var179.pickerOpen ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                              float var203 = var179.pickerAnim.getOutput();
                              float var211 = 16.0F * S + var203 * 35.0F * S;
                              boolean var219 = var162 + var211 >= var164 && var162 <= var165;
                              boolean var227 = var219
                                 && RenderMathUtils.isHovered((float)this.lastMouseX, (float)this.lastMouseY, var160, var162, var163, var211);
                              var179.getAnimation1().setDirection(var227 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                              float var234 = var179.getAnimation1().getOutput();
                              float var242 = var160 + 6.0F * S;
                              float var248 = var163 - 12.0F * S;
                              int var253 = var179.getValue();
                              String var255 = var168.getName() + ":" + var179.getName();
                              if (var219) {
                                 DrawUtils.Shape.glow(
                                    var160, var162, var163, var211, ColorUtils.getColor(0, 0.06F * var7 * var195), 5.0F * S, 7.0F, 1.0F
                                 );
                                 DrawUtils.Shape.rect(
                                    var160, var162, var163, var211, ColorUtils.getColor(40, 0.15F * var7 * var195), 5.0F * S
                                 );
                                 DrawUtils.Shape.outline(
                                    var160,
                                    var162,
                                    var163,
                                    var211,
                                    0.5F * S,
                                    ColorUtils.replAlpha(ColorUtils.client(), var7 * var195 * var234),
                                    5.0F * S
                                 );
                                 var110.drawFadingText(
                                    var179.getName(),
                                    var160 + 6.0F * S,
                                    var162 + 4.0F * S,
                                    var163 - 34.0F * S,
                                    ColorUtils.getColor(255, var7 * var195 * (0.5F + 0.5F * var234)),
                                    6.5F * S
                                 );
                                 int var257 = (int)this.smooth(var255 + ":pr", (float)(var253 >> 16 & 0xFF));
                                 int var260 = (int)this.smooth(var255 + ":pg", (float)(var253 >> 8 & 0xFF));
                                 int var263 = (int)this.smooth(var255 + ":pb", (float)(var253 & 0xFF));
                                 float var266 = var160 + var163 - 6.0F * S - 9.0F * S;
                                 float var269 = var162 + 4.0F * S;
                                 DrawUtils.Shape.rect(
                                    var266, var269, 8.0F * S, 8.0F * S, ColorUtils.getColor(var257, var260, var263, var7 * var195), 8.0F * S
                                 );
                                 DrawUtils.Shape.outline(
                                    var266 - 0.75F * S,
                                    var269 - 0.75F * S,
                                    9.5F * S,
                                    9.5F * S,
                                    0.25F * S,
                                    ColorUtils.getColor(var257, var260, var263, var7 * var195 * (0.4F + 0.6F * var234)),
                                    8.0F * S
                                 );
                                 DrawUtils.Shape.glow(
                                    var266,
                                    var269,
                                    8.0F * S,
                                    8.0F * S,
                                    ColorUtils.getColor(var257, var260, var263, 0.1F * var7 * var195),
                                    8.0F * S,
                                    7.0F,
                                    1.0F
                                 );
                                 if (var203 > 0.01F) {
                                    float[] var272 = Color.RGBtoHSB(var253 >> 16 & 0xFF, var253 >> 8 & 0xFF, var253 & 0xFF, null);
                                    float var273 = this.smooth(var255 + ":h", var272[0]);
                                    float var274 = this.smooth(var255 + ":s", var272[1]);
                                    float var90 = this.smooth(var255 + ":b", var272[2]);
                                    float[] var91 = new float[]{var273, var274, var90};
                                    byte var92 = 16;
                                    float var93 = var248 / (float)var92;

                                    for (int var94 = 0; var94 < 3; var94++) {
                                       float var95 = var162 + 18.0F * S + (float)(var94 * 12) * S;

                                       for (int var96 = 0; var96 < var92; var96++) {
                                          float var97 = (float)var96 / (float)var92;
                                          float var98 = (float)(var96 + 1) / (float)var92;

                                          int var99 = switch (var94) {
                                             case 0 -> Color.HSBtoRGB(var97, 1.0F, 1.0F);
                                             case 1 -> Color.HSBtoRGB(var273, var97, var90);
                                             default -> Color.HSBtoRGB(var273, var274, var97);
                                          };

                                          int var100 = switch (var94) {
                                             case 0 -> Color.HSBtoRGB(var98, 1.0F, 1.0F);
                                             case 1 -> Color.HSBtoRGB(var273, var98, var90);
                                             default -> Color.HSBtoRGB(var273, var274, var98);
                                          };
                                          int var101 = ColorUtils.replAlpha(var99, var7 * var195 * var203);
                                          int var102 = ColorUtils.replAlpha(var100, var7 * var195 * var203);
                                          DrawUtils.Shape.gradientRect(
                                             var242 + (float)var96 * var93,
                                             var95,
                                             var93 + (var96 == var92 - 1 ? 0.0F : 0.5F * S),
                                             4.0F * S,
                                             new int[]{var101, var102, var102, var101},
                                             var96 == 0 ? 2.0F * S : 0.0F,
                                             var96 == var92 - 1 ? 2.0F * S : 0.0F,
                                             var96 == var92 - 1 ? 2.0F * S : 0.0F,
                                             var96 == 0 ? 2.0F * S : 0.0F
                                          );
                                       }

                                       float var275 = var242 + var248 * var91[var94];

                                       int var276 = switch (var94) {
                                          case 0 -> Color.HSBtoRGB(var273, 1.0F, 1.0F);
                                          default -> Color.HSBtoRGB(var273, var274, var90);
                                       };
                                       DrawUtils.Shape.rect(
                                          var275 - 3.0F * S,
                                          var95 - 1.0F * S,
                                          6.0F * S,
                                          6.0F * S,
                                          ColorUtils.getColor(255, var7 * var195 * var203),
                                          6.0F * S
                                       );
                                       DrawUtils.Shape.rect(
                                          var275 - 2.0F * S, var95, 4.0F * S, 4.0F * S, ColorUtils.replAlpha(var276, var7 * var195 * var203), 6.0F * S
                                       );
                                    }
                                 }
                              }

                              if (var203 > 0.01F && this.draggingColor == var179) {
                                 float[] var258 = Color.RGBtoHSB(var253 >> 16 & 0xFF, var253 >> 8 & 0xFF, var253 & 0xFF, null);
                                 float var261 = RenderMathUtils.clamp(((float)this.lastMouseX - var242) / var248, 0.0F, 1.0F);
                                 float[] var264 = new float[]{var258[0], var258[1], var258[2]};
                                 var264[this.draggingColorBar] = var261;
                                 int var267 = Color.HSBtoRGB(var264[0], var264[1], var264[2]);
                                 int var270 = var253 & 0xFF000000 | var267 & 16777215;
                                 if (var270 != var253) {
                                    var179.set(var270);
                                    GuiSounds.colorTick(var261);
                                 }
                              }

                              var162 += (var211 + 5.0F * S) * var169 * var187;
                           }
                        }
                     }
                  }
               }

               float var167 = var162 + this.settingScrollAnim - (var148 + 10.0F * S);
               this.settingMaxScroll = Math.max(0.0F, var167 - (var150 - 14.0F * S));
               if (this.settingScrollTarget > this.settingMaxScroll) {
                  this.settingScrollTarget = this.settingMaxScroll;
               }

               GlScissorStack.disable();
               this.renderModelViewerButton((float)var5, (float)var6, var7);
               Render2D.endOverlay();
               if (var1 != null) {
                  var1.pose().popMatrix();
               }
            }
         }
      }
   }

   private boolean sidePanelMode() {
      return this.sidePanel != ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli.MODULES;
   }

   private static String sanitizeConfigName(String var0) {
      return var0 == null ? "" : var0.replaceAll("[\\\\/:*?\"<>|]", "").trim();
   }

   private List<String> sidePanelItems() {
       ArrayList<String> var1;
       if (this.sidePanel == ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli.CONFIGS) {
          var1 = new ArrayList<>(ru.white.MoluchClient.get().configManager().listConfigs());
          var1.removeIf(var0 -> var0.equalsIgnoreCase("auto"));
       } else {
          var1 = new ArrayList<String>();

         for (String var3 : ru.white.MoluchClient.get().friendManager().getFriends()) {
            var1.add(var3);
         }
      }

      var1.sort(String.CASE_INSENSITIVE_ORDER);
      return var1;
   }

   private void openSidePanel(ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli var1) {
      this.panelInputActive = false;
      this.panelInputBuffer = "";
      this.renameActive = false;
      this.renameBuffer = "";
      this.renameTarget = null;
      this.clearSearch();
      this.sidePanel = var1;
      this.sideScrollTarget = 0.0F;
      GuiSounds.category(
         var1 == ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli.CONFIGS ? 0 : 1, 1
      );
   }

   private void commitPanelInput() {
      String var1 = this.panelInputBuffer.trim();
      this.panelInputActive = false;
      this.panelInputBuffer = "";
      if (var1.isEmpty()) {
         GuiSounds.editCancel();
      } else {
         ru.white.MoluchClient.get().friendManager().add(var1);
         GuiSounds.editCommit();
      }
   }

   private void cancelPanelInput() {
      if (this.panelInputActive) {
         this.panelInputActive = false;
         this.panelInputBuffer = "";
         GuiSounds.editCancel();
      }
   }

   private void startRename(String var1) {
      this.renameTarget = var1;
      this.renameBuffer = var1;
      this.renameActive = true;
      GuiSounds.editStart();
   }

   private void commitRename() {
      if (this.renameActive) {
         String var1 = this.renameTarget;
         String var2 = sanitizeConfigName(this.renameBuffer);
         this.renameActive = false;
         this.renameBuffer = "";
         this.renameTarget = null;
         if (var2.isEmpty()) {
            GuiSounds.editCancel();
         } else if (var1 != null && !var2.equals(var1)) {
            if (ru.white.MoluchClient.get().configManager().rename(var1, var2)) {
               GuiSounds.editCommit();
            } else {
               GuiSounds.editCancel();
            }
         }
      }
   }

   private void cancelRename() {
      if (this.renameActive) {
         this.renameActive = false;
         this.renameBuffer = "";
         this.renameTarget = null;
         GuiSounds.editCancel();
      }
   }

   private String generateConfigName() {
      HashSet var1 = new HashSet<>(ru.white.MoluchClient.get().configManager().listConfigs());
      String[] var2 = new String[]{"кфг", "конфиг"};
      Random var3 = new Random();

      for (int var4 = 0; var4 < 32; var4++) {
         String var5 = var2[var3.nextInt(var2.length)] + " " + (var3.nextInt(9000) + 1000);
         if (!var1.contains(var5)) {
            return var5;
         }
      }

      return "кфг " + Long.toString(System.currentTimeMillis(), 36);
   }

   private void createRandomConfig() {
      String var1 = this.generateConfigName();
      ru.white.MoluchClient.get().configManager().save(var1);
      this.flashConfig(var1);
      GuiSounds.editCommit();
   }

   private void copyToClipboard(String var1) {
      if (mc != null && mc.keyboardHandler != null) {
         mc.keyboardHandler.setClipboard(var1);
      }
   }

   private void drawPanelIcon(boolean var1, float var2, float var3, float var4, int var5, String var6, boolean var7) {
      this.drawGifIconCentered(var1 ? "configs" : "friends", var6, var7, var2, var3, var4, var5);
   }

   private void drawFolderGlyph(float var1, float var2, int var3, boolean var4) {
      this.drawGifIconCentered("folderconfig", "gif:openfolder", var4, var1, var2, 10.0F * S, var3);
   }

   private void openConfigsFolder() {
      try {
         File var1 = ru.white.MoluchClient.get().configManager().getConfigDir().toFile();
         if (!var1.exists()) {
            var1.mkdirs();
         }

         com.mojang.blaze3d.Blaze3D.openPath(var1.toPath());
         GuiSounds.button();
      } catch (Exception var2) {
      }
   }

   private boolean fullSidePanels() {
      ClickGuiModule var1 = this.clickGui();
      return var1 == null || var1.fullPanels.getValue();
   }

   private float[] sidePanelRect(float var1, float var2, float var3, float var4) {
      return this.fullSidePanels()
         ? new float[]{var1 + 6.0F * S + 36.0F * S, var2 + 6.0F * S + 26.0F * S, var3 - 48.0F * S, var4 - 12.0F * S - 26.0F * S}
         : new float[]{var1 + 6.0F * S + 36.0F * S + 140.0F * S + 6.0F * S, var2 + 6.0F * S + 26.0F * S, var3 - 194.0F * S, var4 - 12.0F * S - 26.0F * S};
   }

   private int sidePanelCols(float var1) {
      return var1 >= 320.0F * S ? 2 : 1;
   }

   private List<float[]> sideCardLayout(List<String> var1, float var2, float var3, float var4) {
      ArrayList var5 = new ArrayList(var1.size());
      int var6 = this.sidePanelCols(var3);
      float var7 = 6.0F * S;
      float var8 = (var3 - 10.0F * S - var7 * (float)(var6 - 1)) / (float)var6;
      float var9 = 36.0F * S;

      for (int var10 = 0; var10 < var1.size(); var10++) {
         int var11 = var10 % var6;
         float var12 = var2 + 5.0F * S + (float)var11 * (var8 + var7);
         float var13 = var4 - this.sideScrollAnim + (float)(var10 / var6) * (var9 + 5.0F * S);
         var5.add(new float[]{var12, var13, var8, var9});
      }

      return var5;
   }

   private AnimatedGifRenderer uiGifColored(String var1) {
      String var2 = "textures/ui/" + var1 + ".gif";
      if (this.missingGifsColored.contains(var2)) {
         return null;
      } else {
         AnimatedGifRenderer var3 = this.uiGifsColored.get(var2);
         if (var3 != null) {
            return var3;
         } else {
            try {
               Optional var4 = mc.getResourceManager().getResource(Identifier.fromNamespaceAndPath("client", var2));
               if (var4.isPresent()) {
                  AnimatedGifRenderer var7;
                  try (InputStream var5 = ((Resource)var4.get()).open()) {
                     AnimatedGifRenderer var6 = new AnimatedGifRenderer(var5, true);
                     this.uiGifsColored.put(var2, var6);
                     var7 = var6;
                  }

                  return var7;
               }
            } catch (Exception var10) {
               var10.printStackTrace();
            }

            this.missingGifsColored.add(var2);
            return null;
         }
      }
   }

   private void drawColoredGif(GuiGraphicsExtractor var1, String var2, String var3, float var4, float var5, float var6, float var7) {
      AnimatedGifRenderer var8 = this.uiGifColored(var2);
      if (var8 != null && var8.isLoaded()) {
         if (this.playingGifs.add(var3)) {
            var8.reset();
         }

         var8.draw(var1, (int)var4, (int)var5, (int)var6, (int)var6, var7);
      }
   }

   private void drawWhiteGif(GuiGraphicsExtractor var1, String var2, String var3, float var4, float var5, float var6, float var7) {
      AnimatedGifRenderer var8 = this.uiGif(var2);
      if (var8 != null && var8.isLoaded()) {
         if (this.playingGifs.add(var3)) {
            var8.reset();
         }

         var8.draw(var1, (int)var4, (int)var5, (int)var6, (int)var6, var7);
      }
   }

   private void renderSidePanelEmpty(
      GuiGraphicsExtractor var1, FontHelper var2, float var3, float var4, float var5, float var6, float var7, float var8
   ) {
      this.sideEmptyAnim.setDirection(EasingDirection.FORWARDS);
      float var9 = this.sideEmptyAnim.getOutput();
      if (!(var9 <= 0.001F)) {
         boolean var10 = this.sidePanel == ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli.CONFIGS;
         float var11 = var8 - this.sideScrollAnim + 4.0F * S;
         float var12 = var5 + var7 - 4.0F * S;
         float var13 = var4 + var6 / 2.0F;
         float var14 = (var11 + var12) / 2.0F;
         double var15 = (double)(System.currentTimeMillis() % 2400L) / 2400.0;
         float var17 = (float)Math.sin(var15 * Math.PI * 2.0) * 2.5F * S;
         float var18 = 0.5F + 0.5F * (float)Math.sin((double)System.currentTimeMillis() / 900.0 * Math.PI);
         float var19 = 80.0F * S * (0.85F + 0.15F * var9);
         float var20 = var14 - var19 / 2.0F - 10.0F * S + var17;
         DrawUtils.Shape.glow(
            var13 - var19 / 2.0F,
            var20,
            var19,
            var19,
            ColorUtils.replAlpha(ColorUtils.client(), var3 * var9 * (0.1F + 0.06F * var18)),
            var19 / 2.0F,
            10.0F,
            1.0F
         );
         if (var10) {
            this.drawColoredGif(var1, "nocfg", "gif:empty:" + this.sidePanel, var13 - var19 / 2.0F, var20, var19, var3 * var9);
         } else {
            this.drawWhiteGif(var1, "nofriend", "gif:empty:" + this.sidePanel, var13 - var19 / 2.0F, var20, var19, var3 * var9);
         }

         String var21 = var10 ? "У тебя еще нет конфигов, создай!" : "У тебя еще нет друзей, я тебя понимаю(";
         var2.drawCentered(var21, var13, var20 + var19 + 12.0F * S, 7.0F * S, ColorUtils.getColor(255, var3 * var9 * (0.5F + 0.15F * var18)));
      }
   }

   private void renderSidePanel(GuiGraphicsExtractor var1, FontHelper var2, float var3, float var4, float var5, float var6, float var7) {
      GlScissorStack.enable(var4, var5, var6, var7, 2.0F);
      this.sideScrollAnim = this.sideScrollAnim + (this.sideScrollTarget - this.sideScrollAnim) * 0.2F;
      float var8 = (float)this.lastMouseX;
      float var9 = (float)this.lastMouseY;
      float var10 = var4 + 5.0F * S;
      float var11 = var6 - 10.0F * S;
      float var12 = var5 + 4.0F * S - this.sideScrollAnim;
      boolean var13 = this.sidePanel == ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli.CONFIGS;
      float var14 = 30.0F * S;
      boolean var15 = RenderMathUtils.isHovered(var8, var9, var10, var12, var11, var14);
      AnimationEasing var16 = this.chipAnim("side:create");
      var16.setDirection(var15 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
      float var17 = var16.getOutput();
      DrawUtils.Shape.glow(var10, var12, var11, var14, ColorUtils.getColor(0, 0.05F * var3), 6.0F * S, 7.0F, 1.0F);
      DrawUtils.Shape.rect(
         var10,
         var12,
         var11,
         var14,
         ColorUtils.overCol(
            ColorUtils.getColor(0, 0.15F * var3), ColorUtils.replAlpha(ColorUtils.client(), 0.1F * var3), var17
         ),
         6.0F * S
      );
      DrawUtils.Shape.outline(
         var10, var12, var11, var14, 0.5F * S, ColorUtils.replAlpha(ColorUtils.client(), var3 * (0.18F + 0.6F * var17)), 6.0F * S
      );
      float var18 = var10 + 11.5F * S;
      float var19 = var12 + var14 / 2.0F;
      int var20 = ColorUtils.replAlpha(
         ColorUtils.client(), var3 * Math.min(1.0F, 0.42F + 0.58F * Math.max(var17, !var13 && this.panelInputActive ? 1.0F : 0.0F))
      );
      this.drawPanelIcon(var13, var18, var19, 13.0F * S, var20, "gif:create:" + this.sidePanel, var15);
      String var21 = var13 ? "Создать новый конфиг" : "Добавить друга";
      String var22 = var13 ? "Нажмите — имя сгенерируется само" : "Введите никнейм...";
      var2.draw(var21, var10 + 22.0F * S, var12 + 8.0F * S, 6.5F * S, ColorUtils.getColor(255, var3 * (0.52F + 0.38F * var17)));
      var2.draw(var22, var10 + 22.0F * S, var12 + 17.5F * S, 5.0F * S, ColorUtils.getColor(255, var3 * (0.28F + 0.27F * var17)));
      float var23 = var10 + var11 - 15.0F * S;
      int var25 = ColorUtils.overCol(
         ColorUtils.getColor(255, var3 * (0.4F + 0.5F * var17)),
         ColorUtils.replAlpha(ColorUtils.client(), var3),
         !var13 && this.panelInputActive ? 1.0F : var17
      );
      DrawUtils.Shape.rect(
         var23 - 6.5F * S,
         var19 - 6.5F * S,
         13.0F * S,
         13.0F * S,
         ColorUtils.overCol(
            ColorUtils.getColor(255, 0.06F * var3), ColorUtils.replAlpha(ColorUtils.client(), 0.14F * var3), var17
         ),
         6.5F * S
      );
      DrawUtils.Shape.rect(var23 - 3.0F * S, var19 - 0.55F * S, 6.0F * S, 1.1F * S, var25, 0.55F * S);
      DrawUtils.Shape.rect(var23 - 0.55F * S, var19 - 3.0F * S, 1.1F * S, 6.0F * S, var25, 0.55F * S);
      if (var13) {
         float var26 = var23 - 16.0F * S;
         boolean var27 = RenderMathUtils.isHovered(var8, var9, var26 - 8.5F * S, var19 - 8.5F * S, 17.0F * S, 17.0F * S);
         AnimationEasing var28 = this.chipAnim("side:folder");
         var28.setDirection(var27 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
         float var29 = var28.getOutput();
         int var30 = ColorUtils.replAlpha(ColorUtils.client(), var3 * (0.4F + 0.6F * var29));
         this.drawFolderGlyph(var26, var19, var30, var27);
      }

      var12 += var14 + 5.0F * S;
      this.panelInputAnim.setDirection(this.panelInputActive ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
      float var71 = this.panelInputAnim.getOutput();
      if (var71 > 0.01F) {
         float var72 = 22.0F * S;
         DrawUtils.Shape.rect(var10, var12, var11, var72, ColorUtils.getColor(25, 0.3F * var3 * var71), 5.0F * S);
         DrawUtils.Shape.outline(
            var10, var12, var11, var72, 0.5F * S, ColorUtils.replAlpha(ColorUtils.client(), var3 * var71), 5.0F * S
         );
         boolean var74 = System.currentTimeMillis() / 400L % 2L == 0L;
         float var76 = var10 + 7.0F * S;
         float var78 = var12 + 7.0F * S;
         if (this.panelInputBuffer.isEmpty()) {
            var2.draw("Ник игрока...", var76, var78, 6.5F * S, ColorUtils.getColor(255, var3 * var71 * 0.28F));
         } else {
            var2.draw(this.panelInputBuffer, var76, var78, 6.5F * S, ColorUtils.getColor(255, var3 * var71 * 0.85F));
         }

         float var31 = var76 + Math.min(var2.getWidth(this.panelInputBuffer, 6.5F * S), var11 - 14.0F * S) + 1.0F * S;
         DrawUtils.Shape.rect(
            var31,
            var12 + 6.5F * S,
            0.6F * S,
            7.0F * S,
            ColorUtils.replAlpha(ColorUtils.client(), var3 * var71 * (var74 ? 0.9F : 0.15F)),
            0.3F * S
         );
         var12 += (var72 + 5.0F * S) * var71;
      }

      List var73 = this.sidePanelItems();
      float var75 = var12 + 13.0F * S;
      List var77 = this.sideCardLayout(var73, var4, var6, var75);
      int var79 = this.sidePanelCols(var6);
      String var80 = var13 ? "ЛКМ — загрузить · ПКМ — удалить" : "ЛКМ — копировать · ПКМ — удалить";
      if (var13) {
         for (int var32 = 0; var32 < var73.size(); var32++) {
            float[] var33 = (float[])var77.get(var32);
            float var34 = var33[0];
            float var35 = var33[1];
            float var36 = var33[2];
            float var37 = var33[3];
            float var38 = var34 + var36 - 5.0F * S - 12.0F * S;
            float var39 = 9.0F * S;
            float var40 = var38 - 13.0F * S;
            float var41 = var40 - 11.0F * S;
            float var42 = var35 + var37 / 2.0F;
            if (RenderMathUtils.isHovered(var8, var9, var41 - var39 / 2.0F, var42 - var39 / 2.0F, var39, var39)) {
               var80 = "Сохранить конфиг";
               break;
            }

            if (RenderMathUtils.isHovered(var8, var9, var40 - var39 / 2.0F, var42 - var39 / 2.0F, var39, var39)) {
               var80 = "Удалить конфиг";
               break;
            }
         }
      }

      var2.draw(var80, var10 + 2.0F * S, var12, 5.0F * S, ColorUtils.getColor(255, var3 * 0.26F));
      var12 += 13.0F * S;
      if (var73.isEmpty()) {
         this.sideEmptyAnim.setDirection(EasingDirection.FORWARDS);
         this.renderSidePanelEmpty(var1, var2, var3, var4, var5, var6, var7, var75);
         this.sideMaxScroll = 0.0F;
         GlScissorStack.disable();
      } else {
         this.sideEmptyAnim.setDirection(EasingDirection.BACKWARDS);
         String var81 = var13 ? ru.white.MoluchClient.get().configManager().getCurrentName() : null;
         this.renameAnim.setDirection(this.renameActive ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);

         for (int var82 = 0; var82 < var73.size(); var82++) {
            String var84 = (String)var73.get(var82);
            float[] var86 = (float[])var77.get(var82);
            float var87 = var86[0];
            float var88 = var86[1];
            float var89 = var86[2];
            float var90 = var86[3];
            boolean var91 = var88 + var90 >= var5 && var88 <= var5 + var7;
            if (var91) {
               boolean var92 = RenderMathUtils.isHovered(var8, var9, var87, var88, var89, var90);
               AnimationEasing var93 = this.chipAnim("side:" + this.sidePanel + ":" + var84);
               var93.setDirection(var92 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
               float var43 = var93.getOutput();
               boolean var44 = var84.equals(var81);
               boolean var45 = this.renameActive && var13 && var84.equals(this.renameTarget);
               DrawUtils.Shape.rect(
                  var87,
                  var88,
                  var89,
                  var90,
                  ColorUtils.overCol(
                     ColorUtils.getColor(0, 0.15F * var3),
                     ColorUtils.overCol(
                        ColorUtils.getColor(25, 0.3F * var3), ColorUtils.replAlpha(ColorUtils.client(), 0.1F * var3), var43
                     ),
                     var43
                  ),
                  5.0F * S
               );
               DrawUtils.Shape.outline(
                  var87,
                  var88,
                  var89,
                  var90,
                  0.5F * S,
                  ColorUtils.replAlpha(
                     var44 ? ColorUtils.client() : ColorUtils.getColor(255), var3 * ((var44 ? 0.32F : 0.05F) + 0.45F * var43)
                  ),
                  5.0F * S
               );
               float var46 = var13 ? this.configFlash(var84) : 0.0F;
               if (var46 > 0.01F) {
                  DrawUtils.Shape.rect(
                     var87, var88, var89, var90, ColorUtils.replAlpha(ColorUtils.client(), var3 * 0.22F * var46), 5.0F * S
                  );
                  DrawUtils.Shape.outline(
                     var87, var88, var89, var90, 1.1F * S, ColorUtils.replAlpha(ColorUtils.client(), var3 * 0.85F * var46), 5.0F * S
                  );
               }

               float var47 = 12.0F * S;
               float var48 = 7.0F * S;
               float var49 = var87 + var89 - 5.0F * S - var47;
               float var50 = 9.0F * S;
               float var51;
               float var52;
               if (var13) {
                  var51 = var49 - 13.0F * S;
                  var52 = var51 - 11.0F * S;
               } else {
                  var51 = var87 + var89 - 14.0F * S;
                  var52 = var51 - 11.0F * S;
               }

               float var53 = var87 + 18.0F * S;
               float var54 = var13 ? var49 : var51;
               float var55 = Math.max(10.0F * S, (var92 ? var52 - var50 / 2.0F - 2.0F * S : var54 - 2.0F * S) - var53);
               if (var45) {
                  float var56 = this.renameAnim.getOutput();
                  float var57 = 15.0F * S;
                  float var58 = var88 + (var90 - var57) / 2.0F;
                  float var59 = var87 + 5.0F * S;
                  float var60 = var89 - 10.0F * S;
                  DrawUtils.Shape.rect(
                     var59,
                     var58,
                     var60,
                     var57,
                     ColorUtils.overCol(
                        ColorUtils.getColor(25, 0.35F * var3 * var56),
                        ColorUtils.replAlpha(ColorUtils.client(), 0.08F * var3 * var56),
                        var43
                     ),
                     3.5F * S
                  );
                  DrawUtils.Shape.outline(
                     var59, var58, var60, var57, 0.5F * S, ColorUtils.replAlpha(ColorUtils.client(), var3 * var56), 3.5F * S
                  );
                  var2.draw(this.renameBuffer, var59 + 5.0F * S, var58 + 4.2F * S, 6.5F * S, ColorUtils.getColor(255, var3 * var56 * 0.9F));
                  boolean var61 = System.currentTimeMillis() / 400L % 2L == 0L;
                  float var62 = var59 + 5.0F * S + Math.min(var2.getWidth(this.renameBuffer, 6.5F * S), var60 - 10.0F * S) + 1.0F * S;
                  DrawUtils.Shape.rect(
                     var62,
                     var58 + 4.0F * S,
                     0.6F * S,
                     7.0F * S,
                     ColorUtils.replAlpha(ColorUtils.client(), var3 * var56 * (var61 ? 0.9F : 0.15F)),
                     0.3F * S
                  );
               } else {
                  float var94 = var88 + var90 / 2.0F;
                  int var95 = ColorUtils.replAlpha(
                     ColorUtils.client(), var3 * Math.min(1.0F, 0.45F + 0.55F * Math.max(var43, var44 ? 0.9F : 0.0F))
                  );
                  this.drawGifIconCentered(
                     var13 ? "folderconfig" : "friends", "gif:row:" + this.sidePanel + ":" + var84, var92, var87 + 9.0F * S, var94, 11.5F * S, var95
                  );
                  int var96 = ColorUtils.getColor(255, var3 * (0.55F + 0.35F * var43));
                  float var97 = Math.min(var2.getWidth(var84, 6.5F * S), var55);
                  this.sideNameWidths.put(this.sidePanel + ":" + var84, var97);
                  String var98 = null;
                  if (var13) {
                     long var99 = ru.white.MoluchClient.get().configManager().getCreatedAt(var84);
                     if (var99 > 0L) {
                        var98 = ConfigManager.formatCreatedAt(var99);
                     }
                  }

                  float var100 = var2.getHeight(6.5F * S);
                  float var101 = var2.getHeight(4.7F * S);
                  float var63 = var100 + 1.6F * S + var101;
                  float var64 = var98 != null ? var94 - var63 / 2.0F : var88 + (var90 - 8.0F * S) / 2.0F;
                  var2.drawFadingText(var84, var53, var64, var55, var96, 6.5F * S);
                  if (var98 != null) {
                     int var65 = ColorUtils.getColor(255, var3 * (0.24F + 0.26F * var43));
                     var2.draw(var98, var53, var64 + var100 + 1.6F * S, 4.7F * S, var65);
                  }

                  if (var13 && var92 && var43 > 0.02F) {
                     DrawUtils.Shape.rect(
                        var53,
                        var64 + var100 + 0.8F * S,
                        var97,
                        0.6F * S,
                        ColorUtils.replAlpha(ColorUtils.client(), var3 * var43 * 0.55F),
                        0.3F * S
                     );
                  }

                  if (var13) {
                     AnimationEasing var102 = this.configToggleAnim(var84);
                     var102.setDirection(var44 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
                     float var66 = var102.getOutput();
                     DrawUtils.Shape.rect(
                        var49,
                        var94 - var48 / 2.0F,
                        var47,
                        var48,
                        ColorUtils.overCol(
                           ColorUtils.getColor(0, 0.2F * var3),
                           ColorUtils.replAlpha(ColorUtils.client(), 0.55F * var3),
                           Math.max(var66, var43 * 0.35F)
                        ),
                        var48 / 2.0F
                     );
                     float var67 = var49 + 1.0F * S + var66 * (var47 - 6.0F * S);
                     float var68 = 0.3F + 0.2F * var43 + (0.65F - 0.2F * var43) * var66;
                     DrawUtils.Shape.rect(
                        var67, var94 - var48 / 2.0F + 1.0F * S, 5.0F * S, 5.0F * S, ColorUtils.getColor(255, var3 * var68), 2.5F * S
                     );
                  }

                  if (var92) {
                     int var103 = ColorUtils.replAlpha(ColorUtils.client(), var3 * var43);
                     this.drawGifIconCentered("savecfg", "gif:save:" + this.sidePanel + ":" + var84, true, var52, var94, var50, var103);
                     int var104 = ColorUtils.replAlpha(ColorUtils.client(), var3 * var43);
                     this.drawGifIconCentered("deleteconfig", "gif:delete:" + this.sidePanel + ":" + var84, true, var51, var94, var50, var104);
                  }
               }
            }
         }

         int var83 = (var73.size() + var79 - 1) / var79;
         float var85 = var75 + (float)var83 * (36.0F * S + 5.0F * S) - 5.0F * S;
         this.sideMaxScroll = Math.max(0.0F, var85 - (var5 + var7 - 4.0F * S));
         if (this.sideScrollTarget > this.sideMaxScroll) {
            this.sideScrollTarget = this.sideMaxScroll;
         }

         GlScissorStack.disable();
      }
   }

   private boolean handleSidePanelClick(float var1, float var2, int var3, float var4, float var5, float var6, float var7) {
      float[] var8 = this.sidePanelRect(var4, var5, var6, var7);
      float var9 = var8[0];
      float var10 = var8[1];
      float var11 = var8[2];
      float var12 = var8[3];
      if (!RenderMathUtils.isHovered(var1, var2, var9, var10, var11, var12)) {
         if (this.panelInputActive) {
            this.commitPanelInput();
            return true;
         } else if (this.renameActive) {
            this.commitRename();
            return true;
         } else {
            return false;
         }
      } else {
         float var13 = var9 + 5.0F * S;
         float var14 = var11 - 10.0F * S;
         float var15 = var10 + 4.0F * S - this.sideScrollAnim;
         boolean var16 = this.sidePanel == ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli.CONFIGS;
         float var17 = 30.0F * S;
         float var18 = var13 + var14 - 31.0F * S;
         float var19 = var15 + var17 / 2.0F;
         if (var16 && RenderMathUtils.isHovered(var1, var2, var18 - 8.5F * S, var19 - 8.5F * S, 17.0F * S, 17.0F * S)) {
            if (var3 == 0) {
               this.openConfigsFolder();
            }

            return true;
         } else if (RenderMathUtils.isHovered(var1, var2, var13, var15, var14, var17)) {
            if (var3 == 0 && this.renameActive) {
               this.commitRename();
            }

            if (var3 == 0 && !this.panelInputActive) {
               if (var16) {
                  this.createRandomConfig();
               } else {
                  this.panelInputActive = true;
                  this.panelInputBuffer = "";
                  GuiSounds.editStart();
               }
            }

            return true;
         } else {
            var15 += var17 + 5.0F * S;
            float var20 = this.panelInputAnim.getOutput();
            if (var20 > 0.01F) {
               float var21 = 22.0F * S;
               if (RenderMathUtils.isHovered(var1, var2, var13, var15, var14, var21)) {
                  return true;
               }

               var15 += (var21 + 5.0F * S) * var20;
            }

            float var43 = var15 + 13.0F * S;
            List var22 = this.sidePanelItems();
            List var23 = this.sideCardLayout(var22, var9, var11, var43);
            if (var16) {
               ru.white.MoluchClient.get().configManager().getCurrentName();
            } else {
               Object var10000 = null;
            }

            for (int var25 = 0; var25 < var22.size(); var25++) {
               String var26 = (String)var22.get(var25);
               float[] var27 = (float[])var23.get(var25);
               float var28 = var27[0];
               float var29 = var27[1];
               float var30 = var27[2];
               float var31 = var27[3];
               boolean var32 = var29 + var31 >= var10 && var29 <= var10 + var12;
               if (var32 && RenderMathUtils.isHovered(var1, var2, var28, var29, var30, var31)) {
                  float var33 = var29 + var31 / 2.0F;
                  float var34 = 9.0F * S;
                  float var35 = 12.0F * S;
                  float var36 = var28 + var30 - 5.0F * S - var35;
                  float var37;
                  float var38;
                  if (var16) {
                     var37 = var36 - 13.0F * S;
                     var38 = var37 - 11.0F * S;
                  } else {
                     var37 = var28 + var30 - 14.0F * S;
                     var38 = var37 - 11.0F * S;
                  }

                  float var39 = var28 + 18.0F * S;
                  if (this.renameActive && var16 && var26.equals(this.renameTarget)) {
                     return true;
                  }

                  if (var3 == 0 && var16) {
                     Float var40 = this.sideNameWidths.get(this.sidePanel + ":" + var26);
                     float var41 = var40 == null ? 0.0F : var40;
                     if (var41 > 0.5F && RenderMathUtils.isHovered(var1, var2, var39, var29, var41, var31)) {
                        if (this.renameActive) {
                           this.commitRename();
                        }

                        this.startRename(var26);
                        return true;
                     }
                  }

                  if (var3 == 1) {
                     if (var16) {
                        ru.white.MoluchClient.get().configManager().delete(var26);
                     } else {
                        ru.white.MoluchClient.get().friendManager().remove(var26);
                     }

                     GuiSounds.button();
                     return true;
                  }

                  if (var3 == 0 && RenderMathUtils.isHovered(var1, var2, var37 - var34 / 2.0F, var33 - var34 / 2.0F, var34, var34)) {
                     if (var16) {
                        ru.white.MoluchClient.get().configManager().delete(var26);
                     } else {
                        ru.white.MoluchClient.get().friendManager().remove(var26);
                     }

                     GuiSounds.button();
                     return true;
                  }

                  if (var3 == 0 && RenderMathUtils.isHovered(var1, var2, var38 - var34 / 2.0F, var33 - var34 / 2.0F, var34, var34)) {
                     if (var16) {
                        ru.white.MoluchClient.get().configManager().saveWithoutSelect(var26);
                        GuiSounds.editCommit();
                     } else {
                        this.copyToClipboard(var26);
                        GuiSounds.button();
                     }

                     return true;
                  }

                  if (var3 == 0) {
                     if (var16) {
                        if (ru.white.MoluchClient.get().configManager().load(var26)) {
                           this.flashConfig(var26);
                           GuiSounds.toggle(true);
                        } else {
                           GuiSounds.editCancel();
                        }
                     } else {
                        this.copyToClipboard(var26);
                        GuiSounds.button();
                     }
                  }

                  return true;
               }
            }

            return true;
         }
      }
   }

   private void drawSideRailButton(
      AnimationEasing var1,
      ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli var2,
      float var3,
      float var4,
      float var5
   ) {
      boolean var6 = this.sidePanel == var2;
      boolean var7 = RenderMathUtils.isHovered((float)this.lastMouseX, (float)this.lastMouseY, var3, var4, 16.0F * S, 16.0F * S);
      var1.setDirection(!var6 && !var7 ? EasingDirection.BACKWARDS : EasingDirection.FORWARDS);
      float var8 = var1.getOutput();
      DrawUtils.Shape.outline(
         var3 - 1.0F * S * var8 + 1.0F * S,
         var4 - 1.0F * S * var8 + 1.0F * S,
         16.0F * S + 2.0F * S * var8 - 2.0F * S,
         16.0F * S + 2.0F * S * var8 - 2.0F * S,
         0.5F * S,
         ColorUtils.replAlpha(ColorUtils.client(), var5 * var8 * (var6 ? 1.0F : 0.55F)),
         5.0F * S
      );
      int var9 = ColorUtils.replAlpha(ColorUtils.client(), var5 * (0.4F + 0.6F * var8));
      this.drawPanelIcon(
         var2 == ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli.CONFIGS,
         var3 + 8.0F * S,
         var4 + 8.0F * S,
         10.0F * S,
         var9,
         "gif:rail:" + var2,
         var6 || var7
      );
   }

   public void openHandsEditor() {
      this.beforeEditorOpen();
      this.handsEditor.open();
      GuiSounds.editor();
   }

   private void renderThemeCreator(float var1, float var2, float var3) {
      if (this.themeCreatorOpen) {
         this.themeCreatorAnim.update();
         float var4 = RenderMathUtils.clamp(this.themeCreatorAnim.get(), 0.0F, 1.0F);
         if (!(var4 <= 0.001F)) {
            float var6 = var2 + (1.0F - var4) * 12.0F * S;
            float var7 = 154.0F * S;
            float var8 = 94.0F * S;
            float var9 = var3 * var4;
            this.drawClickGuiSurface(var1, var6, var7, var8, var9, 7.0F * S);
            FontRegistry.sf_regular
               .draw("Новая тема", var1 + 9.0F * S, var6 + 7.0F * S, 7.0F * S, ColorUtils.getColor(255, var9 * 0.82F));
            FontRegistry.sf_regular
               .drawGradient(
                  "SkuikDLC",
                  var1 + 9.0F * S,
                  var6 + 19.0F * S,
                  Color.HSBtoRGB(this.themeCreatorHsb[0], this.themeCreatorHsb[1], this.themeCreatorHsb[2]),
                  ColorUtils.getColor(255, var9),
                  6.0F * S,
                  7
               );
            float var10 = var1 + 9.0F * S;
            float var11 = 101.0F * S;

            for (int var12 = 0; var12 < 3; var12++) {
               float var13 = var6 + (38.0F + (float)var12 * 11.0F) * S;
               byte var14 = 96;
               float var15 = var11 / (float)var14;

               for (int var16 = 0; var16 < var14; var16++) {
                  float var17 = (float)var16 / (float)(var14 - 1);

                  int var18 = switch (var12) {
                     case 0 -> Color.HSBtoRGB(var17, 1.0F, 1.0F);
                     case 1 -> Color.HSBtoRGB(this.themeCreatorHsb[0], var17, this.themeCreatorHsb[2]);
                     default -> Color.HSBtoRGB(this.themeCreatorHsb[0], this.themeCreatorHsb[1], var17);
                  };
                  DrawHelper.rect(
                     var10 + (float)var16 * var15, var13, var15 + 0.1F * S, 4.0F * S, ColorUtils.replAlpha(var18, var9 * 0.9F), 0.0F
                  );
               }

               DrawUtils.Shape.rect(
                  var10 + var11 * this.themeCreatorHsb[var12] - 2.0F * S,
                  var13 - 1.0F * S,
                  4.0F * S,
                  6.0F * S,
                  ColorUtils.getColor(255, var9),
                  2.0F * S
               );
            }

            float var19 = var1 + 117.0F * S;
            float var20 = var6 + 38.0F * S;
            int var21 = Color.HSBtoRGB(this.themeCreatorHsb[0], this.themeCreatorHsb[1], this.themeCreatorHsb[2]);
            DrawUtils.Shape.rect(
               var19, var20, 27.0F * S, 11.0F * S, ColorUtils.replAlpha(var21, var9 * 0.88F), 3.0F * S
            );
            DrawUtils.Shape.outline(
               var19, var20, 27.0F * S, 11.0F * S, 0.4F * S, ColorUtils.getColor(255, var9 * 0.35F), 3.0F * S
            );
            float var22 = var6 + 53.0F * S;
            DrawUtils.Shape.rect(
               var19, var22, 27.0F * S, 11.0F * S, ColorUtils.getColor(70, 205, 120, var9 * 0.82F), 3.0F * S
            );
            FontRegistry.sf_regular
               .drawCentered("OK", var19 + 13.5F * S, var22 + 3.0F * S, 5.5F * S, ColorUtils.getColor(255, var9));
         }
      }
   }

   private boolean handleThemeCreatorClick(float var1, float var2, int var3, float var4, float var5) {
      if (this.themeCreatorOpen && var3 == 0) {
         float var7 = var5 + (1.0F - RenderMathUtils.clamp(this.themeCreatorAnim.get(), 0.0F, 1.0F)) * 12.0F * S;
         if (!RenderMathUtils.isHovered(var1, var2, var4, var7, 154.0F * S, 94.0F * S)) {
            this.themeCreatorOpen = false;
            this.themeCreatorAnim.set(0.0);
            return false;
         } else if (RenderMathUtils.isHovered(var1, var2, var4 + 117.0F * S, var7 + 53.0F * S, 27.0F * S, 11.0F * S)) {
            Theme var12 = ThemeManager.get().createTheme("Theme");
            int var13 = Color.HSBtoRGB(this.themeCreatorHsb[0], this.themeCreatorHsb[1], this.themeCreatorHsb[2]);
            var12.set(0, 0xFF000000 | var13 & 16777215);
            var12.set(5, 0xFF000000 | var13 & 16777215);
            ThemeManager.get().saveTheme(var12);
            ru.white.MoluchClient.get().guiManager().setGuiTheme(var12);
            preSelectedTheme = var12;
            selectedTheme = var12;
            themes = ThemeManager.get().getThemes().toArray(Theme[]::new);
            this.themeCreatorOpen = false;
            this.themeCreatorAnim.set(0.0);
            GuiSounds.theme(themes.length - 1, themes.length);
            return true;
         } else {
            float var8 = var4 + 9.0F * S;
            float var9 = 101.0F * S;

            for (int var10 = 0; var10 < 3; var10++) {
               float var11 = var7 + (38.0F + (float)var10 * 11.0F) * S;
               if (RenderMathUtils.isHovered(var1, var2, var8, var11 - 3.0F * S, var9, 10.0F * S)) {
                  this.draggingThemeCreatorBar = var10;
                  this.updateThemeCreatorColor((var1 - var8) / var9);
                  return true;
               }
            }

            return true;
         }
      } else {
         return false;
      }
   }

   private void updateThemeCreatorColor(float var1) {
      if (this.draggingThemeCreatorBar >= 0) {
         this.themeCreatorHsb[this.draggingThemeCreatorBar] = RenderMathUtils.clamp(var1, 0.0F, 1.0F);
      }
   }

   public void openPreviewEditor(Module var1) {
      this.beforeEditorOpen();
      ModulePreviewEditor.getInstance().open(var1);
      GuiSounds.editor();
   }

   public void openCrosshairEditor() {
      this.beforeEditorOpen();
      CrosshairEditor.getInstance().open();
      GuiSounds.editor();
   }

   public void openModuleSettings(Class<? extends Module> var1) {
      Module var2 = ru.white.MoluchClient.get().moduleManager().get(var1);
      if (var2 != null) {
         this.select = var2;
         this.active = var2.getCategory();
         this.sidePanel = ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli.MODULES;
         this.settingScrollTarget = 0.0F;
         this.settingScrollAnim = 0.0F;
         GuiSounds.expand(true);
      }
   }

   private void beforeEditorOpen() {
      this.exit = false;
      this.glomalAnim.run(1.0, 0.2F, EasingFunctions.QUAD_OUT);
   }

   public void removed() {
      GuiEditorRegistry.closeAll();
      mc.textInputManager().stopTextInput(this);
      super.removed();
   }

   private void closeCheck() {
      if (this.exit && this.glomalAnim.isFinished()) {
         this.onClose();
         BackgroundMusic.stop();
         this.exit = false;
      }
   }

   public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
      boolean result = this.mouseClickedInternal(var1, var2);
      this.updateTextInput();
      return result;
   }

   private boolean mouseClickedInternal(MouseButtonEvent var1, boolean var2) {
      int mouseButton = MouseButtonConverter.fromSdl(var1.button());
      float var3 = (float)((int)(var1.x() / (double)this.scaleFix));
      float var4 = (float)((int)(var1.y() / (double)this.scaleFix));
      GuiEditor var5 = GuiEditorRegistry.active();
      if (var5 != null) {
         return var5.mouseClicked(var3, var4, mouseButton);
      } else if (this.bindingModule != null) {
         this.bindingModule = null;
         GuiSounds.bindReset();
         return true;
      } else if (this.activeBind != null) {
         if (this.activeBind.allowMouse && mouseButton >= 0 && mouseButton != 0 && mouseButton != 1) {
            this.activeBind.set(mouseButton);
            GuiSounds.bindSet();
         } else {
            GuiSounds.bindReset();
         }

         this.activeBind = null;
         return true;
      } else {
         if (this.activeString != null) {
            this.activeString.set(this.stringBuffer);
            this.activeString = null;
            GuiSounds.editCommit();
         }

         int var6 = (int)((float)mc.getWindow().getGuiScaledWidth() / this.scaleFix);
         int var7 = (int)((float)mc.getWindow().getGuiScaledHeight() / this.scaleFix);
         float var8 = 460.0F * S;
         float var9 = 280.0F * S;
         float var10 = (float)var6 / 2.0F - var8 / 2.0F;
         float var11 = (float)var7 / 2.0F - var9 / 2.0F;
         float var12 = 20.0F * S;
         float var13 = 78.0F * S;
         float var14 = var10 + 6.0F * S;
         float var15 = var11 - 5.0F * S - var12;
         float var16 = var10 + 6.0F * S + 36.0F * S;
         float var17 = var11 + 6.0F * S;
         if (RenderMathUtils.isHovered(var3, var4, var16, var17, 140.0F * S, 20.0F * S)) {
            if (mouseButton == 1) {
               this.clearSearch();
               searchActive = false;
               GuiSounds.searchClear();
            } else if (mouseButton == 0) {
               this.cancelPanelInput();
               if (this.sidePanelMode()) {
                  this.sidePanel = ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli.MODULES;
                  this.scrollTarget = 0.0F;
               }

               if (!searchActive) {
                  GuiSounds.editStart();
               }

               searchActive = true;
               this.searchTypeTime = System.currentTimeMillis();
            }

            return true;
         } else {
            searchActive = false;
            float var18 = var10 + 12.5F * S;
            float var19 = var15 + 5.7F * S;
            int var20 = 0;

            for (Theme var24 : themes) {
               if (RenderMathUtils.isHovered(var3, var4, var18, var19, 8.0F * S, 8.0F * S)) {
                  if (mouseButton == 0) {
                     animation14.reset();
                     preSelectedTheme = selectedTheme;
                     selectedTheme = var24;
                     ru.white.MoluchClient.get().guiManager().setGuiTheme(var24);
                     GuiSounds.theme(var20, themes.length);
                  } else if (mouseButton == 1 && !var24.builtin) {
                     ThemeManager.get().deleteTheme(var24);
                     selectedTheme = ThemeManager.get().getActive();
                     preSelectedTheme = selectedTheme;
                     themes = ThemeManager.get().getThemes().toArray(Theme[]::new);
                  }

                  return true;
               }

               var18 += 14.0F * S;
               var20++;
            }

            if (ThemeManager.get().canCreate()
               && RenderMathUtils.isHovered(var3, var4, var18, var19, 8.0F * S, 8.0F * S)
               && mouseButton == 0) {
               this.themeCreatorOpen = !this.themeCreatorOpen;
               if (this.themeCreatorOpen) {
                  this.themeCreatorAnim.set(0.0);
                  this.themeCreatorAnim.run(1.0, 0.28F, EasingFunctions.QUAD_OUT);
               } else {
                  this.themeCreatorAnim.set(0.0);
               }

               GuiSounds.expand(this.themeCreatorOpen);
               return true;
            } else if (ThemeManager.get().canCreate()
               && this.handleThemeCreatorClick(var3, var4, mouseButton, var10 + var8 + 12.0F * S, var11 + 6.0F * S)) {
               return true;
            } else {
               float var49 = var10 + 6.0F * S;
               float var50 = var11 + 6.0F * S;
               float var51 = 0.0F;

               for (ModuleCategory var27 : ModuleCategory.values()) {
                  if (this.categoryAvailable(var27)) {
                     var51 += 20.0F * S;
                  }
               }

               var51 += 54.0F * S;
               float var54 = var11 + var9 / 2.0F - var51 / 2.0F;
               int var56 = 0;

               for (ModuleCategory var29 : ModuleCategory.values()) {
                  if (this.categoryAvailable(var29)) {
                     boolean var30 = RenderMathUtils.isHovered(var3, var4, var49 + 30.0F * S / 2.0F - 16.0F * S / 2.0F, var54, 16.0F * S, 16.0F * S);
                     if (var30 && mouseButton == 0 && (this.active != var29 || this.searching() || this.sidePanelMode())) {
                        this.cancelPanelInput();
                        this.clearSearch();
                        this.sidePanel = ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli.MODULES;
                        if (this.active != var29) {
                           this.active = var29;
                           animCategoryReset.reset();
                        }

                        this.scrollTarget = 0.0F;
                        GuiSounds.category(var56, ModuleCategory.values().length - 1);
                     }

                     var54 += 20.0F * S;
                     var56++;
                  }
               }

               var54 += 14.0F * S;

               for (ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli var65 : SIDE_PANELS) {
                  float var67 = var49 + 30.0F * S / 2.0F - 16.0F * S / 2.0F;
                  if (RenderMathUtils.isHovered(var3, var4, var67, var54, 16.0F * S, 16.0F * S) && mouseButton == 0) {
                     if (this.sidePanel != var65) {
                        this.openSidePanel(var65);
                     }

                     return true;
                  }

                  var54 += 20.0F * S;
               }

               if (this.sidePanelMode() && this.handleSidePanelClick(var3, var4, mouseButton, var10, var11, var8, var9)) {
                  return true;
               } else if (!this.sidePanelMode()
                  && this.active == ModuleCategory.COSMETICS
                  && this.handleCosmeticsClick(var3, var4, mouseButton, var10, var11, var9)) {
                  return true;
               } else {
                  FontHelper var59 = FontRegistry.sf_regular;
                  float var62 = var10 + 6.0F * S + 36.0F * S + 5.0F * S;
                  float var64 = var11 + 6.0F * S + 30.0F * S - this.scrollAnim;
                  boolean var66 = RenderMathUtils.isHovered(
                     var3, var4, var10 + 6.0F * S + 36.0F * S, var11 + 6.0F * S + 26.0F * S, 140.0F * S, var9 - 12.0F * S - 26.0F * S
                  );

                  for (Module var31 : ru.white.MoluchClient.get().moduleManager().values()) {
                     float var32 = var31.getAnimation14().getOutput();
                     if (var32 > 0.001F) {
                        float var33 = this.descHeight(var59, var31.getDesc());
                        float var34 = Math.max(20.0F * S, 16.0F * S + var33 + 4.0F * S);
                        float var35 = var34 * var32;
                        if (var66 && var32 > 0.5F && RenderMathUtils.isHovered(var3, var4, var62, var64, 130.0F * S, var35)) {
                           String var36 = this.bindingModule == var31
                              ? "..."
                              : (var31.getKey() == -1 ? "n/a" : KeyName.keyName(var31.getKey()).replace("NONE", "n/a"));
                           float var37 = var59.getWidth(var36, 6.0F * S) + 9.0F * S;
                           float var38 = var62 + 130.0F * S - 14.0F * S - 5.0F * S - 5.0F * S - var37;
                           if (RenderMathUtils.isHovered(var3, var4, var38 - 2.0F * S, var64 + 2.0F * S, var37 + 4.0F * S, 14.0F * S)
                              && mouseButton == 0) {
                              this.bindingModule = var31;
                              GuiSounds.bindStart();
                              return true;
                           }

                           if (mouseButton == 2) {
                              this.bindingModule = var31;
                              GuiSounds.bindStart();
                              return true;
                           }

                           if (mouseButton == 0) {
                              var31.setEnabled(!var31.isEnabled());
                           }

                           if (mouseButton == 1) {
                              this.select = var31 == this.select ? null : var31;
                              this.settingScrollTarget = 0.0F;
                              this.settingScrollAnim = 0.0F;
                              GuiSounds.expand(this.select == var31);
                           }
                        }

                        var64 += var35 + 5.0F * S * var32;
                     }
                  }

                  float var69 = var10 + 6.0F * S + 36.0F * S + 140.0F * S + 6.0F * S;
                  float var70 = var11 + 6.0F * S + 26.0F * S;
                  float var71 = var8 - (6.0F * S + 36.0F * S + 6.0F * S + 140.0F * S + 6.0F * S);
                  float var72 = var9 - 12.0F * S - 26.0F * S;
                  if (!this.sidePanelMode() && RenderMathUtils.isHovered(var3, var4, var69, var70, var71, var72) && this.select != null) {
                     float var73 = var69 + 10.0F * S;
                     float var74 = var70 + 10.0F * S - this.settingScrollAnim;
                     float var75 = var71 - 20.0F * S;

                     for (Setting var77 : this.select.getSettings()) {
                        if (var77 instanceof FloatSetting var39) {
                           float var40 = this.visAnim(this.select, var39);
                           if (var40 > 0.01F) {
                              if (var39.getVisible().get()
                                 && mouseButton == 0
                                 && RenderMathUtils.isHovered(var3, var4, var73 + 3.0F * S, var74 + 11.0F * S, var75 - 6.0F * S, 13.0F * S)) {
                                 this.draggingSlider = var39;
                                 GuiSounds.sliderGrab();
                              }

                              var74 += 30.0F * S * var40;
                           }
                        }

                        if (var77 instanceof ModeSetting var78) {
                           float var85 = this.visAnim(this.select, var78);
                           if (var85 > 0.01F) {
                              float var41 = 15.0F * S + this.modeChipsHeight(var78, var75 - 12.0F * S) + 4.0F * S;
                              if (var78.getVisible().get() && mouseButton == 0) {
                                 float var42 = var75 - 12.0F * S;
                                 float var43 = 0.0F;
                                 float var44 = 0.0F;
                                 int var45 = 0;

                                 for (String var47 : var78.values) {
                                    float var48 = var59.getWidth(var47, 6.0F * S) + 8.0F * S;
                                    if (var43 + var48 > var42 && var43 > 0.0F) {
                                       var43 = 0.0F;
                                       var44 += 12.0F * S;
                                    }

                                    if (RenderMathUtils.isHovered(var3, var4, var73 + 6.0F * S + var43, var74 + 15.0F * S + var44, var48, 10.0F * S)) {
                                       if (!var47.equals(var78.getValue())) {
                                          GuiSounds.chip(var45, var78.values.size());
                                       }

                                       var78.set(var47);
                                    }

                                    var43 += var48 + 3.0F * S;
                                    var45++;
                                 }
                              }

                              var74 += (var41 + 5.0F * S) * var85;
                           }
                        }

                        if (var77 instanceof MultiBoolSetting var79) {
                           float var86 = this.visAnim(this.select, var79);
                           if (var86 > 0.01F) {
                              float var92 = 15.0F * S + this.multiChipsHeight(var79, var75 - 12.0F * S) + 4.0F * S;
                              if (var79.getVisible().get() && mouseButton == 0) {
                                 float var96 = var75 - 12.0F * S;
                                 float var100 = 0.0F;
                                 float var102 = 0.0F;

                                 for (BoolSetting var105 : var79.getValues()) {
                                    float var106 = var59.getWidth(var105.getName(), 6.0F * S) + 8.0F * S;
                                    if (var100 + var106 > var96 && var100 > 0.0F) {
                                       var100 = 0.0F;
                                       var102 += 12.0F * S;
                                    }

                                    if (RenderMathUtils.isHovered(var3, var4, var73 + 6.0F * S + var100, var74 + 15.0F * S + var102, var106, 10.0F * S)) {
                                       var105.set(!var105.getValue());
                                       GuiSounds.chipMulti(var105.getValue());
                                    }

                                    var100 += var106 + 3.0F * S;
                                 }
                              }

                              var74 += (var92 + 5.0F * S) * var86;
                           }
                        }

                        if (var77 instanceof BoolSetting var80) {
                           float var87 = this.visAnim(this.select, var80);
                           if (var87 > 0.01F) {
                              if (var80.getVisible().get()
                                 && mouseButton == 0
                                 && RenderMathUtils.isHovered(var3, var4, var73, var74, var75, 16.0F * S)) {
                                 var80.set(!var80.getValue());
                                 GuiSounds.toggle(var80.getValue());
                              }

                              var74 += 21.0F * S * var87;
                           }
                        }

                        if (var77 instanceof ButtonSetting var81) {
                           float var88 = this.visAnim(this.select, var81);
                           if (var88 > 0.01F) {
                              if (var81.getVisible().get()
                                 && mouseButton == 0
                                 && RenderMathUtils.isHovered(var3, var4, var73, var74, var75, 16.0F * S)) {
                                 var81.press();
                                 GuiSounds.button();
                              }

                              var74 += 21.0F * S * var88;
                           }
                        }

                        if (var77 instanceof KeybindSetting var82) {
                           float var89 = this.visAnim(this.select, var82);
                           if (var89 > 0.01F) {
                              if (var82.getVisible().get() && mouseButton == 0) {
                                 String var93 = var82.get() == -1 ? "n/a" : KeyName.keyName(var82.get());
                                 float var97 = var59.getWidth(var93, 6.0F * S) + 10.0F * S;
                                 if (RenderMathUtils.isHovered(
                                    var3, var4, var73 + var75 - 6.0F * S - var97 - 2.0F * S, var74 + 1.0F * S, var97 + 4.0F * S, 14.0F * S
                                 )) {
                                    this.activeBind = var82;
                                    GuiSounds.bindStart();
                                 }
                              }

                              var74 += 21.0F * S * var89;
                           }
                        }

                        if (var77 instanceof StringSetting var83) {
                           float var90 = this.visAnim(this.select, var83);
                           if (var90 > 0.01F) {
                              if (var83.getVisible().get() && mouseButton == 0) {
                                 String var94 = var83.getValue().isEmpty() ? "..." : var83.getValue();
                                 float var98 = Math.min(var59.getWidth(var94, 6.0F * S) + 10.0F * S, var75 * 0.55F);
                                 if (RenderMathUtils.isHovered(
                                    var3, var4, var73 + var75 - 6.0F * S - var98 - 2.0F * S, var74 + 1.0F * S, var98 + 4.0F * S, 14.0F * S
                                 )) {
                                    this.activeString = var83;
                                    this.stringBuffer = var83.getValue();
                                    GuiSounds.editStart();
                                 }
                              }

                              var74 += 21.0F * S * var90;
                           }
                        }

                        if (var77 instanceof ColorSetting var84) {
                           float var91 = this.visAnim(this.select, var84);
                           if (var91 > 0.01F) {
                              float var95 = var84.pickerAnim.getOutput();
                              float var99 = 16.0F * S + var95 * 35.0F * S;
                              if (var84.getVisible().get() && mouseButton == 0) {
                                 if (RenderMathUtils.isHovered(var3, var4, var73, var74, var75, 16.0F * S)) {
                                    var84.pickerOpen = !var84.pickerOpen;
                                    GuiSounds.picker(var84.pickerOpen);
                                 } else if (var84.pickerOpen) {
                                    for (int var101 = 0; var101 < 3; var101++) {
                                       float var103 = var74 + 18.0F * S + (float)(var101 * 12) * S;
                                       if (RenderMathUtils.isHovered(var3, var4, var73 + 6.0F * S, var103 - 3.0F * S, var75 - 12.0F * S, 10.0F * S)) {
                                          this.draggingColor = var84;
                                          this.draggingColorBar = var101;
                                          GuiSounds.sliderGrab();
                                       }
                                    }
                                 }
                              }

                              var74 += (var99 + 5.0F * S) * var91;
                           }
                        }
                     }
                  }

                  return this.handleModelViewerClick(var3, var4, mouseButton, (float)var6, (float)var7) ? true : super.mouseClicked(var1, var2);
               }
            }
         }
      }
   }

   public boolean mouseDragged(MouseButtonEvent var1, double var2, double var4) {
      GuiEditor var6 = GuiEditorRegistry.active();
      if (var6 != null) {
         return var6.mouseDragged((float)(var2 / (double)this.scaleFix), (float)(var4 / (double)this.scaleFix));
      } else if (this.draggingThemeColor >= 0 && selectedTheme != null && !selectedTheme.builtin) {
         float var11 = 460.0F * S;
         float var12 = (float)mc.getWindow().getGuiScaledWidth() / this.scaleFix;
         float var13 = var12 / 2.0F - var11 / 2.0F;
         float var14 = var11 - 28.0F * S;
         this.updateThemeColor(((float)var1.x() / this.scaleFix - (var13 + 14.0F * S)) / var14);
         return true;
      } else if (this.draggingThemeCreatorBar >= 0 && this.themeCreatorOpen) {
         float var7 = 460.0F * S;
         float var8 = (float)mc.getWindow().getGuiScaledWidth() / this.scaleFix;
         float var9 = var8 / 2.0F - var7 / 2.0F;
         float var10 = var9 + var7 + 12.0F * S;
         this.updateThemeCreatorColor(((float)var1.x() / this.scaleFix - (var10 + 9.0F * S)) / (101.0F * S));
         return true;
      } else if (this.modelViewerDragging && this.modelViewerOpen) {
         this.modelViewerYaw += (float)var2 * 0.8F;
         this.modelViewerPitch = Mth.clamp(this.modelViewerPitch + (float)var4 * 0.35F, -25.0F, 25.0F);
         return true;
      } else if (this.modelViewerDragging && this.active == ModuleCategory.COSMETICS) {
         this.cosmeticsPreviewYaw += (float)var2 * 0.8F;
         this.cosmeticsPreviewPitch = Mth.clamp(this.cosmeticsPreviewPitch + (float)var4 * 0.35F, -25.0F, 25.0F);
         return true;
      } else {
         return super.mouseDragged(var1, var2, var4);
      }
   }

   private void updateThemeColor(float var1) {
      if (this.draggingThemeColor >= 0 && selectedTheme != null && !selectedTheme.builtin) {
         var1 = RenderMathUtils.clamp(var1, 0.0F, 1.0F);
         int var2 = selectedTheme.get(this.draggingThemeColor);
         float[] var3 = Color.RGBtoHSB(var2 >> 16 & 0xFF, var2 >> 8 & 0xFF, var2 & 0xFF, null);
         var3[Mth.clamp(this.draggingThemeColorBar, 0, 2)] = var1;
         int var4 = Color.HSBtoRGB(var3[0], var3[1], var3[2]);
         selectedTheme.set(this.draggingThemeColor, 0xFF000000 | var4 & 16777215);
         ThemeManager.get().saveTheme(selectedTheme);
      }
   }

   public boolean mouseReleased(MouseButtonEvent var1) {
      int mouseButton = MouseButtonConverter.fromSdl(var1.button());
      GuiEditor var2 = GuiEditorRegistry.active();
      if (var2 != null) {
         return var2.mouseReleased(mouseButton);
      } else {
         this.modelViewerDragging = false;
         this.cosmeticsPreviewDragging = false;
         this.draggingThemeCreatorBar = -1;
         if (this.draggingSlider != null || this.draggingColor != null || this.draggingThemeColor >= 0) {
            GuiSounds.sliderRelease();
         }

         this.draggingSlider = null;
         this.draggingColor = null;
         this.draggingThemeColor = -1;
         return super.mouseReleased(var1);
      }
   }

   public boolean keyPressed(KeyEvent var1) {
      int var2 = KeyCodeConverter.fromSdl(var1.key());
      GuiEditor var3 = GuiEditorRegistry.active();
      if (var3 != null) {
         boolean var6 = var3.keyPressed(var2);
         if (var2 == 256 && !var6) {
            var3.saveAndExit();
         }

         return true;
      } else if (this.bindingModule != null) {
         boolean var5 = var2 == 256 || var2 == 261;
         this.bindingModule.setKey(var5 ? -1 : var2);
         this.bindingModule = null;
         if (var5) {
            GuiSounds.bindReset();
         } else {
            GuiSounds.bindSet();
         }

         return true;
      } else if (this.activeBind != null) {
         boolean var4 = var2 == 256 || var2 == 261;
         this.activeBind.set(var4 ? -1 : var2);
         this.activeBind = null;
         if (var4) {
            GuiSounds.bindReset();
         } else {
            GuiSounds.bindSet();
         }

         return true;
      } else if (this.renameActive) {
         if (var2 == 257 || var2 == 335) {
            this.commitRename();
         } else if (var2 == 256) {
            this.cancelRename();
         } else if (var2 == 259 && !this.renameBuffer.isEmpty()) {
            this.renameBuffer = this.renameBuffer.substring(0, this.renameBuffer.length() - 1);
            GuiSounds.erase();
         }

         return true;
      } else if (this.panelInputActive) {
         if (var2 == 257 || var2 == 335) {
            this.commitPanelInput();
         } else if (var2 == 256) {
            this.cancelPanelInput();
         } else if (var2 == 259 && !this.panelInputBuffer.isEmpty()) {
            this.panelInputBuffer = this.panelInputBuffer.substring(0, this.panelInputBuffer.length() - 1);
            GuiSounds.erase();
         }

         return true;
      } else if (searchActive) {
         if (var2 == 256) {
            if (!searchQuery.isEmpty()) {
               this.clearSearch();
            } else {
               searchActive = false;
            }

            GuiSounds.searchClear();
         } else if (var2 == 257 || var2 == 335) {
            searchActive = false;
            GuiSounds.editCommit();
         } else if (var2 == 259 && !searchQuery.isEmpty()) {
            searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
            this.searchChanged();
            GuiSounds.erase();
         }

         return true;
      } else if (this.activeString == null) {
         return super.keyPressed(var1);
      } else {
         if (var2 == 257 || var2 == 335) {
            this.activeString.set(this.stringBuffer);
            this.activeString = null;
            GuiSounds.editCommit();
         } else if (var2 == 256) {
            this.activeString = null;
            GuiSounds.editCancel();
         } else if (var2 == 259 && !this.stringBuffer.isEmpty()) {
            this.stringBuffer = this.stringBuffer.substring(0, this.stringBuffer.length() - 1);
            GuiSounds.erase();
         }

         return true;
      }
   }

   public boolean charTyped(CharacterEvent var1) {
      GuiEditor var2 = GuiEditorRegistry.active();
      if (var2 != null) {
         var2.charTyped(var1.codepointAsString());
         return true;
      } else if (this.panelInputActive) {
         if (var1.isAllowedChatCharacter() && this.panelInputBuffer.length() < 24) {
            String var5 = this.panelInputBuffer + var1.codepointAsString();
            if (this.sidePanel == ClickGuiScreen.iiliilliliilliliilliliillilliililliililiililli.CONFIGS) {
               var5 = sanitizeConfigName(var5);
            }

            if (!var5.isBlank()) {
               this.panelInputBuffer = var5;
               GuiSounds.type();
            }
         }

         return true;
      } else if (this.renameActive) {
         if (var1.isAllowedChatCharacter() && this.renameBuffer.length() < 24) {
            String var4 = sanitizeConfigName(this.renameBuffer + var1.codepointAsString());
            if (!var4.isBlank()) {
               this.renameBuffer = var4;
               GuiSounds.type();
            }
         }

         return true;
      } else if (searchActive) {
         if (var1.isAllowedChatCharacter() && searchQuery.length() < 24) {
            searchQuery = searchQuery + var1.codepointAsString();
            this.searchChanged();
            GuiSounds.type();
         }

         return true;
      } else if (this.activeString == null) {
         return super.charTyped(var1);
      } else {
         if (var1.isAllowedChatCharacter()) {
            String var3 = var1.codepointAsString();
            if (!this.activeString.isOnlyNumber() || var3.matches("[0-9.,-]+")) {
               this.stringBuffer = this.stringBuffer + var3;
               GuiSounds.type();
            }
         }

         return true;
      }
   }

   public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
      float var9 = (float)(var1 / (double)this.scaleFix);
      float var10 = (float)(var3 / (double)this.scaleFix);
      GuiEditor var11 = GuiEditorRegistry.active();
      if (var11 != null) {
         return var11.mouseScrolled(var9, var10, var7);
      } else {
         int var12 = (int)((float)mc.getWindow().getGuiScaledWidth() / this.scaleFix);
         int var13 = (int)((float)mc.getWindow().getGuiScaledHeight() / this.scaleFix);
         float var14 = 460.0F * S;
         float var15 = 280.0F * S;
         float var16 = (float)var12 / 2.0F - var14 / 2.0F;
         float var17 = (float)var13 / 2.0F - var15 / 2.0F;
         if (this.sidePanelMode()) {
            float[] var18 = this.sidePanelRect(var16, var17, var14, var15);
            if (RenderMathUtils.isHovered(var9, var10, var18[0], var18[1], var18[2], var18[3])) {
               float var19 = this.sideScrollTarget;
               this.sideScrollTarget = RenderMathUtils.clamp((float)((double)this.sideScrollTarget - var7 * 25.0 * (double)S), 0.0F, this.sideMaxScroll);
               if (this.sideScrollTarget != var19) {
                  GuiSounds.scroll();
               }

               return true;
            }
         }

         if (RenderMathUtils.isHovered(var9, var10, var16 + 6.0F * S + 36.0F * S, var17 + 6.0F * S + 26.0F * S, 140.0F * S, var15 - 12.0F * S - 26.0F * S)) {
            float var21 = this.scrollTarget;
            this.scrollTarget = RenderMathUtils.clamp((float)((double)this.scrollTarget - var7 * 25.0 * (double)S), 0.0F, this.maxScroll);
            if (this.scrollTarget != var21) {
               GuiSounds.scroll();
            }

            return true;
         } else if (RenderMathUtils.isHovered(
            var9,
            var10,
            var16 + 6.0F * S + 36.0F * S + 140.0F * S + 6.0F * S,
            var17 + 6.0F * S + 26.0F * S,
            var14 - (6.0F * S + 36.0F * S + 6.0F * S + 140.0F * S + 6.0F * S),
            var15 - 12.0F * S - 26.0F * S
         )) {
            float var20 = this.settingScrollTarget;
            this.settingScrollTarget = RenderMathUtils.clamp((float)((double)this.settingScrollTarget - var7 * 25.0 * (double)S), 0.0F, this.settingMaxScroll);
            if (this.settingScrollTarget != var20) {
               GuiSounds.scroll();
            }

            return true;
         } else {
            return super.mouseScrolled(var1, var3, var5, var7);
         }
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean shouldCloseOnEsc() {
      GuiEditor var1 = GuiEditorRegistry.active();
      if (var1 != null) {
         var1.saveAndExit();
         return false;
      } else {
         if (!this.exit) {
            this.glomalAnim.run(0.0, 0.3F, EasingFunctions.SINE_IN);
            this.exit = true;
            GuiSounds.close();
         }

         return false;
      }
   }

   @Environment(EnvType.CLIENT)
   static enum iiliilliliilliliilliliillilliililliililiililli {
      MODULES,
      CONFIGS,
      FRIENDS;
   }

   @Environment(EnvType.CLIENT)
   static final class MoluchClient {
      final float x;
      final float y;
      final float maxRadius;
      final float lifeMs;
      final float drift;
      final long born = System.currentTimeMillis();

      MoluchClient(float var1, float var2) {
         this.x = var1;
         this.y = var2;
         this.maxRadius = 10.0F + (float)Math.random() * 7.0F;
         this.lifeMs = 1400.0F + (float)Math.random() * 700.0F;
         this.drift = 4.0F + (float)Math.random() * 6.0F;
      }

      float progress() {
         return (float)(System.currentTimeMillis() - this.born) / this.lifeMs;
      }
   }
}

