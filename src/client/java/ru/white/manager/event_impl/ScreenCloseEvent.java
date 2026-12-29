package ru.white.manager.event_impl;

import ru.white.manager.events.CancellableEvent;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screens.Screen;

@Environment(EnvType.CLIENT)
public class ScreenCloseEvent extends CancellableEvent {
   private Screen screen;
   private int windowId;

      public Screen getScreen() {
      return this.screen;
   }

      public int getWindowId() {
      return this.windowId;
   }

      public ScreenCloseEvent(Screen var1, int var2) {
      this.screen = var1;
      this.windowId = var2;
   }
}
