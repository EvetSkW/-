package ru.white.module.impl.render;

import ru.white.manager.event_impl.FogColorEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ColorSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.RainShaderPipeline;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@ModuleInfoAnnotation(
   name = "World Tweaks",
   desc = "Мелкие настройки отображения мира",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class WorldTweaks extends Module {
   public BoolSetting times = new BoolSetting(this, "Менять время", true);
   public BoolSetting fogs = new BoolSetting(this, "Менять туман", true);
   public ModeSetting weather = new ModeSetting(this, "Погода", "Ясно", "Дождь", "Гроза");
   public BoolSetting shaderRain = new BoolSetting(this, "Шейдерный дождь", false)
      .setVisible(() -> this.weather.is("Дождь") || this.weather.is("Гроза"));
   public FloatSetting time = new FloatSetting(this, "Время", 12.0F, 0.0F, 24.0F, 1.0F)
      .setVisible(() -> this.times.getValue());
   public FloatSetting fog = new FloatSetting(this, "Дистанция тумана", 100.0F, 2.0F, 200.0F, 1.0F)
      .setVisible(() -> this.fogs.getValue());
   public ModeSetting typeColor = new ModeSetting(this, "Режим цвета", "Тема", "Свой");
   public ColorSetting tintColor = new ColorSetting(this, "Цвет", -16711681).setVisible(() -> this.typeColor.is("Свой"));

   public static WorldTweaks get() {
      return ModuleRegistry.get(WorldTweaks.class);
   }

   public int getColor() {
      return this.typeColor.is("Тема") ? ColorUtils.getClientColor1(1) : this.tintColor.getValue();
   }

   public boolean isShaderRainEnabled() {
      return this.isEnabled() && (this.weather.is("Дождь") || this.weather.is("Гроза")) && this.shaderRain.getValue();
   }

   public void renderShaderRain() {
      if (this.isShaderRainEnabled() && mc.level != null && mc.player != null) {
         RainShaderPipeline.render(mc, this.weather.is("Гроза") ? 1.35F : 1.0F);
      }
   }

   public boolean hasForcedWeather() {
      return this.isEnabled() && !this.weather.is("Ясно");
   }

   public boolean isForcedRaining() {
      return this.isEnabled() && (this.weather.is("Дождь") || this.weather.is("Гроза"));
   }

   public boolean isForcedThundering() {
      return this.hasForcedWeather() && this.weather.is("Гроза");
   }

   public float forcedRainGradient() {
      return this.isForcedRaining() ? 1.0F : 0.0F;
   }

   public float forcedThunderGradient() {
      return this.isForcedThundering() ? 1.0F : 0.0F;
   }

   @PriorityAnnotation
   public void onFog(FogColorEvent var1) {
      if (this.fogs.getValue()) {
         var1.setDistance(this.fog.getValue());
         var1.setColor(this.getColor());
         var1.cancel();
      }
   }
}
