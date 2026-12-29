package ru.white.utils;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class MouseButtonConverter {
   private MouseButtonConverter() {
   }

   public static int fromSdl(int button) {
      return switch (button) {
         case InputConstants.MOUSE_BUTTON_LEFT -> 0;
         case InputConstants.MOUSE_BUTTON_MIDDLE -> 2;
         case InputConstants.MOUSE_BUTTON_RIGHT -> 1;
         case InputConstants.MOUSE_BUTTON_4 -> 3;
         case InputConstants.MOUSE_BUTTON_5 -> 4;
         case InputConstants.MOUSE_BUTTON_6 -> 5;
         case InputConstants.MOUSE_BUTTON_7 -> 6;
         case InputConstants.MOUSE_BUTTON_8 -> 7;
         default -> -1;
      };
   }

   public static int toSdl(int button) {
      return switch (button) {
         case 0 -> InputConstants.MOUSE_BUTTON_LEFT;
         case 1 -> InputConstants.MOUSE_BUTTON_RIGHT;
         case 2 -> InputConstants.MOUSE_BUTTON_MIDDLE;
         case 3 -> InputConstants.MOUSE_BUTTON_4;
         case 4 -> InputConstants.MOUSE_BUTTON_5;
         case 5 -> InputConstants.MOUSE_BUTTON_6;
         case 6 -> InputConstants.MOUSE_BUTTON_7;
         case 7 -> InputConstants.MOUSE_BUTTON_8;
         default -> -1;
      };
   }

   public static int sdlMask(int button) {
      int sdlButton = toSdl(button);
      return sdlButton > 0 ? 1 << (sdlButton - 1) : 0;
   }
}
