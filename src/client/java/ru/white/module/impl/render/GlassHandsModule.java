package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.RenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ColorSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.GlassHandsRenderer;

import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@ModuleInfoAnnotation(
   name = "Glass Hands",
   category = ModuleCategory.RENDER,
   desc = "Делает руки и предметы стеклянными"
)
@Environment(EnvType.CLIENT)
public class GlassHandsModule extends Module {
   private static final Logger LOGGER = LoggerFactory.getLogger("client/GlassHands");
   private static GlassHandsModule instance;
   public BoolSetting enableBlur = new BoolSetting(this, "Блюр", true);
   public FloatSetting blurRadius = new FloatSetting(this, "Сила размытия", 2.5F, 1.0F, 5.0F, 0.1F)
      .setVisible(() -> this.enableBlur.getValue());
   public FloatSetting blurIterations = new FloatSetting(this, "Качество", 3.0F, 1.0F, 5.0F, 1.0F)
      .setVisible(() -> this.enableBlur.getValue());
   public FloatSetting saturation = new FloatSetting(this, "Насыщенность", 0.0F, 0.0F, 2.0F, 0.1F)
      .setVisible(() -> this.enableBlur.getValue());
   public ModeSetting shaderMode = new ModeSetting(this, "Режим шейдера", "None", "Glow", "Pretty", "Aurora", "Smoke", "Glass")
      .set("Glass");
   public ModeSetting shaderColorMode = new ModeSetting(this, "Цвет шейдера", "Тема", "Свой")
      .setVisible(() -> !this.shaderMode.is("None"));
   public ColorSetting shaderColor = new ColorSetting(this, "Цвет шейдера", -11085825)
      .setVisible(() -> !this.shaderMode.is("None") && this.shaderColorMode.is("Свой"));
   public FloatSetting waveSpeed = new FloatSetting(this, "Скорость волн", 1.2F, 0.1F, 5.0F, 0.1F)
      .setVisible(() -> this.shaderMode.is("Pretty") || this.shaderMode.is("Aurora"));
   public FloatSetting waveScale = new FloatSetting(this, "Размер волн", 1.0F, 1.0F, 3.0F, 0.1F)
      .setVisible(() -> this.shaderMode.is("Pretty") || this.shaderMode.is("Aurora"));
   public FloatSetting smokeDensity = new FloatSetting(this, "Плотность дыма", 1.0F, 0.1F, 3.0F, 0.1F)
      .setVisible(() -> this.shaderMode.is("Smoke"));
   public FloatSetting smokeSpeed = new FloatSetting(this, "Скорость дыма", 0.5F, 0.1F, 3.0F, 0.1F)
      .setVisible(() -> this.shaderMode.is("Smoke"));
   public FloatSetting smokeScale = new FloatSetting(this, "Размер дыма", 8.0F, 2.0F, 20.0F, 1.0F)
      .setVisible(() -> this.shaderMode.is("Smoke"));
   public FloatSetting smokeSpread = new FloatSetting(
         this, "Распространение дыма", 1.2F, 0.5F, 5.0F, 0.1F
      )
      .setVisible(() -> this.shaderMode.is("Smoke"));
   public FloatSetting tintIntensity = new FloatSetting(this, "Сила оттенка", 0.2F, 0.0F, 1.0F, 0.01F)
      .setVisible(() -> this.enableBlur.getValue());
   public FloatSetting edgeSoftness = new FloatSetting(
         this, "Сглаживание краёв", 0.0F, 0.0F, 28.0F, 1.0F
      )
      .setVisible(() -> this.enableBlur.getValue());
   public ModeSetting typeColor = new ModeSetting(this, "Режим цвета", "Тема", "Свой");
   public ColorSetting tintColor = new ColorSetting(this, "Цвет", -16711681).setVisible(() -> this.typeColor.is("Свой"));
   public BoolSetting enableIce = new BoolSetting(this, "Искажение", false);
   public FloatSetting iceIntensity = new FloatSetting(
         this, "Сила искажения", 1.0F, 0.0F, 2.0F, 0.05F
      )
      .setVisible(() -> this.enableIce.getValue());
   public FloatSetting refractReach = new FloatSetting(
         this, "Ширина искажения", 25.0F, 0.0F, 80.0F, 1.0F
      )
      .setVisible(() -> this.enableIce.getValue());
   public BoolSetting enableFire = new BoolSetting(this, "Огонь", false);
   public FloatSetting fireIntensity = new FloatSetting(this, "Сила огня", 1.18F, 0.2F, 2.0F, 0.02F)
      .setVisible(() -> this.enableFire.getValue());
   public FloatSetting fireRadius = new FloatSetting(this, "Размер пламени", 15.0F, 4.0F, 40.0F, 1.0F)
      .setVisible(() -> this.enableFire.getValue());
   public FloatSetting fireSpeed = new FloatSetting(this, "Скорость огня", 1.1F, 0.2F, 3.0F, 0.05F)
      .setVisible(() -> this.enableFire.getValue());
   public FloatSetting fireHeight = new FloatSetting(this, "Высота дыма", 28.0F, 5.0F, 56.0F, 1.0F)
      .setVisible(() -> this.enableFire.getValue());
   public FloatSetting fireTrail = new FloatSetting(this, "Сила дыма", 1.16F, 0.0F, 2.0F, 0.02F)
      .setVisible(() -> this.enableFire.getValue());
   public ModeSetting fireColorMode = new ModeSetting(this, "Цвет огня", "Предмет", "Тема", "Свой")
      .setVisible(() -> this.enableFire.getValue());
   public ColorSetting fireCustomColor = new ColorSetting(this, "Свой цвет огня", -32730)
      .setVisible(() -> this.enableFire.getValue() && this.fireColorMode.is("Свой"));
   public BoolSetting fireBurnThrough = new BoolSetting(this, "Прожиг", false)
      .setVisible(() -> this.enableFire.getValue());
   public BoolSetting enableEdgeGlow = new BoolSetting(this, "Свечение краёв", true);
   public FloatSetting edgeGlowIntensity = new FloatSetting(
         this, "Сила свечения", 0.2F, 0.0F, 1.0F, 0.01F
      )
      .setVisible(() -> this.enableEdgeGlow.getValue());
   public ModeSetting edgeGlowColorMode = new ModeSetting(this, "Цвет свечения", "Тема", "Свой")
      .setVisible(() -> this.enableEdgeGlow.getValue());
   public ColorSetting edgeGlowCustomColor = new ColorSetting(this, "Свой цвет свечения", -16711681)
      .setVisible(() -> this.enableEdgeGlow.getValue() && this.edgeGlowColorMode.is("Свой"));
   public BoolSetting shimmer = new BoolSetting(this, "Шиммер", true)
      .setVisible(() -> this.enableEdgeGlow.getValue());
   public FloatSetting shimmerWidth = new FloatSetting(
         this, "Ширина шиммера", 0.04F, 0.01F, 0.15F, 0.01F
      )
      .setVisible(() -> this.enableEdgeGlow.getValue() && this.shimmer.getValue());
   public FloatSetting shimmerPeriod = new FloatSetting(
         this, "Период шиммера", 5.0F, 1.0F, 15.0F, 0.5F
      )
      .setVisible(() -> this.enableEdgeGlow.getValue() && this.shimmer.getValue());
   public BoolSetting enchantedTotemGlow = new BoolSetting(this, "Перелив зачарованного тотема", true);
   public ColorSetting enchantedTotemColor = new ColorSetting(this, "Цвет тотема", -4956929)
      .setVisible(() -> this.enchantedTotemGlow.getValue());
   public ColorSetting enchantedTotemColorSecond = new ColorSetting(this, "Второй цвет тотема", -11212545)
      .setVisible(() -> this.enchantedTotemGlow.getValue());
   public FloatSetting enchantedTotemSpeed = new FloatSetting(
         this, "Скорость перелива тотема", 7.0F, 2.0F, 18.0F, 0.5F
      )
      .setVisible(() -> this.enchantedTotemGlow.getValue());

