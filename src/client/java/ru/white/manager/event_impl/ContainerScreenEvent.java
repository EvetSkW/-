package ru.white.manager.event_impl;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;

@Environment(EnvType.CLIENT)
public class ContainerScreenEvent extends BaseEvent {
   private DrawContext drawContext;
   private HandledScreen<?> screen;
   private int mouseX;
   private int mouseY;

      public DrawContext getDrawContext() {
      return this.drawContext;
   }

      public HandledScreen<?> getScreen() {
      return this.screen;
   }

      public int getMouseX() {
      return this.mouseX;
   }

      public int getMouseY() {
      return this.mouseY;
   }

      public ContainerScreenEvent(DrawContext var1, HandledScreen<?> var2, int var3, int var4) {
      this.drawContext = var1;
      this.screen = var2;
      this.mouseX = var3;
      this.mouseY = var4;
   }
}
