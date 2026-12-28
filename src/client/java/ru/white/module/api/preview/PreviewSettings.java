package ru.white.module.api.preview;

import ru.white.module.api.Module;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ButtonSetting;
import ru.white.module.api.settings.impl.StringSetting;
import ru.white.module.impl.render.ClickGuiScreen;
import ru.white.screen.ModulePreviewEditor;
import ru.white.utils.MinecraftAccessor;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class PreviewSettings {
   public final StringSetting title;
   public final FloatSetting distance;
   public final FloatSetting height;
   public final FloatSetting interval;

   private PreviewSettings(Module var1, Float var2, Float var3, Float var4) {
      boolean var5 = var2 != null || var3 != null || var4 != null;
      this.title = !var5 ? null : new StringSetting(var1, "Настройки предпоказа").setVisible(() -> isEditing(var1));
      this.distance = var2 == null
         ? null
         : new FloatSetting(var1, "Дистанция спавна", var2, 1.5F, 14.0F, 0.5F).setVisible(() -> isEditing(var1));
      this.height = var3 == null
         ? null
         : new FloatSetting(var1, "Высота спавна", var3, -2.0F, 4.0F, 0.1F).setVisible(() -> isEditing(var1));
      this.interval = var4 == null
         ? null
         : new FloatSetting(var1, "Интервал показа", var4, 0.5F, 10.0F, 0.5F).setVisible(() -> isEditing(var1));
   }

   public static PreviewSettings of(Module var0, float var1, float var2, float var3) {
      return new PreviewSettings(var0, var1, var2, var3);
   }

   public static PreviewSettings withoutInterval(Module var0, float var1, float var2) {
      return new PreviewSettings(var0, var1, var2, null);
   }

   public static PreviewSettings intervalOnly(Module var0, float var1) {
      return new PreviewSettings(var0, null, null, var1);
   }

   public static PreviewSettings none(Module var0) {
      return new PreviewSettings(var0, null, null, null);
   }

   public boolean repeats() {
      return this.interval != null;
   }

   public long intervalMs() {
      return this.interval == null ? 0L : (long)(this.interval.getValue() * 1000.0F);
   }

   public float distance(float var1) {
      return this.distance == null ? var1 : this.distance.getValue();
   }

   public float height(float var1) {
      return this.height == null ? var1 : this.height.getValue();
   }

   private static boolean isEditing(Module var0) {
      return ModulePreviewEditor.getInstance().isEditing(var0);
   }

   public static ButtonSetting button(Module var0) {
      return new ButtonSetting(var0, "Предпоказ", () -> {
         if (MinecraftAccessor.mc.currentScreen instanceof ClickGuiScreen var1) {
            var1.openPreviewEditor(var0);
         }
      }).setVisible(() -> !isEditing(var0));
   }
}
