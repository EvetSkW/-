package ru.white.module.impl.render;

import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ColorSetting;
import ru.white.module.api.settings.impl.ModeSetting;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@ModuleInfoAnnotation(
   name = "Cosmetics",
   desc = "Настройка косметических аксессуаров персонажа",
   category = ModuleCategory.COSMETICS,
   autoEnabled = true,
   allowDisable = false
)
@Environment(EnvType.CLIENT)
public class CosmeticsModule extends Module {
   private static boolean previewRendering;
   private static boolean viewerRendering;
   private static boolean viewerHead = true;
   private static boolean viewerBody = true;
   private static boolean viewerLegs = true;
   private static boolean viewerAccessories = true;
   public final BoolSetting hat = new BoolSetting(this, "Шляпка", true);
   public final BoolSetting halo = new BoolSetting(this, "Нимб", false);
   public final BoolSetting cape = new BoolSetting(this, "Плащ", false);
   public final BoolSetting boots = new BoolSetting(this, "Ботинки", false);
   public final BoolSetting legGlow = new BoolSetting(this, "Свечение ног", false);
   public final BoolSetting bodyGlow = new BoolSetting(this, "Свечение тела", false);
   public final BoolSetting trail = new BoolSetting(this, "След", false);
   public final BoolSetting particles = new BoolSetting(this, "Частицы", false);
   public final FloatSetting hatSize = new FloatSetting(
      this, "Размер шляпки", 1.0F, 0.6F, 1.5F, 0.05F
   );
   public final FloatSetting auraSize = new FloatSetting(this, "Размер ауры", 1.0F, 0.5F, 2.0F, 0.05F);
   public final ModeSetting model = new ModeSetting(this, "Модель", "Обычная", "Slim", "Высокая");
   public final ColorSetting color = new ColorSetting(this, "Цвет аксессуаров", -1);

   public static CosmeticsModule getInstance() {
      return ModuleRegistry.get(CosmeticsModule.class);
   }

   public static void setPreviewRendering(boolean var0) {
      previewRendering = var0;
   }

   public static boolean isPreviewRendering() {
      return previewRendering;
   }

   public static boolean isViewerRendering() {
      return viewerRendering;
   }

   public static float getModelScale() {
      CosmeticsModule var0 = getInstance();
      if (var0 == null) {
         return 1.0F;
      } else {
         String var1 = var0.model.getValue();

         return switch (var1) {
            case "Slim" -> 0.9F;
            case "Высокая" -> 1.12F;
            default -> 1.0F;
         };
      }
   }

   public static void setViewerRendering(boolean var0) {
      viewerRendering = var0;
   }

   public static boolean isViewerPartHead() {
      return viewerHead;
   }

   public static boolean isViewerPartBody() {
      return viewerBody;
   }

   public static boolean isViewerPartLegs() {
      return viewerLegs;
   }

   public static boolean isViewerPartAccessories() {
      return viewerAccessories;
   }

   public static boolean toggleViewerPartHead() {
      return viewerHead = !viewerHead;
   }

   public static boolean toggleViewerPartBody() {
      return viewerBody = !viewerBody;
   }

   public static boolean toggleViewerPartLegs() {
      return viewerLegs = !viewerLegs;
   }

   public static boolean toggleViewerPartAccessories() {
      return viewerAccessories = !viewerAccessories;
   }
}
