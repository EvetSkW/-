package ru.white.mixin;

import ru.white.MoluchClient;
import ru.white.alt.AltManager;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.render.fog.FogRenderer.FogType;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.module.impl.render.WorldTweaks;
import ru.white.screen.HandEditorScreen;
import ru.white.inventorypreset.InventoryPresetHud;
import ru.white.utils.render.DrawUtils;
import ru.white.module.impl.render.NoRenderModule;
import ru.white.module.impl.render.MoggEffectModule;
import ru.white.manager.rotation.CameraTarget;
import ru.white.MoluchClient;
import ru.white.module.impl.render.ClickGuiScreen;
import ru.white.module.impl.render.GlassHandsModule;

@Environment(EnvType.CLIENT)
@Mixin({GameRenderer.class})
public abstract class GameRenderMixin {
   @Shadow
   @Final
   private MinecraftClient client;
   @Shadow
   @Final
   private GuiRenderer guiRenderer;
   @Shadow
   @Final
   private FogRenderer fogRenderer;
   @Shadow
   @Final
   GuiRenderState guiState;
   @Shadow
   @Final
   private Camera camera;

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
         target = "Lnet/minecraft/client/gui/render/GuiRenderer;render(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V",
         shift = Shift.AFTER
      )}
   )
   private void afterGuiRender(RenderTickCounter var1, boolean var2, CallbackInfo var3) {
      if (this.client.world != null && this.client.player != null) {
         if (!this.isLoadingScreen(this.client.currentScreen)) {
            if (this.client.getOverlay() == null) {
               if (this.shouldRenderOnTop(this.client.currentScreen)) {
                  this.guiState.clear();
                  int var4 = (int)this.client.mouse.getScaledX(this.client.getWindow());
                  int var5 = (int)this.client.mouse.getScaledY(this.client.getWindow());
                  float var6 = var1.getTickProgress(false);
                  DrawContext var7 = new DrawContext(this.client, this.guiState, var4, var5);
                  if (this.client.currentScreen instanceof ClickGuiScreen var8) {
                     var8.renderOverlay(var7, var1);
                  }

                  if (this.client.currentScreen instanceof InventoryScreen) {
                     InventoryPresetHud.render(var7, var4, var5);
                  }

                  this.guiRenderer.render(this.fogRenderer.getFogBuffer(FogType.NONE));
               }
            }
         }
      }
   }

   @ModifyExpressionValue(
      method = {"renderWorld"},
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
      method = {"tiltViewWhenHurt"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onTiltViewWhenHurt(MatrixStack var1, float var2, CallbackInfo var3) {
      NoRenderModule var4 = NoRenderModule.getInstance();
      if (var4 != null && var4.isEnabled() && var4.removeCamreZalupa.getValue()) {
         var3.cancel();
      }
   }

   @Inject(
      method = {"showFloatingItem"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onShowFloatingItem(ItemStack var1, CallbackInfo var2) {
      NoRenderModule var3 = NoRenderModule.getInstance();
      if (var3 != null && var3.isEnabled() && var3.ignoreTotemPop.getValue()) {
         var2.cancel();
      }
   }

   @Unique
   private boolean shouldRenderOnTop(Screen var1) {
      if (var1 == null) {
         return true;
      } else if (var1 instanceof ClickGuiScreen) {
         return true;
      } else if (var1 instanceof ChatScreen) {
         return true;
      } else {
         return var1 instanceof InventoryScreen ? true : var1 instanceof HandledScreen;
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

   @Shadow
   public abstract float getFov(Camera var1, float var2, boolean var3);

   @Inject(
      method = {"renderHand"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void spectator$hideHand(CallbackInfo var1) {
      if (CameraTarget.isActive()) {
         var1.cancel();
      }
   }

   @Inject(
      method = {"renderWorld"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;draw()V",
         shift = Shift.AFTER
      )}
   )
   private void captureHandsForEditor(RenderTickCounter var1, CallbackInfo var2) {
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
      method = {"renderWorld"},
      at = {@At(
         value = "INVOKE_STRING",
         target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V",
         args = {"ldc=hand"}
      )}
   )
   public void hookWorldRender(
      RenderTickCounter var1,
      CallbackInfo var2,
      @Local(ordinal = 0) Matrix4f var3,
      @Local(ordinal = 1) Matrix4f var4,
      @Local(ordinal = 0) float var5,
      @Local MatrixStack var6
   ) {
      if (this.client.world != null && this.client.player != null) {
          MoggEffectModule var7 = MoluchClient.get()
            .moduleManager()
            .get(MoggEffectModule.class);
         if (var7 != null) {
            var7.renderEffect();
         }

         MatrixStack var8 = new MatrixStack();
         var8.multiply(RotationAxis.POSITIVE_X.rotationDegrees(this.camera.getPitch()));
         var8.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(this.camera.getYaw() + 180.0F));
         DrawUtils.Matrix.lastProjMat.set(this.client.gameRenderer.getBasicProjectionMatrix(this.getFov(this.camera, var5, true)));
         DrawUtils.Matrix.lastModMat.set(RenderSystem.getModelViewMatrix());
         DrawUtils.Matrix.lastWorldSpaceMatrix.set(var8.peek().getPositionMatrix());
         WorldTweaks var9 = WorldTweaks.get();
         if (var9 != null) {
            var9.renderShaderRain();
         }
      }
   }
}

