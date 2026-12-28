package ru.white.module.api.preview;

import ru.white.module.api.Module;
import ru.white.screen.ModulePreviewEditor;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public interface ModulePreview {
   PreviewSettings previewSettings();

   default boolean isPreviewActive() {
      if (this instanceof Module var1 && ModulePreviewEditor.getInstance().isEditing(var1)) {
         return true;
      }

      return false;
   }

   void previewSpawn(PreviewContext var1);

   default boolean previewNeedsDummy() {
      return false;
   }

   default boolean previewControlsDummy() {
      return false;
   }

   default void previewStart(PreviewContext var1) {
   }

   default void previewTick(PreviewContext var1) {
   }

   default void previewStop() {
   }
}
