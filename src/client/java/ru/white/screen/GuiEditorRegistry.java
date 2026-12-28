package ru.white.screen;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class GuiEditorRegistry {
   private static final GuiEditor[] ALL = new GuiEditor[]{
      HandEditorScreen.getInstance(), ModulePreviewEditor.getInstance(), CrosshairEditor.getInstance()
   };

   private GuiEditorRegistry() {
   }

   public static GuiEditor[] all() {
      return ALL;
   }

   public static GuiEditor active() {
      for (GuiEditor var3 : ALL) {
         if (var3.isActive()) {
            return var3;
         }
      }

      return null;
   }

   public static boolean anyActive() {
      return active() != null;
   }

   public static void closeAll() {
      for (GuiEditor var3 : all()) {
         if (var3.isActive()) {
            var3.closeFromMenuRemoval();
         }
      }
   }
}