   public int getColor() {
      return this.typeColor.is("Тема") ? ColorUtils.getClientColor1(1) : this.tintColor.getValue();
   }

   public GlassHandsModule() {
      instance = this;
   }

   public static GlassHandsModule getInstance() {
      return instance;
   }

   @Override
   protected void onEnable() {
      GlassHandsRenderer var1 = GlassHandsRenderer.getInstance();
      var1.invalidate();
      var1.setEnabled(true);
      this.applyRendererSettings();
   }

   @Override
   protected void onDisable() {
      GlassHandsRenderer.getInstance().setEnabled(false);
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      if (this.isEnabled()) {
         GlassHandsRenderer var2 = GlassHandsRenderer.getInstance();
         var2.invalidate();
         var2.setEnabled(true);
         this.applyRendererSettings();
      }
   }

   @PriorityAnnotation
   public void onGlassHandsRender(RenderEvent var1) {
      if (this.isEnabled()) {
         GlassHandsRenderer var2 = GlassHandsRenderer.getInstance();
         this.applyRendererSettings();
         if (var1.getPhase() == RenderEvent.MoluchClient.PRE) {
            var2.captureSceneBeforeHands();
         }
      }
   }

   public void finishRender() {
      if (this.isEnabled()) {
         GlassHandsRenderer var1 = GlassHandsRenderer.getInstance();
         var1.captureSceneAfterHands();
         var1.renderGlassEffect();
      }
   }

