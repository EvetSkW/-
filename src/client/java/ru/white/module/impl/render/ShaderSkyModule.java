package ru.white.module.impl.render;

import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ColorSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.CustomSkyShader;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@ModuleInfoAnnotation(
   name = "Shader Sky",
   category = ModuleCategory.RENDER,
   desc = "Shader sky with blur or procedural shader"
)
@Environment(EnvType.CLIENT)
public class ShaderSkyModule extends Module {
   private static ShaderSkyModule instance;
   public ModeSetting mode = new ModeSetting(this, "Режим", "Aurora", "Night", "Snow", "Sky", "Star", "Glow");
   public FloatSetting intensity = new FloatSetting(this, "Сила", 1.0F, 0.1F, 1.0F, 0.05F);
   public FloatSetting speed = new FloatSetting(this, "Скорость", 1.0F, 0.1F, 3.0F, 0.1F);
   public FloatSetting scale = new FloatSetting(this, "Масштаб", 1.1F, 0.45F, 3.0F, 0.05F);
   public FloatSetting stars = new FloatSetting(this, "Звёзды", 0.75F, 0.0F, 1.0F, 0.05F);
   public ModeSetting typeColor = new ModeSetting(this, "Режим цвета", "Тема", "Свой");
   public ColorSetting color1 = new ColorSetting(this, "Цвет 1", -8788225).setVisible(() -> this.typeColor.is("Свой"));
   public ColorSetting color2 = new ColorSetting(this, "Цвет 2", -34074).setVisible(() -> this.typeColor.is("Свой"));
   public BoolSetting vanillaSky = new BoolSetting(this, "Ванильное небо", false);

   public ShaderSkyModule() {
      instance = this;
   }

   public static ShaderSkyModule getInstance() {
      return instance;
   }

   public static boolean shouldHideVanillaSky() {
      ShaderSkyModule var0 = getInstance();
      return var0 != null && var0.isEnabled() && !var0.mode.is("Blur") && !var0.vanillaSky.getValue();
   }

   public static int geteColor2() {
      return getInstance().typeColor.is("Тема") ? ColorUtils.multDark(ColorUtils.getClientColor1(1), 0.25F) : getInstance().color2.getValue();
   }

   public static int geteColor1() {
      return getInstance().typeColor.is("Тема") ? ColorUtils.getClientColor1(1) : getInstance().color1.getValue();
   }

   @Override
   protected void onEnable() {
      CustomSkyShader var1 = CustomSkyShader.getInstance();
      var1.invalidate();
      var1.setEnabled(true);
   }

   @Override
   protected void onDisable() {
      CustomSkyShader.getInstance().setEnabled(false);
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      if (this.isEnabled()) {
         CustomSkyShader var2 = CustomSkyShader.getInstance();
         var2.invalidate();
         var2.setEnabled(true);
      }
   }

      public ModeSetting getMode() {
      return this.mode;
   }

      public FloatSetting getIntensity() {
      return this.intensity;
   }

      public FloatSetting getSpeed() {
      return this.speed;
   }

      public FloatSetting getScale() {
      return this.scale;
   }

      public FloatSetting getStars() {
      return this.stars;
   }

      public ModeSetting getTypeColor() {
      return this.typeColor;
   }

      public ColorSetting getColor1() {
      return this.color1;
   }

      public ColorSetting getColor2() {
      return this.color2;
   }

      public BoolSetting getVanillaSky() {
      return this.vanillaSky;
   }
}
