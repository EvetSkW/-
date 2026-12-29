package ru.white.module.impl.render;

import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.FloatSetting;

import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@ModuleInfoAnnotation(
   name = "Aspect Ratio",
   category = ModuleCategory.RENDER,
   desc = "Изменяет соотношение сторон проекции"
)
@Environment(EnvType.CLIENT)
public class AspectRatioModule extends Module {
   public final FloatSetting ratio = new FloatSetting(
      this, "Соотношение сторон", 1.0F, 0.1F, 2.0F, 0.1F
   );

   public Matrix4f apply(Matrix4f matrix) {
      if (!this.isEnabled()) {
         return matrix;
      } else {
         Minecraft minecraft = Minecraft.getInstance();
         int width = minecraft.getWindow().getWidth();
         int height = minecraft.getWindow().getHeight();
         if (width > 0 && height > 0) {
            matrix.scale((float)width / (float)height / this.ratio.getValue(), 1.0F, 1.0F);
         }

         return matrix;
      }
   }
}
