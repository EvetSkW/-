package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.MouseInput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;
import ru.white.manager.event_impl.MouseClickedEvent;
import ru.white.manager.event_impl.KeyPressEvent;
import ru.white.manager.event_impl.MouseButtonEvent;
import ru.white.screen.GuiEditor;
import ru.white.screen.GuiEditorRegistry;
import ru.white.manager.event_impl.RotationLookEvent;

@Environment(EnvType.CLIENT)
@Mixin({Mouse.class})
public class MouseMixin {
   @Shadow
   @Final
   private MinecraftClient client;

   @Inject(
      method = {"onMouseButton"},
      at = {@At("HEAD")}
   )
   private void onMouseButton(long var1, MouseInput var3, int var4, CallbackInfo var5) {
      GuiEditor var6 = GuiEditorRegistry.active();
      if (var6 != null && (var4 == 1 || var4 == 0)) {
         var6.rawMouseButton(
            this.editorMouseX(this.client.mouse.getX()),
            this.editorMouseY(this.client.mouse.getY()),
            var3.button(),
            var4 == 1
         );
      }

      if (var4 == 1 && this.client.currentScreen == null || var4 == 1 && this.client.currentScreen instanceof ChatScreen) {
         KeyPressEvent var7 = new KeyPressEvent(var3.getKeycode());
         var7.hook();
      }

      if (var4 == 1 && this.client.currentScreen == null || var4 == 1 && this.client.currentScreen instanceof ChatScreen) {
         double var17 = this.client.mouse.getX();
         double var9 = this.client.mouse.getY();
         double var11 = var17 * (double)this.client.getWindow().getScaledWidth() / (double)this.client.getWindow().getWidth();
         double var13 = var9 * (double)this.client.getWindow().getScaledHeight() / (double)this.client.getWindow().getHeight();
         Screen var15 = this.client.currentScreen;
         MouseButtonEvent var16 = new MouseButtonEvent(var3.button(), var4, var3.modifiers(), var15, var11, var13);
         var16.hook();
      }

      if (var4 == 0) {
         MinecraftClient var18 = MinecraftClient.getInstance();
         if (var18.currentScreen != null) {
            double var8 = var18.mouse.getX() * (double)var18.getWindow().getScaledWidth() / (double)var18.getWindow().getWidth();
            double var10 = var18.mouse.getY() * (double)var18.getWindow().getScaledHeight() / (double)var18.getWindow().getHeight();
            new MouseClickedEvent(var8, var10, var3.button(), var18.currentScreen).hook();
         }
      }
   }

   @Inject(
      method = {"onCursorPos"},
      at = {@At("TAIL")}
   )
   private void onEditorCursorPos(long var1, double var3, double var5, CallbackInfo var7) {
      GuiEditor var8 = GuiEditorRegistry.active();
      if (var8 != null) {
         var8.rawMouseMoved(this.editorMouseX(var3), this.editorMouseY(var5));
      }
   }

   @Unique
   private float editorMouseX(double var1) {
      float var3 = 2.0F / (float)this.client.getWindow().getScaleFactor();
      return (float)(Mouse.scaleX(this.client.getWindow(), var1) / (double)var3);
   }

   @Unique
   private float editorMouseY(double var1) {
      float var3 = 2.0F / (float)this.client.getWindow().getScaleFactor();
      return (float)(Mouse.scaleY(this.client.getWindow(), var1) / (double)var3);
   }

   @Inject(
      method = {"updateMouse"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/network/ClientPlayerEntity;changeLookDirection(DD)V"
      )},
      locals = LocalCapture.CAPTURE_FAILHARD,
      cancellable = true
   )
   private void onLook(double var1, CallbackInfo var3, double var4, double var6) {
      MinecraftClient var8 = MinecraftClient.getInstance();
      if (var8 != null && var8.player != null) {
         RotationLookEvent var9 = new RotationLookEvent(var4, var6);
         var9.hook();
         if (!var9.isCancelled()) {
            var8.player.changeLookDirection(var9.yaw, var9.pitch);
         }

         var3.cancel();
      }
   }
}
