package ru.white.screen;

import ru.white.MoluchClient;

import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Platform;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.WinDef.HWND;
import com.sun.jna.win32.StdCallLibrary;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.lwjgl.sdl.SDLProperties;
import org.lwjgl.sdl.SDLVideo;

@Environment(EnvType.CLIENT)
public class WindowsDarkMode {
   public static void enableImmersiveDarkMode(long var0) {
      if (Platform.isWindows()) {
         try {
            long var2 = SDLProperties.SDL_GetPointerProperty(SDLVideo.SDL_GetWindowProperties(var0), SDLVideo.SDL_PROP_WINDOW_WIN32_HWND_POINTER, 0L);
            HWND var4 = new HWND(new Pointer(var2));
            byte var5 = 20;
            Memory var6 = new Memory(4L);
            var6.setInt(0L, 1);
            WindowsDarkMode.MoluchClient.INSTANCE.DwmSetWindowAttribute(var4, var5, var6, 4);
         } catch (Throwable ignored) {
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public interface MoluchClient extends StdCallLibrary {
      WindowsDarkMode.MoluchClient INSTANCE = (WindowsDarkMode.MoluchClient)Native.loadLibrary(
         "dwmapi", WindowsDarkMode.MoluchClient.class
      );

      int DwmSetWindowAttribute(HWND var1, int var2, Pointer var3, int var4);
   }
}

