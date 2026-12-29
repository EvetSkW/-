package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Environment(EnvType.CLIENT)
@Mixin({AbstractContainerScreen.class})
public interface HandledScreenAccessor {
   @Accessor("leftPos")
   int getScreenX();

   @Accessor("topPos")
   int getScreenY();

   @Accessor("hoveredSlot")
   Slot getHoveredSlot();

   @Invoker("slotClicked")
   void invokeMouseClick(Slot var1, int var2, int var3, ContainerInput var4);
}
