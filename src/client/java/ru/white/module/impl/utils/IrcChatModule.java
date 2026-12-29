package ru.white.module.impl.utils;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.impl.StringSetting;
import ru.white.utils.ChatMessageUtils;
import ru.white.utils.math.ColorUtils;

import java.awt.Color;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;

@ModuleInfoAnnotation(
   name = "IRC",
   desc = "Чат для общения между пользователями клиента (.irc <сообщение>)",
   category = ModuleCategory.OTHER,
   autoEnabled = false
)
@Environment(EnvType.CLIENT)
public class IrcChatModule extends Module {
   private static final String SERVER_HOST = "127.0.0.1";
   private static final int SERVER_PORT = 6667;
   private static final String SERVER_CHANNEL = "#MoluchClient";
   private static final long RECONNECT_DELAY = 15000L;
   private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
   private static final int[] NICK_COLORS = new int[]{
      5227511, 8505220, 16758605, 12216520, 15753874, 5099745, 11457921, 16766287, 7964363, 16747109, 6600182, 9795021
   };
   public StringSetting customNick = new StringSetting(this, "Ник", "");
   private String nickname;
   private Socket socket;
   private BufferedReader reader;
   private BufferedWriter writer;
   private volatile boolean running = false;
   private volatile boolean connected = false;
   private volatile boolean connecting = false;
   private volatile long lastAttempt = 0L;

   public static IrcChatModule getInstance() {
      return ModuleRegistry.get(IrcChatModule.class);
   }

   public boolean isConnected() {
      return this.connected;
   }

   public String getNickname() {
      return this.nickname != null ? this.nickname : this.resolveNickname();
   }

   public String getChannelName() {
      return "#MoluchClient";
   }

   public boolean hasCustomNick() {
      return !this.customNick.getValue().isBlank();
   }

   public void setCustomNick(String var1) {
      String var2 = sanitizeNick(var1);
      if (!var2.isEmpty()) {
         this.customNick.set(var2);
         this.applyNick(var2);
      }
   }

   public void resetNick() {
      this.customNick.set("");
      this.applyNick(this.getMinecraftNick());
   }

   private void applyNick(String var1) {
      if (this.connected && !var1.equalsIgnoreCase(this.nickname)) {
         try {
            this.sendRaw("NICK " + var1);
            this.printStatus("Смена ника: " + this.nickname + " → " + var1, ChatFormatting.GRAY);
         } catch (IOException var3) {
            this.printStatus("Ошибка смены ника: " + var3.getMessage(), ChatFormatting.RED);
         }
      }

      this.nickname = var1;
   }

   private String resolveNickname() {
      String var1 = sanitizeNick(this.customNick.getValue());
      return var1.isEmpty() ? this.getMinecraftNick() : var1;
   }

   private static String sanitizeNick(String var0) {
      return var0 == null ? "" : var0.trim().replaceAll("[^A-Za-z0-9_\\-\\[\\]{}^`|\\\\]", "");
   }

   @Override
   public void onEnable() {
      this.connect();
   }

   @Override
   public void onDisable() {
      this.disconnect();
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (this.isEnabled() && !this.connected && !this.connecting && System.currentTimeMillis() - this.lastAttempt > 15000L) {
         this.connect();
      }
   }

   private synchronized void connect() {
      if (!this.connecting && !this.running) {
         this.connecting = true;
         this.lastAttempt = System.currentTimeMillis();
         this.nickname = this.resolveNickname();
         Thread var1 = new Thread(this::doConnect, "IRC-Connect");
         var1.setDaemon(true);
         var1.start();
      }
   }

   private String getMinecraftNick() {
      try {
         String var1 = mc.getUser().getName();
         if (var1 != null && !var1.isEmpty()) {
            return var1.replaceAll("[^A-Za-z0-9_\\-\\[\\]{}^`|\\\\]", "_");
         }
      } catch (Throwable var2) {
         System.err.println("[IRC] Не удалось получить ник из Minecraft: " + var2.getMessage());
      }

      return "Player" + (int)(Math.random() * 10000.0);
   }

   private static Component prefix() {
      return ChatMessageUtils.gradientText("IRC", new Color(ColorUtils.fade(90)), new Color(ColorUtils.fade(180)));
   }

   private static void sendToChat(Component var0) {
      Minecraft var1 = Minecraft.getInstance();
      var1.execute(() -> {
         if (var1.player != null) {
            var1.player.sendSystemMessage(var0);
         } else {
            System.out.println("[IRC] " + var0.getString());
         }
      });
   }

   private static int nickColor(String var0) {
      return NICK_COLORS[Math.floorMod(var0.toLowerCase().hashCode(), NICK_COLORS.length)];
   }

   private static String clean(String var0) {
      return var0.replaceAll("\\x03\\d{1,2}(,\\d{1,2})?", "").replaceAll("[\\x00-\\x1F]", "").trim();
   }

   private static Component messageLine(String var0, String var1, boolean var2) {
      MutableComponent var3 = Component.literal(var0).withStyle(var2x -> var2x.withColor(TextColor.fromRgb(nickColor(var0))).withBold(var2));
      return Component.literal("")
         .append(Component.literal(LocalTime.now().format(TIME)).withStyle(ChatFormatting.DARK_GRAY))
         .append(Component.literal(" │ ").withStyle(ChatFormatting.DARK_GRAY))
         .append(prefix())
         .append(Component.literal(" ").withStyle(ChatFormatting.GRAY))
         .append(var3)
         .append(Component.literal(" ─ ").withStyle(ChatFormatting.DARK_GRAY))
         .append(Component.literal(clean(var1)).withStyle(ChatFormatting.WHITE));
   }

