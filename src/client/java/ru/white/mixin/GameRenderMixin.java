package ru.white.mixin;

import ru.white.MoluchClient;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.OptionsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.module.impl.render.WorldTweaks;
import ru.white.screen.AutoSwapItemScreen;
import ru.white.screen.AutoSwapRadialMenu;
import ru.white.screen.AltManagerScreen;
import ru.white.screen.HandEditorScreen;
import ru.white.screen.MainMenuScreen;
import ru.white.screen.UnHookAlertScreen;
import ru.white.screen.UnHookConfirmScreen;
import ru.white.screen.HudLayoutEditor;
import ru.white.inventorypreset.InventoryPresetHud;
import ru.white.inventorypreset.PresetManagerScreen;
import ru.white.utils.render.ChestSortRenderer;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.InventoryScreenOverlay;
import ru.white.utils.render.Render2D;
import ru.white.utils.render.ScreenBlur;
import ru.white.module.impl.render.NoRenderModule;
import ru.white.module.impl.render.MoggEffectModule;
import ru.white.module.impl.render.ClickGuiModule;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.manager.rotation.CameraTarget;
import ru.white.module.impl.render.ClickGuiScreen;
import ru.white.module.impl.render.GlassHandsModule;

@Environment(EnvType.CLIENT)
@Mixin({GameRenderer.class})
public abstract class GameRenderMixin {
   @Shadow
   @Final
   private Minecraft minecraft;
   @Shadow
   @Final
   private GuiRenderer guiRenderer;
   @Shadow
   @Final
   private FogRenderer fogRenderer;
   @Shadow
   @Final
   private GameRenderState gameRenderState;
   @Shadow
   @Final
   private Camera mainCamera;

   @Inject(
      method = {"close"},
      at = {@At("RETURN")}
   )
   private void onClose(CallbackInfo var1) {
      if (MoluchClient.get() != null && MoluchClient.get().render2D() != null) {
         MoluchClient.get().render2D().close();
      }
   }

