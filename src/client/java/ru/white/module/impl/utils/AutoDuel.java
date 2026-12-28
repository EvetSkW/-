package ru.white.module.impl.utils;

import ru.white.manager.event_impl.PacketEvent;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.math.Timer;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import net.minecraft.network.packet.s2c.play.OpenScreenS2CPacket;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;

@ModuleInfoAnnotation(
   name = "Auto Duel",
   desc = "Автоматически отправляет вызовы на дуэли (ReallyWorld)",
   category = ModuleCategory.OTHER
)
@Environment(EnvType.CLIENT)
public class AutoDuel extends Module {
   private static final Pattern pattern = Pattern.compile("^\\w{3,16}$");
   public final ModeSetting mode = new ModeSetting(
      this, "Режим", "Шары", "Щит", "Шипы 3", "Незеритка", "Читерский рай", "Лук", "Классик", "Тотемы", "Нодебафф"
   );
   private double lastPosX;
   private double lastPosY;
   private double lastPosZ;
   private final List<String> sent = new ArrayList<>();
   private int currentPlayerIndex = 0;
   private final Timer counter = new Timer();
   private final Timer counter2 = new Timer();
   private final Timer counterChoice = new Timer();
   private final Timer counterTo = new Timer();
   private static final String MENU_KIT = "kit";
   private static final String MENU_SETUP = "setup";
   private final Map<Integer, String> pendingMenus = new HashMap<>();

   @Override
   protected void onDisable() {
      this.pendingMenus.clear();
   }

   @PriorityAnnotation
   public void onUpdate(TickEvent var1) {
      if (mc.player != null && mc.world != null && mc.interactionManager != null) {
         List var2 = this.getOnlinePlayers();
         double var3 = Math.sqrt(
            Math.pow(this.lastPosX - mc.player.getX(), 2.0)
               + Math.pow(this.lastPosY - mc.player.getY(), 2.0)
               + Math.pow(this.lastPosZ - mc.player.getZ(), 2.0)
         );
         if (var3 > 500.0) {
            this.toggle();
         }

         this.lastPosX = mc.player.getX();
         this.lastPosY = mc.player.getY();
         this.lastPosZ = mc.player.getZ();
         if (this.counter2.isReached(800L * (long)var2.size())) {
            this.sent.clear();
            this.currentPlayerIndex = 0;
            this.counter2.reset();
         }

         this.handleContainer();
         if (!var2.isEmpty() && this.counter.isReached(1000L)) {
            if (this.currentPlayerIndex >= var2.size()) {
               this.currentPlayerIndex = 0;
            }

            String var5 = (String)var2.get(this.currentPlayerIndex);
            if (!this.sent.contains(var5) && !var5.equals(this.getSelfName())) {
               this.sendCommand("duel " + var5);
               this.sent.add(var5);
            }

            this.currentPlayerIndex++;
            this.counter.reset();
         }
      }
   }

   private void handleContainer() {
      if (mc.player.currentScreenHandler instanceof GenericContainerScreenHandler var1) {
         String var4 = this.pendingMenus.get(var1.syncId);
         if (var4 != null) {
            if (mc.currentScreen != null) {
               mc.setScreen(null);
            }

            if ("kit".equals(var4)) {
               if (this.counterChoice.isReached(150L)) {
                  int var3 = this.getKitSlot();
                  if (var3 >= 0) {
                     mc.interactionManager.clickSlot(var1.syncId, var3, 0, SlotActionType.QUICK_MOVE, mc.player);
                  }

                  this.counterChoice.reset();
               }
            } else if ("setup".equals(var4) && this.counterTo.isReached(150L)) {
               mc.interactionManager.clickSlot(var1.syncId, 0, 0, SlotActionType.QUICK_MOVE, mc.player);
               this.counterTo.reset();
            }
         }
      } else {
         this.pendingMenus.clear();
      }
   }

   @PriorityAnnotation
   public void onPacket(PacketEvent var1) {
      if (!var1.isSend()) {
         Packet var2 = var1.getPacket();
         if (var2 instanceof OpenScreenS2CPacket var3) {
            String var4 = var3.getName().getString();
            if (var4.contains("Выбор набора (1/1)")) {
               this.pendingMenus.put(var3.getSyncId(), "kit");
            } else if (var4.contains("Настройка поединка")) {
               this.pendingMenus.put(var3.getSyncId(), "setup");
            }
         }

         if (var2 instanceof GameMessageS2CPacket var5) {
            String var6 = var5.content().getString().toLowerCase();
            if (var6.contains("начало") && var6.contains("через") && var6.contains("секунд!") || var6.isEmpty()) {
               this.toggle();
            }
         }
      }
   }

   private int getKitSlot() {
      if (this.mode.is("Щит")) {
         return 0;
      } else if (this.mode.is("Шипы 3")) {
         return 1;
      } else if (this.mode.is("Лук")) {
         return 2;
      } else if (this.mode.is("Тотемы")) {
         return 3;
      } else if (this.mode.is("Нодебафф")) {
         return 4;
      } else if (this.mode.is("Шары")) {
         return 5;
      } else if (this.mode.is("Классик")) {
         return 6;
      } else if (this.mode.is("Читерский рай")) {
         return 7;
      } else {
         return this.mode.is("Незеритка") ? 8 : -1;
      }
   }

   private String getSelfName() {
      return mc.getSession().getUsername();
   }

   private void sendCommand(String var1) {
      if (mc.player != null && mc.player.networkHandler != null) {
         mc.player.networkHandler.sendChatCommand(var1.startsWith("/") ? var1.substring(1) : var1);
      }
   }

   private List<String> getOnlinePlayers() {
      ArrayList var1 = new ArrayList();
      if (mc.player != null && mc.player.networkHandler != null) {
         for (PlayerListEntry var3 : mc.player.networkHandler.getPlayerList()) {
            GameProfile var4 = var3.getProfile();
            if (var4 != null) {
               String var5 = var4.name();
               if (var5 != null && pattern.matcher(var5).matches()) {
                  var1.add(var5);
               }
            }
         }

         return var1;
      } else {
         return var1;
      }
   }
}
