package ru.white.rpc;

import ru.white.MoluchClient;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.player.ServerInfoTracker;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class DiscordRPC implements MinecraftAccessor {
   public static DiscordPresence presence = new DiscordPresence();
   public static boolean started;
   private static Thread thread;

   public void startRpc() {
      try {
         // Проверяем, доступна ли библиотека Discord RPC
         if (!DiscordRpcLibrary.MoluchClient.isAvailable()) {
            return;
         }

         DiscordRpcLibrary rpc = DiscordRpcLibrary.MoluchClient.getInstance();
         if (!started) {
            started = true;
            GameStateStructure handlers = new GameStateStructure();
            rpc.Discord_Initialize("1539898332116291665", handlers, true, "");

            presence.startTimestamp = System.currentTimeMillis() / 1000L;
            presence.largeImageText = "https://t.me/skuikdlc - 1.21.11";
            rpc.Discord_UpdatePresence(presence);

            thread = new Thread(() -> {
               while (!Thread.currentThread().isInterrupted()) {
                  try {
                     rpc.Discord_RunCallbacks();

                     presence.details = "Build: ";
                     presence.state = "Plays on " + ServerInfoTracker.server;

                     presence.button_label_1 = "TG";
                     presence.button_url_1 = "https://t.me/skuikdlc";

                     presence.button_label_2 = "Discord";
                     presence.button_url_2 = "";

                     presence.largeImageKey = "https://i.ibb.co/prsLJpt7/1787209089274.jpg";
                     presence.largeImageText = "SkuikDLC 1.21.11";
                     // presence.smallImageKey = Profile.getAvatarUrl();
                     // presence.smallImageText = Profile.getUsername() + " | " + Profile.getUid();

                     rpc.Discord_UpdatePresence(presence);
                  } catch (Throwable t) {
                     System.err.println("[SkuikDLC] Discord RPC отключён: " + t.getMessage());
                     started = false;
                     break;
                  }

                  try {
                     Thread.sleep(2000L);
                  } catch (InterruptedException e) {
                     Thread.currentThread().interrupt();
                     break;
                  }
               }
            }, "TH-RPC-Handler");
            thread.setDaemon(true);
            thread.start();
         }
      } catch (Throwable t) {
         started = false;
         System.err.println("[SkuikDLC] Discord RPC недоступен: " + t.getMessage());
      }
   }
}