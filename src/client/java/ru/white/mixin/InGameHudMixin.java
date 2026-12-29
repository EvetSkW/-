package ru.white.mixin;

import ru.white.MoluchClient;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.screen.HudLayoutEditor;
import ru.white.module.impl.render.CrosshairModule;
import ru.white.module.impl.render.NoRenderModule;
import ru.white.utils.render.ScreenBlur;
import ru.white.module.impl.render.ClickGuiModule;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.MoluchClient;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.utils.render.Render2D;
import ru.white.module.impl.render.BoardSpoofer;

@Environment(EnvType.CLIENT)
@Mixin({Hud.class})
public abstract class InGameHudMixin {
   @Inject(
      method = {"extractRenderState"},
      at = {@At("TAIL")}
   )
   public void onRender(GuiGraphicsExtractor var1, DeltaTracker var2, CallbackInfo var3) {
      Minecraft var4 = Minecraft.getInstance();
      if (var4.level != null) {
         ScreenBlur.frame();
         Screen var5 = var4.gui.screen();
         if (!this.isLoadingScreen(var5)) {
            var1.nextStratum();
            Render2D.beginOverlay();
            var1.pose().pushMatrix();
            RenderContextEvent var6 = new RenderContextEvent(var1, var2.getGameTimeDeltaPartialTick(false));
            ClickGuiModule var7 = MoluchClient.get().moduleManager().get(ClickGuiModule.class);
            boolean var8 = var7 != null && var7.hudEffect.is("Искажение");
            boolean var9 = var7 != null && var7.hudEffect.is("Блюр");
            if (var8 || var9) {
               ScreenBlur.capture(1);
            }

            MoluchClient.get().componentManager().get(HudLayoutEditor.class).post(var1.pose());
            var6.hook();
            MoluchClient.get().render2D().flushAll();
            MoluchClient.get().render2D().getFontRenderer().flush();
            if (var5 instanceof ChatScreen) {
               HudSettingsModule var10 = MoluchClient.get().moduleManager().get(HudSettingsModule.class);
               if (var10 != null) {
                  MoluchClient.get().render2D().flushAll();
                  MoluchClient.get().render2D().getFontRenderer().flush();
                  var10.elementPopup.render(var1);
                  MoluchClient.get().render2D().flushAll();
                  MoluchClient.get().render2D().getFontRenderer().flush();
               }
            }

            var1.pose().popMatrix();
            Render2D.endOverlay();
         }
      }
   }

   @Inject(
      method = {"extractEffects"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onRenderStatusEffectOverlay(GuiGraphicsExtractor var1, DeltaTracker var2, CallbackInfo var3) {
      var3.cancel();
   }

   @Inject(
      method = {"extractCrosshair"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void removeVanillaCrosshair(GuiGraphicsExtractor var1, DeltaTracker var2, CallbackInfo var3) {
      try {
         CrosshairModule var4 = CrosshairModule.getInstance();
         if (var4.isEnabled()) {
            var3.cancel();
         }
      } catch (Exception var5) {
      }
   }

   @Unique
   private boolean isLoadingScreen(Screen var1) {
      if (var1 == null) {
         return false;
      } else {
         String var2 = var1.getClass().getSimpleName().toLowerCase();
         String var3 = var1.getClass().getName().toLowerCase();
         if (var2.contains("loading")) {
            return true;
         } else if (var2.contains("progress")) {
            return true;
         } else if (var2.contains("connecting")) {
            return true;
         } else if (var2.contains("downloading")) {
            return true;
         } else if (var2.contains("terrain")) {
            return true;
         } else if (var2.contains("generating")) {
            return true;
         } else if (var2.contains("saving")) {
            return true;
         } else if (var2.contains("reload")) {
            return true;
         } else if (var2.contains("resource")) {
            return true;
         } else {
            return var2.contains("pack") ? true : var3.contains("mojang");
         }
      }
   }

   @Inject(
      method = {"extractConfusionOverlay"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onRenderNauseaOverlay(GuiGraphicsExtractor var1, float var2, CallbackInfo var3) {
      NoRenderModule var4 = NoRenderModule.getInstance();
      if (var4 != null && var4.isEnabled() && var4.ignoreZalupa.getValue()) {
         var3.cancel();
      }
   }

   @Inject(
      method = {"extractItemHotbar"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onRenderHotbar(GuiGraphicsExtractor var1, DeltaTracker var2, CallbackInfo var3) {
      HudSettingsModule var4 = MoluchClient.get().moduleManager().get(HudSettingsModule.class);
      if (var4 != null && var4.isEnabled() && var4.element.getValue("Hotbar")) {
         var3.cancel();
      }
   }

   @ModifyArg(
      method = {"lambda$displayScoreboardSidebar$1"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/Hud$1DisplayEntry;<init>(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/Component;I)V"
      ),
      index = 0
   )
   private Component spoofBoardEntry(Component var1) {
      BoardSpoofer var2 = MoluchClient.get().moduleManager().get(BoardSpoofer.class);
      if (var2 != null && var2.isEnabled()) {
         try {
            return var2.replace(var1);
         } catch (Exception var4) {
            return var1;
         }
      } else {
         return var1;
      }
   }

   @Inject(
      method = {"extractBossOverlay"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onRenderBossBar(GuiGraphicsExtractor var1, DeltaTracker var2, CallbackInfo var3) {
      NoRenderModule var4 = NoRenderModule.getInstance();
      if (var4 != null && var4.isEnabled() && var4.ignoreBossBar.getValue()) {
         var3.cancel();
      }
   }
}

