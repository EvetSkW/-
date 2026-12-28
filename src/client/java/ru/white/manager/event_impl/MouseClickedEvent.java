package ru.white.manager.event_impl;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screens.Screen;

@Environment(EnvType.CLIENT)
public class MouseClickedEvent extends BaseEvent {
   private final double mouseX;
   private final double mouseY;
   private final int button;
   private final Screen screen;

   public MouseClickedEvent(double var1, double var3, int var5, Screen var6) {
      this.mouseX = var1;
      this.mouseY = var3;
      this.button = var5;
      this.screen = var6;
   }

      public double getMouseX() {
      return this.mouseX;
   }

      public double getMouseY() {
      return this.mouseY;
   }

      public int getButton() {
      return this.button;
   }

      public Screen getScreen() {
      return this.screen;
   }
}
