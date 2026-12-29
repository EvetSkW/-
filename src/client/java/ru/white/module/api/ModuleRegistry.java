package ru.white.module.api;

import ru.white.SkuikDLC;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class ModuleRegistry {
   private static final ConcurrentMap<Class<? extends Module>, Module> instanceModules = new ConcurrentHashMap<>();

   public static <T extends Module> T get(Class<T> var0) {
      return (T)var0.cast(
         instanceModules.computeIfAbsent(
            var0, var0x -> SkuikDLC.get().moduleManager().get((Class<? extends Module>)var0x)
         )
      );
   }

   public static <T extends Module> T get(String var0) {
      return SkuikDLC.get().moduleManager().get(var0);
   }

      private ModuleRegistry() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}

