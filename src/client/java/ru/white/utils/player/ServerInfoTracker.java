package ru.white.utils.player;

import ru.white.manager.event_impl.PacketEvent;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.math.PulseTimer;

import java.util.Objects;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.util.Mth;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.apache.commons.lang3.StringUtils;

@Environment(EnvType.CLIENT)
public final class ServerInfoTracker implements MinecraftAccessor {
   private static final PulseTimer pvpWatch = new PulseTimer();
   public static String server = "Local   ";
   public static float TPS = 20.0F;
   public static long timestamp;
   public static int anarchy;
   public static boolean pvpEnd;

   public static void tick() {
      anarchy = getAnarchyMode();
      server = getServer();
      pvpEnd = inPvpEnd();
      if (inPvp()) {
         pvpWatch.reset();
      }
   }

   public static void packet(PacketEvent var0) {
      Packet var10000 = var0.getPacket();
      Objects.requireNonNull(var10000);
      Object var1 = var10000;
      switch (var1) {
         case ClientboundSetTimePacket var3:
            long var4 = System.nanoTime();
            float var6 = 20.0F;
            float var7 = var6 * (1.0E9F / (float)(var4 - timestamp));
            TPS = Mth.clamp(var7, 0.0F, var6);
            timestamp = var4;
            break;
         default:
            break;
      }
   }

   public static boolean nullCheck() {
      return mc.player == null || mc.level == null;
   }

   private static String getServer() {
      if (!nullCheck() && mc.getConnection() != null && mc.getConnection().getServerData() != null && mc.getConnection().serverBrand() != null) {
         String var0 = mc.getConnection().getServerData().ip.toLowerCase();
         String var1 = mc.getConnection().serverBrand().toLowerCase();
         if (var1.contains("botfilter")) {
            return "FunTime";
         } else if (var1.contains("§6spooky§ccore")) {
            return "SpookyTime";
         } else if (var1.contains("holyworld") || var1.contains("vk.com/idwok")) {
            return "HolyWorld";
         } else {
            return var0.contains("reallyworld") ? "ReallyWorld" : var0;
         }
      } else {
         return "Vanilla";
      }
   }

   private static int getAnarchyMode() {
      Scoreboard var0 = mc.level.getScoreboard();
      Objective var1 = var0.getDisplayObjective(DisplaySlot.SIDEBAR);
      String var2 = server;
      switch (var2) {
         case "FunTime":
            if (var1 != null) {
               String[] var8 = var1.getDisplayName().getString().split("-");
               if (var8.length > 1) {
                  return Integer.parseInt(var8[1]);
               }
            }
            break;
         case "HolyWorld":
            for (PlayerScoreEntry var5 : var0.listPlayerScores(var1)) {
               String var6 = PlayerTeam.formatNameForTeam(var0.getPlayersTeam(var5.owner()), var5.ownerName()).getString();
               if (!var6.isEmpty()) {
                  String var7 = StringUtils.substringBetween(var6, "#", " -◆-");
                  if (var7 != null && !var7.isEmpty()) {
                     return Integer.parseInt(var7.replace(" 1.20", ""));
                  }
               }
            }
      }

      return -1;
   }

   public static boolean isPvp() {
      return !pvpWatch.finished(500.0);
   }

   private static boolean inPvp() {
      return mc.gui.hud
         .getBossOverlay()
         .events
         .values()
         .stream()
         .map(var0 -> var0.getName().getString().toLowerCase())
         .anyMatch(var0 -> var0.contains("pvp") || var0.contains("пвп"));
   }

   private static boolean inPvpEnd() {
      return mc.gui.hud
         .getBossOverlay()
         .events
         .values()
         .stream()
         .map(var0 -> var0.getName().getString().toLowerCase())
         .anyMatch(var0 -> (var0.contains("pvp") || var0.contains("пвп")) && (var0.contains("0") || var0.contains("1")));
   }

   public static String getWorldType() {
      return mc.level.dimension().identifier().getPath();
   }

   public static boolean isCopyTime() {
      return server.equals("SpookyTime");
   }

   public static boolean isFunTime() {
      return server.equals("FunTime");
   }

   public static boolean isReallyWorld() {
      return server.equals("ReallyWorld");
   }

   public static boolean isHolyWorld() {
      return server.equals("HolyWorld");
   }

   public static boolean isVanilla() {
      return server.equals("Vanilla");
   }

      private ServerInfoTracker() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

      public static int getAnarchy() {
      return anarchy;
   }

      public static boolean isPvpEnd() {
      return pvpEnd;
   }
}
