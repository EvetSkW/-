package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Environment(EnvType.CLIENT)
@Mixin({HandledScreen.class})
public interface HandledScreenAccessor {
   @Accessor("x")
   int getScreenX();

   @Accessor("y")
   int getScreenY();

   @Accessor("focusedSlot")
   Slot getHoveredSlot();

   @Invoker("onMouseClick")
   void invokeMouseClick(Slot var1, int var2, int var3, SlotActionType var4);
}
