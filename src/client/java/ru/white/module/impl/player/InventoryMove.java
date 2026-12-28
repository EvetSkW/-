package ru.white.module.impl.player;

import ru.white.manager.event_impl.PacketEvent;
import ru.white.manager.event_impl.ScreenCloseEvent;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.module.impl.render.ClickGuiScreen;
import ru.white.module.impl.utils.ReportHelperModule;
import ru.white.screen.AutoSwapItemScreen;
import ru.white.screen.AutoSwapRadialMenu;
import ru.white.utils.math.Timer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.network.packet.c2s.play.CraftRequestC2SPacket;
import net.minecraft.network.packet.s2c.play.CloseScreenS2CPacket;
import net.minecraft.screen.slot.SlotActionType;

@ModuleInfoAnnotation(
   name = "Inventory Move",
   desc = "Позволяет двигаться с открытым инвентарём",
   category = ModuleCategory.MOVEMENT
)
@Environment(EnvType.CLIENT)
public class InventoryMove extends Module {
   public final ModeSetting mode = new ModeSetting(this, "Тип", "FunTime", "Vanilla", "Legit");
   private final List<Packet<?>> packetQueue = new ArrayList<>();
   private final Set<Packet<?>> sendingPackets = new HashSet<>();
   private final Queue<ClickSlotC2SPacket> windowClickPacketQueue = new LinkedList<>();
   private final Timer timer = new Timer();
   public boolean stop = false;
   private boolean pendingClose = false;
   private long closeTime = 0L;
   private int legitStopTicks;
   private int stopTicksOut;
   private boolean stoppedStatus;
   private boolean previousStoppedStatus;
   public int ticksPostOnStop = 1;

   @PriorityAnnotation
   public void onUpdate(TickEvent var1) {
      if (mc.player != null) {
         if (this.mode.is("Legit") && this.legitStopTicks > 0) {
            this.setKey(false);
            this.legitStopTicks--;
         }

         if (this.mode.is("Vanilla") && !ReportHelperModule.isAutoListActive()) {
            KeyBinding[] var2 = new KeyBinding[]{
               mc.options.forwardKey, mc.options.backKey, mc.options.leftKey, mc.options.rightKey, mc.options.jumpKey
            };
            if (!(mc.currentScreen instanceof ChatScreen)
               && (
                  mc.currentScreen instanceof InventoryScreen
                     || mc.currentScreen instanceof AutoSwapRadialMenu
                     || mc.currentScreen instanceof ClickGuiScreen
                        && !ClickGuiScreen.searchActive
                     || mc.currentScreen instanceof AutoSwapItemScreen
                     || mc.currentScreen instanceof GenericContainerScreen
               )) {
               this.updateKeyBindingState(var2);
            }
         }

         if (this.mode.is("FunTime_2")) {
            if (this.previousStoppedStatus && this.stoppedStatus && this.stopTicksOut > 0) {
               this.useAccumulatedPackets();
            }

            this.previousStoppedStatus = this.stoppedStatus;
            if (this.stopTicksOut > 0) {
               this.stopTicksOut--;
            }

            this.stoppedStatus = this.stopTicksOut > 0;
            this.ticksPostOnStop++;
            if (this.stoppedStatus) {
               this.ticksPostOnStop = 0;
            }
         }

         if (this.pendingClose && System.currentTimeMillis() >= this.closeTime) {
            this.pendingClose = false;

            for (Packet var3 : this.packetQueue) {
               this.sendingPackets.add(var3);
               mc.getNetworkHandler().getConnection().send(var3, null);
            }

            this.packetQueue.clear();
            if (mc.player != null) {
               mc.execute(() -> {
                  if (mc.player != null) {
                     this.setKey(true);
                     mc.player.closeHandledScreen();
                  }
               });
            }
         }

         this.handleBypassMode();
      }
   }

   public boolean isMoving() {
      return mc.player == null
         ? false
         : mc.player.input.getMovementInput().y != 0.0F || mc.player.input.getMovementInput().x != 0.0F;
   }

   @PriorityAnnotation
   public void onPacket(PacketEvent var1) {
      if (!(var1.getPacket() instanceof CraftRequestC2SPacket)) {
         if (!ReportHelperModule.isAutoListActive()) {
            if (var1.getPacket() instanceof CloseScreenS2CPacket) {
               if (this.mode.is("FunTime_2")) {
                  var1.cancel();
               }
            } else if (var1.getPacket() instanceof ClickSlotC2SPacket var2) {
               if (this.mode.is("Legit") && var1.isSend() && (mc.currentScreen instanceof InventoryScreen || mc.currentScreen instanceof GenericContainerScreen)) {
                  this.legitStopTicks = 2;
               }

               if (this.sendingPackets.contains(var2)) {
                  this.sendingPackets.remove(var2);
               } else {
                  boolean var4 = mc.currentScreen instanceof InventoryScreen || mc.currentScreen instanceof GenericContainerScreen;
                  if (var1.isSend() && var4) {
                     if (this.mode.is("FunTime_2") && this.canStoppingOnWindowClick() && var2.slot() != -1) {
                        this.setStop(var2.actionType());
                        if (!this.stoppedStatus) {
                           if (!this.windowClickPacketQueue.contains(var2)) {
                              this.windowClickPacketQueue.add(var2);
                           }

                           this.ticksPostOnStop = 0;
                           var1.cancel();
                        }
                     }

                     if (this.mode.is("FunTime") && (this.isMoving() || mc.options.jumpKey.isPressed())) {
                        this.packetQueue.add(var2);
                        var1.cancel();
                     }
                  }
               }
            }
         }
      }
   }

