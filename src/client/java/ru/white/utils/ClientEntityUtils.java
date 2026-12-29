package ru.white.utils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;

@Environment(EnvType.CLIENT)
public final class ClientEntityUtils {
   private static int nextId = Integer.MAX_VALUE;

   private ClientEntityUtils() {
   }

   public static synchronized int nextId(ClientLevel level) {
      if (nextId <= 0) {
         nextId = Integer.MAX_VALUE;
      }

      while (level.getEntity(nextId) != null) {
         nextId--;
         if (nextId <= 0) {
            nextId = Integer.MAX_VALUE;
         }
      }

      return nextId--;
   }
}