   @Inject(
      method = {"render"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V"
      )}
   )
   private void beforeGuiRender(CallbackInfo var1) {
      if (this.minecraft.level != null) {
         ScreenBlur.frame();
         Screen var2 = this.minecraft.gui.screen();
         if (!this.isLoadingScreen(var2)) {
            GuiGraphicsExtractor var3 = new GuiGraphicsExtractor(
               this.minecraft,
               this.gameRenderState.guiRenderState,
               (int)this.minecraft.mouseHandler.getScaledXPos(this.minecraft.getWindow()),
               (int)this.minecraft.mouseHandler.getScaledYPos(this.minecraft.getWindow())
            );
            DeltaTracker var4 = this.minecraft.getDeltaTracker();
            var3.nextStratum();
            Render2D.beginOverlay();
            var3.pose().pushMatrix();
            RenderContextEvent var5 = new RenderContextEvent(var3, var4.getGameTimeDeltaPartialTick(false));
            ClickGuiModule var6 = MoluchClient.get().moduleManager().get(ClickGuiModule.class);
            boolean var7 = var6 != null && var6.hudEffect.is("Искажение");
            boolean var8 = var6 != null && var6.hudEffect.is("Блюр");
            if (var7 || var8) {
               ScreenBlur.capture(1);
            }

            MoluchClient.get().componentManager().get(HudLayoutEditor.class).post(var3.pose());
            var5.hook();
            MoluchClient.get().render2D().flushAll();
            MoluchClient.get().render2D().getFontRenderer().flush();
            if (var2 instanceof ChatScreen) {
               HudSettingsModule var9 = MoluchClient.get().moduleManager().get(HudSettingsModule.class);
               if (var9 != null) {
                  MoluchClient.get().render2D().flushAll();
                  MoluchClient.get().render2D().getFontRenderer().flush();
                  var9.elementPopup.render(var3);
                  MoluchClient.get().render2D().flushAll();
                  MoluchClient.get().render2D().getFontRenderer().flush();
               }
            }

            var3.pose().popMatrix();
            Render2D.endOverlay();
         }
      }
   }

   @Inject(
      method = {"render"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V",
         shift = Shift.AFTER
      )}
   )
   private void afterMenuGuiRender(CallbackInfo var1) {
      if (this.minecraft.gui.overlay() == null) {
         Screen var2 = this.minecraft.gui.screen();
         if (var2 instanceof MainMenuScreen var3) {
            var3.renderOverlay(null);
         } else if (var2 instanceof AltManagerScreen var4) {
            int var5 = (int)this.minecraft.mouseHandler.getScaledXPos(this.minecraft.getWindow());
            int var6 = (int)this.minecraft.mouseHandler.getScaledYPos(this.minecraft.getWindow());
            float var7 = this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            var4.renderOverlay(null, var5, var6, var7);
         }
      }
   }

   @Inject(
      method = {"render"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V",
         shift = Shift.AFTER
      )}
   )
   private void afterGuiRender(CallbackInfo var1) {
      if (this.minecraft.level != null && this.minecraft.player != null) {
         if (!this.isLoadingScreen(this.minecraft.gui.screen())) {
            if (this.minecraft.gui.overlay() == null) {
               if (this.shouldRenderOnTop(this.minecraft.gui.screen())) {
                  GuiRenderState guiRenderState = this.gameRenderState.guiRenderState;
                  guiRenderState.reset();
                  int var4 = (int)this.minecraft.mouseHandler.getScaledXPos(this.minecraft.getWindow());
                  int var5 = (int)this.minecraft.mouseHandler.getScaledYPos(this.minecraft.getWindow());
                  DeltaTracker deltaTracker = this.minecraft.getDeltaTracker();
                  float var6 = deltaTracker.getGameTimeDeltaPartialTick(false);
                  GuiGraphicsExtractor var7 = new GuiGraphicsExtractor(this.minecraft, guiRenderState, var4, var5);
                  if (this.minecraft.gui.screen() instanceof ClickGuiScreen var8) {
                     var8.renderOverlay(var7, deltaTracker);
                  }

                  if (this.minecraft.gui.screen() instanceof UnHookConfirmScreen var8) {
                     var8.renderOverlay(var7, var4, var5, var6);
                  }

                  if (this.minecraft.gui.screen() instanceof UnHookAlertScreen var8) {
                     var8.renderOverlay(var7, var4, var5, var6);
                  }

                  if (this.minecraft.gui.screen() instanceof AutoSwapItemScreen var8) {
                     var8.renderOverlay(var7, var4, var5, var6);
                  }

                  if (this.minecraft.gui.screen() instanceof AutoSwapRadialMenu var8) {
                     var8.renderOverlay(var7, var4, var5, var6);
                  }

                  if (this.minecraft.gui.screen() instanceof AltManagerScreen var8) {
                     var8.renderOverlay(var7, var4, var5, var6);
                  }

                  if (this.minecraft.gui.screen() instanceof PresetManagerScreen var8) {
                     var8.renderOverlay(var7, var4, var5, var6);
                  }

                  if (this.minecraft.gui.screen() instanceof InventoryScreenOverlay var8) {
                     var8.renderClientOverlay(var7, var4, var5, var6);
                  }

                  if (this.minecraft.gui.screen() instanceof AbstractContainerScreen<?> var8) {
                     ChestSortRenderer.render(var7, var8, var4, var5);
                  }

                  if (this.minecraft.gui.screen() instanceof InventoryScreen) {
                     InventoryPresetHud.render(var7, var4, var5);
                  }

                  this.guiRenderer.render();
               }
            }
         }
      }
   }

   @ModifyExpressionValue(
      method = {"renderLevel"},
      at = {@At(
         value = "INVOKE",
         target = "Ljava/lang/Math;max(FF)F",
         ordinal = 0
      )}
   )
   private float onNauseaDistortion(float var1) {
      NoRenderModule var2 = NoRenderModule.getInstance();
      return var2 != null && var2.isEnabled() && var2.ignoreZalupa.getValue() ? 0.0F : var1;
   }

   @Inject(
      method = {"bobHurt"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onTiltViewWhenHurt(CameraRenderState cameraRenderState, PoseStack poseStack, CallbackInfo var3) {
      NoRenderModule var4 = NoRenderModule.getInstance();
      if (var4 != null && var4.isEnabled() && var4.removeCamreZalupa.getValue()) {
         var3.cancel();
      }
   }

   @Unique
   private boolean shouldRenderOnTop(Screen var1) {
      if (var1 == null) {
         return true;
      } else if (var1 instanceof ClickGuiScreen
         || var1 instanceof UnHookConfirmScreen
         || var1 instanceof UnHookAlertScreen
         || var1 instanceof AutoSwapItemScreen
         || var1 instanceof AutoSwapRadialMenu
         || var1 instanceof AltManagerScreen
         || var1 instanceof PresetManagerScreen) {
         return true;
      } else if (var1 instanceof ChatScreen) {
         return true;
      } else {
         return var1 instanceof InventoryScreen ? true : var1 instanceof AbstractContainerScreen;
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
      method = {"renderItemInHand"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void spectator$hideHand(
      CameraRenderState cameraRenderState, PlayerRenderState playerRenderState, GpuTextureView gpuTextureView, CallbackInfo var1
   ) {
      if (CameraTarget.isActive()) {
         var1.cancel();
      }
   }

   @Inject(
      method = {"renderItemInHand"},
      at = {@At("RETURN")}
   )
   private void captureHandsForEditor(
      CameraRenderState cameraRenderState, PlayerRenderState playerRenderState, GpuTextureView gpuTextureView, CallbackInfo var2
   ) {
      HandEditorScreen var3 = HandEditorScreen.getInstance();
      if (var3.isActive()) {
         var3.captureAfterHands();
      } else {
         GlassHandsModule var4 = GlassHandsModule.getInstance();
         if (var4 != null && var4.isEnabled()) {
            var4.finishRender();
         }
      }
   }

   @Inject(
      method = {"render3dHud"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/GameRenderer;renderItemInHand(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lcom/mojang/renderpearl/api/textures/GpuTextureView;)V"
      )}
   )
   public void hookWorldRender(
      CameraRenderState cameraRenderState,
      PlayerRenderState playerRenderState,
      OptionsRenderState optionsRenderState,
      boolean useHudTarget,
      CallbackInfo var2
   ) {
      if (this.minecraft.level != null && this.minecraft.player != null) {
         MoggEffectModule var7 = MoluchClient.get().moduleManager().get(MoggEffectModule.class);
         if (var7 != null) {
            var7.renderEffect();
         }

         DrawUtils.Matrix.lastProjMat.set(ru.white.utils.math.ProjectionUtils.getProjectionMatrix(this.mainCamera.getFov()));
         DrawUtils.Matrix.lastModMat.set(RenderSystem.getModelViewMatrixCopy());
         DrawUtils.Matrix.lastWorldSpaceMatrix.set(cameraRenderState.viewRotationMatrix);
         WorldTweaks var9 = WorldTweaks.get();
         if (var9 != null) {
            var9.renderShaderRain();
         }
      }
   }
}