   @PriorityAnnotation
   public void onClose(ScreenCloseEvent var1) {
      if (!ReportHelperModule.isAutoListActive()) {
         if (mc.currentScreen instanceof InventoryScreen || mc.currentScreen instanceof GenericContainerScreen) {
            if (this.mode.is("FunTime")) {
               var1.cancel();
               this.timer.reset();
               this.closeTime = System.currentTimeMillis() + 60L;
               this.pendingClose = true;
            }

            if (this.mode.is("FunTime_2")) {
               var1.cancel();
               this.timer.reset();
               this.closeTime = System.currentTimeMillis() + 50L;
               this.pendingClose = true;
            }
         }
      }
   }

   private void handleBypassMode() {
      KeyBinding[] var1 = new KeyBinding[]{
         mc.options.forwardKey, mc.options.backKey, mc.options.leftKey, mc.options.rightKey, mc.options.jumpKey
      };
      if (ReportHelperModule.isAutoListActive()) {
         this.setKey(false);
      } else if (!this.timer.isReached(60L)) {
         this.setKey(false);
      } else if (this.mode.is("FunTime_2") && this.stoppedStatus) {
         this.setKey(false);
      } else if (this.mode.is("Legit")) {
         if (this.legitStopTicks > 0) {
            this.setKey(false);
         } else if (this.isClientScreen()) {
            this.updateKeyBindingState(var1);
         }
      } else {
         if (!(mc.currentScreen instanceof ChatScreen)
            && (
               mc.currentScreen instanceof InventoryScreen
                  || mc.currentScreen instanceof AutoSwapRadialMenu
                  || mc.currentScreen instanceof ClickGuiScreen && !ClickGuiScreen.searchActive
                  || mc.currentScreen instanceof AutoSwapItemScreen
                  || mc.currentScreen instanceof GenericContainerScreen
            )) {
            this.updateKeyBindingState(var1);
         }
      }
   }

   private boolean isClientScreen() {
      return mc.currentScreen instanceof InventoryScreen
         || mc.currentScreen instanceof AutoSwapRadialMenu
         || mc.currentScreen instanceof AutoSwapItemScreen
         || mc.currentScreen instanceof ClickGuiScreen && !ClickGuiScreen.searchActive;
   }

   private void updateKeyBindingState(KeyBinding[] var1) {
      for (KeyBinding var5 : var1) {
         int var6 = var5.getDefaultKey().getCode();
         boolean var7 = InputUtil.isKeyPressed(mc.getWindow(), var6);
         var5.setPressed(var7);
      }
   }

   private void setKey(boolean var1) {
      KeyBinding[] var2 = new KeyBinding[]{
         mc.options.forwardKey, mc.options.backKey, mc.options.leftKey, mc.options.rightKey, mc.options.jumpKey
      };

      for (KeyBinding var6 : var2) {
         boolean var7 = var1 && InputUtil.isKeyPressed(mc.getWindow(), var6.getDefaultKey().getCode());
         var6.setPressed(var7);
      }
   }

   private boolean canStoppingOnWindowClick() {
      return this.isMoving() || mc.options.jumpKey.isPressed() || this.stoppedStatus;
   }

   private void setStop(SlotActionType var1) {
      this.stopTicksOut = this.ticksWindowClickOffset(var1 == null ? SlotActionType.PICKUP : var1) + 1;
   }

   private int ticksWindowClickOffset(SlotActionType var1) {
      return 1;
   }

   private void useAccumulatedPackets() {
      if (!this.windowClickPacketQueue.isEmpty()) {
         while (!this.windowClickPacketQueue.isEmpty()) {
            ClickSlotC2SPacket var1 = this.windowClickPacketQueue.poll();
            if (var1 != null) {
               this.sendingPackets.add(var1);
               mc.getNetworkHandler().getConnection().send(var1, null);
            }
         }

         this.ticksPostOnStop = 0;
      }
   }

   @Override
   public void onDisable() {
      this.stop = false;
      this.pendingClose = false;
      this.legitStopTicks = 0;
      this.useAccumulatedPackets();
      this.ticksPostOnStop = 1;
      this.packetQueue.clear();
      this.windowClickPacketQueue.clear();
      this.sendingPackets.clear();
      super.onDisable();
   }

   @Override
   public void onEnable() {
      this.useAccumulatedPackets();
      this.windowClickPacketQueue.clear();
      this.ticksPostOnStop = 1;
   }
}
