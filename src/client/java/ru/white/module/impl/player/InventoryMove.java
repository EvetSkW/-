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
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundPlaceRecipePacket;
import net.minecraft.world.inventory.ContainerInput;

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
   private final Queue<ServerboundContainerClickPacket> windowClickPacketQueue = new LinkedList<>();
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
            KeyMapping[] var2 = new KeyMapping[]{
               mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keyJump
            };
            if (!(mc.gui.screen() instanceof ChatScreen)
               && (
                  mc.gui.screen() instanceof InventoryScreen
                     || mc.gui.screen() instanceof AutoSwapRadialMenu
                     || mc.gui.screen() instanceof ClickGuiScreen
                        && !ClickGuiScreen.searchActive
                     || mc.gui.screen() instanceof AutoSwapItemScreen
                     || mc.gui.screen() instanceof ContainerScreen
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
               mc.getConnection().getConnection().send(var3, null);
            }

            this.packetQueue.clear();
            if (mc.player != null) {
               mc.execute(() -> {
                  if (mc.player != null) {
                     this.setKey(true);
                     mc.player.closeContainer();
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
         : mc.player.input.getMoveVector().y != 0.0F || mc.player.input.getMoveVector().x != 0.0F;
   }

   @PriorityAnnotation
   public void onPacket(PacketEvent var1) {
      if (!(var1.getPacket() instanceof ServerboundPlaceRecipePacket)) {
         if (!ReportHelperModule.isAutoListActive()) {
            if (var1.getPacket() instanceof ClientboundContainerClosePacket) {
               if (this.mode.is("FunTime_2")) {
                  var1.cancel();
               }
            } else if (var1.getPacket() instanceof ServerboundContainerClickPacket var2) {
               if (this.mode.is("Legit") && var1.isSend() && (mc.gui.screen() instanceof InventoryScreen || mc.gui.screen() instanceof ContainerScreen)) {
                  this.legitStopTicks = 2;
               }

               if (this.sendingPackets.contains(var2)) {
                  this.sendingPackets.remove(var2);
               } else {
                  boolean var4 = mc.gui.screen() instanceof InventoryScreen || mc.gui.screen() instanceof ContainerScreen;
                  if (var1.isSend() && var4) {
                     if (this.mode.is("FunTime_2") && this.canStoppingOnWindowClick() && var2.slotNum() != -1) {
                        this.setStop(var2.containerInput());
                        if (!this.stoppedStatus) {
                           if (!this.windowClickPacketQueue.contains(var2)) {
                              this.windowClickPacketQueue.add(var2);
                           }

                           this.ticksPostOnStop = 0;
                           var1.cancel();
                        }
                     }

                     if (this.mode.is("FunTime") && (this.isMoving() || mc.options.keyJump.isDown())) {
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
         if (mc.gui.screen() instanceof InventoryScreen || mc.gui.screen() instanceof ContainerScreen) {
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
      KeyMapping[] var1 = new KeyMapping[]{
         mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keyJump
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
         if (!(mc.gui.screen() instanceof ChatScreen)
            && (
               mc.gui.screen() instanceof InventoryScreen
                  || mc.gui.screen() instanceof AutoSwapRadialMenu
                  || mc.gui.screen() instanceof ClickGuiScreen && !ClickGuiScreen.searchActive
                  || mc.gui.screen() instanceof AutoSwapItemScreen
                  || mc.gui.screen() instanceof ContainerScreen
            )) {
            this.updateKeyBindingState(var1);
         }
      }
   }

   private boolean isClientScreen() {
      return mc.gui.screen() instanceof InventoryScreen
         || mc.gui.screen() instanceof AutoSwapRadialMenu
         || mc.gui.screen() instanceof AutoSwapItemScreen
         || mc.gui.screen() instanceof ClickGuiScreen && !ClickGuiScreen.searchActive;
   }

   private void updateKeyBindingState(KeyMapping[] var1) {
      for (KeyMapping var5 : var1) {
         int var6 = var5.getDefaultKey().getValue();
         boolean var7 = InputConstants.isKeyDown(var6);
         var5.setDown(var7);
      }
   }

   private void setKey(boolean var1) {
      KeyMapping[] var2 = new KeyMapping[]{
         mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keyJump
      };

      for (KeyMapping var6 : var2) {
         boolean var7 = var1 && InputConstants.isKeyDown(var6.getDefaultKey().getValue());
         var6.setDown(var7);
      }
   }

   private boolean canStoppingOnWindowClick() {
      return this.isMoving() || mc.options.keyJump.isDown() || this.stoppedStatus;
   }

   private void setStop(ContainerInput var1) {
      this.stopTicksOut = this.ticksWindowClickOffset(var1 == null ? ContainerInput.PICKUP : var1) + 1;
   }

   private int ticksWindowClickOffset(ContainerInput var1) {
      return 1;
   }

   private void useAccumulatedPackets() {
      if (!this.windowClickPacketQueue.isEmpty()) {
         while (!this.windowClickPacketQueue.isEmpty()) {
            ServerboundContainerClickPacket var1 = this.windowClickPacketQueue.poll();
            if (var1 != null) {
               this.sendingPackets.add(var1);
               mc.getConnection().getConnection().send(var1, null);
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
