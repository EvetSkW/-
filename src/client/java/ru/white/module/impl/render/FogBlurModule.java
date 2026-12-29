package ru.white.module.impl.render;

import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.FogBlurPipeline;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@ModuleInfoAnnotation(
   name = "Fog Blur",
   category = ModuleCategory.RENDER,
   desc = "Размывает мир за порогом дистанции тумана"
)
@Environment(EnvType.CLIENT)
public final class FogBlurModule extends Module {
   private final FloatSetting distance = new FloatSetting(
      this, "Дистанция", 0.05F, 0.001F, 0.5F, 0.001F
   );
   private final FloatSetting saturation = new FloatSetting(
      this, "Насыщенность", 0.5F, 0.05F, 0.95F, 0.05F
   );
   private final BoolSetting clientColor = new BoolSetting(this, "Цвет клиента", false);

   @PriorityAnnotation(
      priority = 500
   )
   public void onRender(WorldRenderEvent var1) {
      if (this.isEnabled()) {
         if (mc.player != null && mc.level != null) {
            int var2 = ColorUtils.getClientColor1(1);
            int var3 = ColorUtils.getClientColor1(1);
            int var4 = ColorUtils.getClientColor1(270);
            int var5 = ColorUtils.getClientColor1(270);
            FogBlurPipeline.draw(
               this.distance.getValue(), Math.max(0.0F, Math.min(1.0F, 1.0F - this.saturation.getValue())), this.clientColor.getValue(), var2, var3, var4, var5
            );
         }
      }
   }
}
