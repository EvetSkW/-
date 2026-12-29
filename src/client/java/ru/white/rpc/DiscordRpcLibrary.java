package ru.white.rpc;

import ru.white.MoluchClient;

import com.sun.jna.Library;
import com.sun.jna.Native;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public interface DiscordRpcLibrary extends Library {
   void Discord_UpdateHandlers(GameStateStructure var1);

   void Discord_UpdatePresence(DiscordPresence var1);

   void Discord_Respond(String var1, int var2);

   void Discord_Register(String var1, String var2);

   void Discord_Shutdown();

   void Discord_UpdateConnection();

   void Discord_RegisterSteamGame(String var1, String var2);

   void Discord_RunCallbacks();

   void Discord_Initialize(String var1, GameStateStructure var2, boolean var3, String var4);

   void Discord_ClearPresence();

   @Environment(EnvType.CLIENT)
   public static class MoluchClient {
      private static DiscordRpcLibrary instance;
      private static boolean loaded = false;

      public static DiscordRpcLibrary getInstance() {
         if (!loaded) {
            loaded = true;

            try {
               instance = (DiscordRpcLibrary)Native.loadLibrary("discord-rpc", DiscordRpcLibrary.class);
            } catch (UnsatisfiedLinkError var1) {
               System.err.println("[SkuikDLC] Discord RPC библиотека недоступна: " + var1.getMessage());
               instance = null;
            }
         }

         return instance;
      }

      public static boolean isAvailable() {
         return getInstance() != null;
      }
   }
}

