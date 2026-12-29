package ru.white.module.impl.utils;

import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;

import java.util.Collection;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.entity.Entity;

/**
 * Report Helper удалён.
 * Класс оставлен только как совместимая заглушка для ESP-модулей,
 * которые вызывают статические методы подсветки репортов.
 * Модуль НЕ регистрируется в ModuleManager.
 */
@ModuleInfoAnnotation(
        name = "Report Helper",
        desc = "Удалён",
        category = ModuleCategory.OTHER
)
@Environment(EnvType.CLIENT)
public class ReportHelperModule extends Module {

   public static ReportHelperModule get() {
      return ModuleRegistry.get(ReportHelperModule.class);
   }

   public static boolean isAutoListActive() {
      return false;
   }

   public static boolean isReported(Entity entity) {
      return false;
   }

   public static boolean isReportedName(String name) {
      return false;
   }

   public static int getColorForEntity(Entity entity, int color) {
      return color;
   }

   public static int getReportColor(int color) {
      return color;
   }

   public static int getReportColorRgb(int color) {
      return color & 16777215;
   }

   public static boolean hasHighlightedTargets() {
      return false;
   }

   public static boolean shouldHighlight(Entity entity) {
      return false;
   }

   public static int getShaderColor(int color, Collection<Entity> entities) {
      return color;
   }
}