   public void applyRendererSettings() {
      GlassHandsRenderer var1 = GlassHandsRenderer.getInstance();
      String var2 = this.shaderMode.getValue();
      boolean var3 = var2.equals("None");
      boolean var4 = var2.equals("Glass");
      boolean var5 = !var3 && !var4;
      ItemStack var6 = this.findEnchantedShardItem();
      boolean var7 = this.enchantedTotemGlow.getValue() && !var6.isEmpty();
      int var8 = ColorUtils.interpolateColorsBackAndForth(
         Math.max(1, (int)(20.0F - this.enchantedTotemSpeed.getValue())),
         0,
         this.enchantedTotemColor.getValue(),
         this.enchantedTotemColorSecond.getValue(),
         true
      );
      boolean var9 = var2.equals("Pretty") || var2.equals("Aurora");
      var1.setBlurEnabled(!var3 && (var5 ? var9 : this.enableBlur.getValue()));
      var1.setBlurRadius(this.blurRadius.getValue());
      var1.setBlurIterations(this.blurIterations.getValue().intValue());
      var1.setSaturation(var5 && var2.equals("Aurora") ? 1.5F : this.saturation.getValue());
      var1.setEdgeSoftness(this.edgeSoftness.getValue());
      if (var4 && this.enableIce.getValue()) {
         var1.setReflect(true);
         var1.setIceIntensity(this.iceIntensity.getValue());
         var1.setFrostScale(this.refractReach.getValue());
         var1.setCrackIntensity(0.5F);
      } else {
         var1.setReflect(false);
         var1.setIceIntensity(0.0F);
         var1.setFrostScale(0.0F);
         var1.setCrackIntensity(0.0F);
      }

      if (var2.equals("Smoke")) {
         var1.setSmokeAmount(this.smokeDensity.getValue());
         var1.setSmokeScale(this.smokeScale.getValue());
         var1.setSmokeSpeed(this.smokeSpeed.getValue());
         var1.setSmokeReach(this.smokeSpread.getValue() * 30.0F);
      } else {
         var1.setSmokeAmount(0.0F);
      }

      var1.setFireEnabled(var4 && this.enableFire.getValue());
      if (var4 && this.enableFire.getValue()) {
         var1.setFireStrength(this.fireIntensity.getValue());
         var1.setFireRadius(this.fireRadius.getValue());
         var1.setFireSpeed(this.fireSpeed.getValue());
         var1.setFireHeight(this.fireHeight.getValue());
         var1.setFireTrailStrength(this.fireTrail.getValue());
         var1.setFireFillMode(this.fireBurnThrough.getValue());
         if (this.fireColorMode.is("Предмет")) {
            var1.setFireColorMix(0.0F);
         } else if (this.fireColorMode.is("Тема")) {
            var1.setFireColor(ColorUtils.getClientColor1(1) & 16777215);
            var1.setFireColorMix(1.0F);
         } else {
            var1.setFireColor(this.fireCustomColor.getValue() & 16777215);
            var1.setFireColorMix(1.0F);
         }
      }

      if (!var3 && (var5 || this.enableBlur.getValue())) {
         int var10 = this.shaderColorMode.is("Тема") ? ColorUtils.getClientColor1(1) : this.shaderColor.getValue();
         if (var2.equals("Aurora")) {
            var10 = ColorUtils.interpolateColorsBackAndForth(Math.max(1, (int)(12.0F / this.waveSpeed.getValue())), 0, var10, -5804801, true);
         }

         int var11 = var7 ? var8 : (var5 ? var10 : this.getColor());
         var1.setTintColor(var11);
         var1.setTintIntensity(
            var7 ? Math.max(0.32F, this.tintIntensity.getValue()) : (var5 ? (var2.equals("Glow") ? 0.0F : 0.25F) : this.tintIntensity.getValue())
         );
      } else {
         var1.setTintColor(0);
         var1.setTintIntensity(0.0F);
      }

      boolean var15 = var5 && !var2.equals("Smoke");
      boolean var16 = var4 && this.enableEdgeGlow.getValue();
      boolean var12 = !var3 && (var15 || var16 || var7);
      var1.setOutlineEnabled(var12);
      if (var12) {
         float var13 = var15 ? (var2.equals("Glow") ? 20.0F : 12.0F) : this.edgeGlowIntensity.getValue() * 20.0F;
         if (var7) {
            var13 = Math.max(var13, 6.0F);
         }

         var1.setOutlineGlowStrength(var13);
         if (var7) {
            var1.setOutlineUseItemColor(true);
            var1.setOutlineColor(0xFF000000 | var8 & 16777215);
         } else if (var5) {
            var1.setOutlineUseItemColor(false);
            var1.setOutlineColor(0xFF000000 | this.presetColor(this.shaderColorMode, this.shaderColor) & 16777215);
         } else if (this.edgeGlowColorMode.is("Тема")) {
            var1.setOutlineUseItemColor(false);
            var1.setOutlineColor(0xFF000000 | ColorUtils.getClientColor1(1) & 16777215);
         } else {
            var1.setOutlineUseItemColor(false);
            var1.setOutlineColor(0xFF000000 | this.edgeGlowCustomColor.getValue() & 16777215);
         }

         boolean var14 = var2.equals("Pretty") || var2.equals("Aurora");
         var1.setShimmerEnabled(var7 || var14 || var4 && this.shimmer.getValue());
         var1.setShimmerWidth(var14 ? 0.04F * this.waveScale.getValue() : this.shimmerWidth.getValue());
         var1.setShimmerPeriodSec(
            var7
               ? Math.max(1.2F, 9.0F - this.enchantedTotemSpeed.getValue() * 0.4F)
               : (var14 ? 6.0F / this.waveSpeed.getValue() : this.shimmerPeriod.getValue())
         );
      }
   }

