package ru.white.module.impl.player;

import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.ChatMessageUtils;
import ru.white.utils.math.StopwatchTimer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

@ModuleInfoAnnotation(
   name = "Auto Leave",
   desc = "Автомотически ливает в нужное вам место",
   category = ModuleCategory.PLAYER
)
@Environment(EnvType.CLIENT)
public class AutoLeave extends Module {
   public final ModeSetting leaveMode = new ModeSetting(this, "Команда", "/hub", "/spawn", "/darena");
   public final BoolSetting onPlayerNearby = new BoolSetting(this, "Игрок рядом", true);
   public final FloatSetting playerRange = new FloatSetting(
      this, "Дистанция игрока", 20.0F, 10.0F, 50.0F, 1.0F
   );
   public final BoolSetting onPvpEnd = new BoolSetting(this, "Конец PvP", false);
   private final StopwatchTimer antiSpamTimer = new StopwatchTimer();
   private final StopwatchTimer darenaMenuTimer = new StopwatchTimer();
   private boolean waitingForDarenaMenu = false;
   private boolean leaveTriggered = false;
   private boolean didLeave = false;
   private int darenaClickTicks = 0;
   private static final long ANTI_SPAM_DELAY = 5000L;
   private static final long POST_LEAVE_COOLDOWN = 10000L;
   private long lastLeaveTime = 0L;

   public static AutoLeave get() {
      return ModuleRegistry.get(AutoLeave.class);
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (mc.player != null && mc.world != null) {
         if (this.didLeave && !this.leaveMode.is("/darena")) {
            double var2 = Math.abs(mc.player.getX());
            double var4 = Math.abs(mc.player.getZ());
            if (var2 <= 5.0 && var4 <= 5.0) {
               ChatMessageUtils.addChatMessage("§e[AutoLeave] §aТелепортация успешна, выключаюсь.");
               this.didLeave = false;
               this.setEnabled(false);
               return;
            }
         }

         if (this.waitingForDarenaMenu) {
            this.darenaClickTicks++;
            if (mc.currentScreen instanceof GenericContainerScreen var11) {
               GenericContainerScreenHandler var13 = (GenericContainerScreenHandler)var11.getScreenHandler();
               int var16 = var13.getRows() * 9;

               for (int var17 = 0; var17 < var16; var17++) {
                  Slot var18 = var13.getSlot(var17);
                  if (var18.hasStack() && var18.getStack().getItem() == Items.PUFFERFISH) {
                     mc.interactionManager.clickSlot(var13.syncId, var17, 0, SlotActionType.PICKUP, mc.player);
                     this.waitingForDarenaMenu = false;
                     this.darenaClickTicks = 0;
                     return;
                  }
               }

               if (this.darenaClickTicks > 40) {
                  this.waitingForDarenaMenu = false;
                  this.darenaClickTicks = 0;
               }
            } else if (this.darenaClickTicks > 60) {
               this.waitingForDarenaMenu = false;
               this.darenaClickTicks = 0;
            }
         } else if (System.currentTimeMillis() - this.lastLeaveTime >= 10000L) {
            if (this.antiSpamTimer.hasTimePassed(5000L)) {
               boolean var10 = false;
               String var3 = "";
               if (this.onPlayerNearby.getValue()) {
                  float var14 = this.playerRange.getValue();

                  for (PlayerEntity var6 : mc.world.getPlayers()) {
                     if (var6 != mc.player && var6.isAlive()) {
                        double var7 = (double)mc.player.distanceTo(var6);
                        if (var7 <= (double)var14) {
                           var10 = true;
                           var3 = "Игрок " + var6.getName().getString() + " рядом (" + (int)var7 + "м)";
                           break;
                        }
                     }
                  }
               }

               if (!var10 && this.onPvpEnd.getValue()) {
                  try {
                     ElytraHelper var15 = ModuleRegistry.get(ElytraHelper.class);
                     if (var15 != null && var15.isEnabled() && var15.isPvpJustEnded()) {
                        var10 = true;
                        var3 = "PvP закончился";
                        var15.clearPvpEnded();
                     }
                  } catch (Exception var9) {
                  }
               }

               if (var10) {
                  this.executeLeave(var3);
               }
            }
         }
      }
   }

   private void executeLeave(String var1) {
      this.antiSpamTimer.reset();
      this.lastLeaveTime = System.currentTimeMillis();
      String var2 = this.leaveMode.getValue();
      ChatMessageUtils.addChatMessage("§e[AutoLeave] §c" + var1 + " §7→ §a" + var2);
      switch (var2) {
         case "/hub":
            mc.player.networkHandler.sendChatCommand("hub");
            this.didLeave = true;
            break;
         case "/spawn":
            mc.player.networkHandler.sendChatCommand("spawn");
            this.didLeave = true;
            break;
         case "/darena":
            mc.player.networkHandler.sendChatCommand("darena");
            this.waitingForDarenaMenu = true;
            this.darenaMenuTimer.reset();
            this.darenaClickTicks = 0;
      }
   }

   @Override
   public void onDisable() {
      this.waitingForDarenaMenu = false;
      this.darenaClickTicks = 0;
      this.leaveTriggered = false;
      this.didLeave = false;
      super.onDisable();
   }
}