   private static Component statusLine(String var0, ChatFormatting var1) {
      return Component.literal("")
         .append(Component.literal(LocalTime.now().format(TIME)).withStyle(ChatFormatting.DARK_GRAY))
         .append(Component.literal(" │ ").withStyle(ChatFormatting.DARK_GRAY))
         .append(prefix())
         .append(Component.literal(" ").withStyle(ChatFormatting.GRAY))
         .append(Component.literal(var0).withStyle(var1));
   }

   private void printStatus(String var1, ChatFormatting var2) {
      sendToChat(statusLine(var1, var2));
   }

   private void doConnect() {
      try {
         this.socket = new Socket("127.0.0.1", 6667);
         this.socket.setTcpNoDelay(true);
         this.reader = new BufferedReader(new InputStreamReader(this.socket.getInputStream(), "UTF-8"));
         this.writer = new BufferedWriter(new OutputStreamWriter(this.socket.getOutputStream(), "UTF-8"));
         this.running = true;
         this.sendRaw("NICK " + this.nickname);
         this.sendRaw("USER moluch 0 * :MoluchClient " + this.nickname);
         this.listenLoop();
      } catch (IOException var5) {
         if (this.running) {
            this.printStatus("Соединение разорвано.", ChatFormatting.RED);
         } else {
            this.printStatus("Не удалось подключиться: " + var5.getMessage(), ChatFormatting.RED);
         }

         this.connected = false;
      } finally {
         this.connecting = false;
         this.lastAttempt = System.currentTimeMillis();
      }
   }

   private void disconnect() {
      this.running = false;
      this.connected = false;

      try {
         if (this.writer != null) {
            this.writer.write("QUIT :MoluchClient IRC\r\n");
            this.writer.flush();
         }
      } catch (IOException var3) {
      }

      try {
         if (this.socket != null) {
            this.socket.close();
         }
      } catch (IOException var2) {
      }

      this.socket = null;
      this.reader = null;
      this.writer = null;
   }

   private synchronized void sendRaw(String var1) throws IOException {
      if (this.writer != null) {
         this.writer.write(var1 + "\r\n");
         this.writer.flush();
      }
   }

   public void sendMessage(String var1) {
      if (!this.connected) {
         this.printStatus("Не подключено, сообщение не отправлено.", ChatFormatting.RED);
      } else {
         try {
            this.sendRaw("PRIVMSG #MoluchClient :" + var1);
            sendToChat(messageLine(this.nickname, var1, true));
         } catch (IOException var3) {
            this.printStatus("Ошибка отправки: " + var3.getMessage(), ChatFormatting.RED);
         }
      }
   }

   private void listenLoop() {
      try {
         String var1;
         try {
            while (this.running && (var1 = this.reader.readLine()) != null) {
               if (var1.startsWith("PING")) {
                  String var9 = var1.contains(" ") ? var1.substring(var1.indexOf(32) + 1) : "";
                  this.sendRaw("PONG " + var9);
               } else {
                  String var2 = this.numericReply(var1);
                  if ("001".equals(var2)) {
                     this.connected = true;
                     this.sendRaw("JOIN #MoluchClient");
                     this.printStatus("Подключено как " + this.nickname + " → #MoluchClient", ChatFormatting.GREEN);
                  } else if ("433".equals(var2)) {
                     this.nickname = this.nickname + "_";
                     this.sendRaw("NICK " + this.nickname);
                  } else if (var1.contains("PRIVMSG")) {
                     this.parsePrivmsg(var1);
                  } else {
                     String[] var3 = var1.split(" ", 3);
                     if (var3.length == 3 && var3[1].equals("NICK") && this.nickname != null && var3[0].startsWith(":" + this.nickname + "!")) {
                        this.nickname = var3[2].replace(":", "").trim();
                     }
                  }
               }
            }
         } catch (IOException var7) {
            if (this.running) {
               this.printStatus("Соединение разорвано.", ChatFormatting.RED);
            }
         }
      } finally {
         this.connected = false;
         this.running = false;
      }
   }

   private String numericReply(String var1) {
      if (!var1.startsWith(":")) {
         return null;
      } else {
         String[] var2 = var1.split(" ", 3);
         return var2.length >= 2 && var2[1].matches("\\d{3}") ? var2[1] : null;
      }
   }

   private void parsePrivmsg(String var1) {
      try {
         String var2 = var1.substring(1, var1.indexOf(33));
         int var3 = var1.indexOf("PRIVMSG");
         String var4 = var1.substring(var3 + "PRIVMSG".length()).trim();
         String var5 = var4.substring(0, var4.indexOf(58)).trim();
         String var6 = var4.substring(var4.indexOf(58) + 1);
         this.onMessage(var2, var5, var6);
      } catch (Exception var7) {
      }
   }

   protected void onMessage(String var1, String var2, String var3) {
      if (!var1.equalsIgnoreCase(this.nickname)) {
         sendToChat(messageLine(var1, var3, false));
      }
   }
}
