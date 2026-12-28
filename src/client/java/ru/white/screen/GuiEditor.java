package ru.white.screen;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public interface GuiEditor {
   boolean isActive();

   void render(float var1, float var2, float var3, float var4, float var5);

   boolean mouseClicked(float var1, float var2, int var3);

   boolean mouseReleased(int var1);

   boolean mouseScrolled(float var1, float var2, double var3);

   void saveAndExit();

   void closeFromMenuRemoval();

   default void rawMouseButton(float var1, float var2, int var3, boolean var4) {
   }

   default void rawMouseMoved(float var1, float var2) {
   }

   default boolean mouseDragged(float var1, float var2) {
      return this.isActive();
   }

   default boolean keyPressed(int var1) {
      return false;
   }

   default boolean charTyped(String var1) {
      return false;
   }
}