   private int presetColor(ModeSetting var1, ColorSetting var2) {
      return var1.is("Тема") ? ColorUtils.getClientColor1(1) : var2.getValue();
   }

   private ItemStack findEnchantedShardItem() {
      if (mc.player == null) {
         return ItemStack.EMPTY;
      } else {
         ItemStack var1 = mc.player.getMainHandItem();
         if (this.isEnchantedShard(var1)) {
            return var1;
         } else {
            ItemStack var2 = mc.player.getOffhandItem();
            return this.isEnchantedShard(var2) ? var2 : ItemStack.EMPTY;
         }
      }
   }

   private boolean isEnchantedShard(ItemStack var1) {
      if (!var1.isEmpty() && var1.hasFoil()) {
         String var2 = String.valueOf(BuiltInRegistries.ITEM.getKey(var1.getItem())).toLowerCase(Locale.ROOT);
         String var3 = var1.getHoverName().getString().toLowerCase(Locale.ROOT);
         return var2.contains("sphere")
            || var2.contains("talisman")
            || var2.contains("amulet")
            || var3.contains("сфер")
            || var3.contains("сфера")
            || var3.contains("талисман")
            || var3.contains("амулет")
            || var3.contains("sphere")
            || var3.contains("talisman")
            || var3.contains("amulet");
      } else {
         return false;
      }
   }

