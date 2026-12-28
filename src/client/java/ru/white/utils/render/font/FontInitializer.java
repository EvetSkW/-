package ru.white.utils.render.font;

import ru.white.MoluchClient;
import ru.white.utils.DebugLog;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;

@Environment(EnvType.CLIENT)
public class FontInitializer {
   private static boolean registered = false;
   private static boolean initialized = false;

   public static void register() {
      if (!registered) {
         registered = true;
         ClientTickEvents.END_CLIENT_TICK.register((EndTick)var0 -> {
            if (!initialized && var0.getResourceManager() != null && var0.getWindow() != null) {
               try {
                  FontManager var1 = MoluchClient.get().render2D().getFontRenderer();
                  if (var1 != null) {
                     if (!var1.isInitialized()) {
                        var1.initialize();
                     }

                     initialized = true;
                     DebugLog.print("Fonts initialized successfully");
                  }
               } catch (Exception var2) {
                  DebugLog.error("Failed to initialize fonts", var2);
               }
            }
         });
      }
   }

   public static boolean isInitialized() {
      return initialized;
   }
}