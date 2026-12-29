package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.manager.event_impl.MouseClickedEvent;
import ru.white.manager.event_impl.KeyPressEvent;
import ru.white.manager.event_impl.MouseButtonEvent;
import ru.white.screen.GuiEditor;
import ru.white.screen.GuiEditorRegistry;
import ru.white.manager.event_impl.RotationLookEvent;
import ru.white.utils.MouseButtonConverter;

@Environment(EnvType.CLIENT)
@Mixin({MouseHandler.class})
public class MouseMixin {
   @Shadow
   @Final
   private Minecraft minecraft;

   @Inject(
      method = {"onButton"},
      at = {@At("HEAD")}
   )
   private void onMouseButton(long var1, MouseButtonInfo var3, int var4, CallbackInfo var5) {
      GuiEditor var6 = GuiEditorRegistry.active();
      if (var6 != null && (var4 == 1 || var4 == 0)) {
         var6.rawMouseButton(
            this.editorMouseX(this.minecraft.mouseHandler.xpos()),
            this.editorMouseY(this.minecraft.mouseHandler.ypos()),
            MouseButtonConverter.fromSdl(var3.button()),
            var4 == 1
         );
      }

      if (var4 == 1 && this.minecraft.gui.screen() == null || var4 == 1 && this.minecraft.gui.screen() instanceof ChatScreen) {
         int key = MouseButtonConverter.fromSdl(var3.input());
         if (key >= 0) {
            KeyPressEvent var7 = new KeyPressEvent(key);
            var7.hook();
         }
      }

      if (var4 == 1 && this.minecraft.gui.screen() == null || var4 == 1 && this.minecraft.gui.screen() instanceof ChatScreen) {
         double var17 = this.minecraft.mouseHandler.xpos();
         double var9 = this.minecraft.mouseHandler.ypos();
         double var11 = var17 * (double)this.minecraft.getWindow().getGuiScaledWidth() / (double)this.minecraft.getWindow().getScreenWidth();
         double var13 = var9 * (double)this.minecraft.getWindow().getGuiScaledHeight() / (double)this.minecraft.getWindow().getScreenHeight();
         Screen var15 = this.minecraft.gui.screen();
         MouseButtonEvent var16 = new MouseButtonEvent(MouseButtonConverter.fromSdl(var3.button()), var4, var3.modifiers(), var15, var11, var13);
         var16.hook();
      }

      if (var4 == 0) {
         Minecraft var18 = Minecraft.getInstance();
         if (var18.gui.screen() != null) {
            double var8 = var18.mouseHandler.xpos() * (double)var18.getWindow().getGuiScaledWidth() / (double)var18.getWindow().getScreenWidth();
            double var10 = var18.mouseHandler.ypos() * (double)var18.getWindow().getGuiScaledHeight() / (double)var18.getWindow().getScreenHeight();
            new MouseClickedEvent(var8, var10, MouseButtonConverter.fromSdl(var3.button()), var18.gui.screen()).hook();
         }
      }
   }

   @Inject(
      method = {"onMove"},
      at = {@At("TAIL")}
   )
   private void onEditorCursorPos(long var1, double var3, double var5, double var7, double var9, CallbackInfo var11) {
      GuiEditor var8 = GuiEditorRegistry.active();
      if (var8 != null) {
         var8.rawMouseMoved(this.editorMouseX(var3), this.editorMouseY(var5));
      }
   }

   @Unique
   private float editorMouseX(double var1) {
      float var3 = 2.0F / (float)this.minecraft.getWindow().getGuiScale();
      return (float)(MouseHandler.getScaledXPos(this.minecraft.getWindow(), var1) / (double)var3);
   }

   @Unique
   private float editorMouseY(double var1) {
      float var3 = 2.0F / (float)this.minecraft.getWindow().getGuiScale();
      return (float)(MouseHandler.getScaledYPos(this.minecraft.getWindow(), var1) / (double)var3);
   }

   @Redirect(
      method = {"turnPlayer"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"
      )}
   )
   private void onLook(LocalPlayer player, double yaw, double pitch) {
      RotationLookEvent event = new RotationLookEvent(yaw, pitch);
      event.hook();
      if (!event.isCancelled()) {
         player.turn(event.yaw, event.pitch);
      }
   }
}