      public BoolSetting getEnableBlur() {
      return this.enableBlur;
   }

      public FloatSetting getBlurRadius() {
      return this.blurRadius;
   }

      public FloatSetting getBlurIterations() {
      return this.blurIterations;
   }

      public FloatSetting getSaturation() {
      return this.saturation;
   }

      public ModeSetting getShaderMode() {
      return this.shaderMode;
   }

      public ModeSetting getShaderColorMode() {
      return this.shaderColorMode;
   }

      public ColorSetting getShaderColor() {
      return this.shaderColor;
   }

      public FloatSetting getWaveSpeed() {
      return this.waveSpeed;
   }

      public FloatSetting getWaveScale() {
      return this.waveScale;
   }

      public FloatSetting getSmokeDensity() {
      return this.smokeDensity;
   }

      public FloatSetting getSmokeSpeed() {
      return this.smokeSpeed;
   }

      public FloatSetting getSmokeScale() {
      return this.smokeScale;
   }

      public FloatSetting getSmokeSpread() {
      return this.smokeSpread;
   }

      public FloatSetting getTintIntensity() {
      return this.tintIntensity;
   }

      public FloatSetting getEdgeSoftness() {
      return this.edgeSoftness;
   }

      public ModeSetting getTypeColor() {
      return this.typeColor;
   }

      public ColorSetting getTintColor() {
      return this.tintColor;
   }

      public BoolSetting getEnableIce() {
      return this.enableIce;
   }

      public FloatSetting getIceIntensity() {
      return this.iceIntensity;
   }

      public FloatSetting getRefractReach() {
      return this.refractReach;
   }

      public BoolSetting getEnableFire() {
      return this.enableFire;
   }

      public FloatSetting getFireIntensity() {
      return this.fireIntensity;
   }

      public FloatSetting getFireRadius() {
      return this.fireRadius;
   }

      public FloatSetting getFireSpeed() {
      return this.fireSpeed;
   }

      public FloatSetting getFireHeight() {
      return this.fireHeight;
   }

      public FloatSetting getFireTrail() {
      return this.fireTrail;
   }

      public ModeSetting getFireColorMode() {
      return this.fireColorMode;
   }

      public ColorSetting getFireCustomColor() {
      return this.fireCustomColor;
   }

      public BoolSetting getFireBurnThrough() {
      return this.fireBurnThrough;
   }

      public BoolSetting getEnableEdgeGlow() {
      return this.enableEdgeGlow;
   }

      public FloatSetting getEdgeGlowIntensity() {
      return this.edgeGlowIntensity;
   }

      public ModeSetting getEdgeGlowColorMode() {
      return this.edgeGlowColorMode;
   }

      public ColorSetting getEdgeGlowCustomColor() {
      return this.edgeGlowCustomColor;
   }

      public BoolSetting getShimmer() {
      return this.shimmer;
   }

      public FloatSetting getShimmerWidth() {
      return this.shimmerWidth;
   }

      public FloatSetting getShimmerPeriod() {
      return this.shimmerPeriod;
   }

      public BoolSetting getEnchantedTotemGlow() {
      return this.enchantedTotemGlow;
   }

      public ColorSetting getEnchantedTotemColor() {
      return this.enchantedTotemColor;
   }

      public ColorSetting getEnchantedTotemColorSecond() {
      return this.enchantedTotemColorSecond;
   }

      public FloatSetting getEnchantedTotemSpeed() {
      return this.enchantedTotemSpeed;
   }
}

