package ru.white.utils;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import static org.lwjgl.sdl.SDLScancode.*;

@Environment(EnvType.CLIENT)
public final class KeyCodeConverter {
   private static final Map<Integer, Integer> SDL_TO_GLFW = new HashMap<>();
   private static final Map<Integer, Integer> GLFW_TO_SDL = new HashMap<>();

   static {
      for (int i = 0; i < 26; i++) {
         register(SDL_SCANCODE_A + i, 65 + i);
      }

      for (int i = 0; i < 9; i++) {
         register(SDL_SCANCODE_1 + i, 49 + i);
      }

      register(SDL_SCANCODE_0, 48);

      for (int i = 0; i < 12; i++) {
         register(SDL_SCANCODE_F1 + i, 290 + i);
         register(SDL_SCANCODE_F13 + i, 302 + i);
      }

      for (int i = 0; i < 9; i++) {
         register(SDL_SCANCODE_KP_1 + i, 321 + i);
      }

      register(SDL_SCANCODE_KP_0, 320);
      register(SDL_SCANCODE_RETURN, 257);
      register(SDL_SCANCODE_ESCAPE, 256);
      register(SDL_SCANCODE_BACKSPACE, 259);
      register(SDL_SCANCODE_TAB, 258);
      register(SDL_SCANCODE_SPACE, 32);
      register(SDL_SCANCODE_MINUS, 45);
      register(SDL_SCANCODE_EQUALS, 61);
      register(SDL_SCANCODE_LEFTBRACKET, 91);
      register(SDL_SCANCODE_RIGHTBRACKET, 93);
      register(SDL_SCANCODE_BACKSLASH, 92);
      register(SDL_SCANCODE_SEMICOLON, 59);
      register(SDL_SCANCODE_APOSTROPHE, 39);
      register(SDL_SCANCODE_GRAVE, 96);
      register(SDL_SCANCODE_COMMA, 44);
      register(SDL_SCANCODE_PERIOD, 46);
      register(SDL_SCANCODE_SLASH, 47);
      register(SDL_SCANCODE_CAPSLOCK, 280);
      register(SDL_SCANCODE_PRINTSCREEN, 283);
      register(SDL_SCANCODE_SCROLLLOCK, 281);
      register(SDL_SCANCODE_PAUSE, 284);
      register(SDL_SCANCODE_INSERT, 260);
      register(SDL_SCANCODE_HOME, 268);
      register(SDL_SCANCODE_PAGEUP, 266);
      register(SDL_SCANCODE_DELETE, 261);
      register(SDL_SCANCODE_END, 269);
      register(SDL_SCANCODE_PAGEDOWN, 267);
      register(SDL_SCANCODE_RIGHT, 262);
      register(SDL_SCANCODE_LEFT, 263);
      register(SDL_SCANCODE_DOWN, 264);
      register(SDL_SCANCODE_UP, 265);
      register(SDL_SCANCODE_NUMLOCKCLEAR, 282);
      register(SDL_SCANCODE_KP_DIVIDE, 331);
      register(SDL_SCANCODE_KP_MULTIPLY, 332);
      register(SDL_SCANCODE_KP_MINUS, 333);
      register(SDL_SCANCODE_KP_PLUS, 334);
      register(SDL_SCANCODE_KP_ENTER, 335);
      register(SDL_SCANCODE_KP_PERIOD, 330);
      register(SDL_SCANCODE_KP_EQUALS, 336);
      register(SDL_SCANCODE_APPLICATION, 348);
      register(SDL_SCANCODE_INTERNATIONAL1, 161);
      register(SDL_SCANCODE_INTERNATIONAL2, 162);
      register(SDL_SCANCODE_LCTRL, 341);
      register(SDL_SCANCODE_LSHIFT, 340);
      register(SDL_SCANCODE_LALT, 342);
      register(SDL_SCANCODE_LGUI, 343);
      register(SDL_SCANCODE_RCTRL, 345);
      register(SDL_SCANCODE_RSHIFT, 344);
      register(SDL_SCANCODE_RALT, 346);
      register(SDL_SCANCODE_RGUI, 347);
   }

   private KeyCodeConverter() {
   }

   private static void register(int sdl, int glfw) {
      SDL_TO_GLFW.put(sdl, glfw);
      GLFW_TO_SDL.put(glfw, sdl);
   }

   public static int fromSdl(int scancode) {
      return SDL_TO_GLFW.getOrDefault(scancode, -1);
   }

   public static int toSdl(int key) {
      return GLFW_TO_SDL.getOrDefault(key, -1);
   }
}
