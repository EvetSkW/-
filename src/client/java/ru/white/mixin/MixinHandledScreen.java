package ru.white.mixin;

import ru.white.MoluchClient;

import java.util.ArrayList;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.module.impl.player.LockSlotModule;
import ru.white.inventorypreset.PresetManagerScreen;
import ru.white.inventorypreset.InventoryPresetManager;
import ru.white.module.impl.utils.UnHookModule;
import ru.white.utils.render.ChestSortRenderer;
import ru.white.module.impl.utils.ItemScrollerModule;

@Environment(EnvType.CLIENT)
@Mixin({HandledScreen.class})
public abstract class MixinHandledScreen<T extends ScreenHandler> extends Screen {
   @Shadow
   @Final
   protected T handler;
   @Shadow
   @Nullable
   protected Slot focusedSlot;
   private long time = 0L;
   @Unique
   private static final int PRESET_BUTTON_SIZE = 18;
   @Unique
   private ButtonWidget presetButton;

   @Shadow
   protected abstract void onMouseClick(Slot var1, int var2, int var3, SlotActionType var4);

   protected MixinHandledScreen(Text var1) {
      super(var1);
   }

   @Inject(
           method = {"init"},
           at = {@At("TAIL")}
   )
   private void initPresetButton(CallbackInfo var1) {
      if (UnHookModule.unhooked) return;

      if (((Object)this) instanceof InventoryScreen && this.client != null) {
         HandledScreenAccessor var2 = (HandledScreenAccessor)((Object)this);
         this.presetButton = ButtonWidget.builder(
                         Text.empty(), var1x -> this.client.setScreen(new PresetManagerScreen(this))
                 )
                 .dimensions(var2.getScreenX() + 151, var2.getScreenY() - 20, 18, 18)
                 .build();
         this.addDrawableChild(this.presetButton);
      }
   }

   @Inject(
           method = {"mouseClicked"},
           at = {@At("HEAD")},
           cancellable = true
   )
   private void clickPresetUi(Click var1, boolean var2, CallbackInfoReturnable<Boolean> var3) {
      if (UnHookModule.unhooked) return;

      if (((Object)this) instanceof InventoryScreen && this.client != null && var1.button() == 0 && MoluchClient.get() != null) {
         InventoryPresetManager var4 = MoluchClient.get().inventoryPresetManager();
         if (var4 != null && !var4.activePreset().isEmpty()) {
            HandledScreenAccessor var5 = (HandledScreenAccessor)this;
            int var6 = var5.getScreenX();
            int var7 = var5.getScreenY();
            double var8 = var1.x();
            double var10 = var1.y();
            Map var12 = var4.missingItems();
            ArrayList var13 = new ArrayList(var12.values());
            int var14 = Math.min(8, Math.max(1, var13.size()));
            int var15 = var4.missingScroll(var13.size(), var14);
            int var16 = var6 + 182;
            int var17 = var7 + 8;
            byte var18 = 118;
            byte var19 = 21;
            int var20 = var17 + 25;

            for (int var21 = var15; var21 < Math.min(var13.size(), var15 + var14); var21++) {
               InventoryPresetManager.iiliilliliilliliilliliillilliililliililiililli var22 = (InventoryPresetManager.iiliilliliilliliilliliillilliililliililiililli)var13.get(var21);
               if (inside(var8, var10, var16 + 4, var20, var18 - 8, var19 - 2)) {
                  var4.searchAuction(var22);
                  var3.setReturnValue(true);
                  return;
               }

               var20 += var19;
            }

            if (var12.isEmpty()) {
               var20 += var19;
            }

            int var24 = 31 + var14 * var19 + 27;
            int var25 = var17 + var24 - 23;
            if (inside(var8, var10, var16 + 5, var25, var18 - 10, 18)) {
               if (var4.isArranging()) {
                  var4.cancelArrange(true);
               } else {
                  var4.startArrange();
               }

               var3.setReturnValue(true);
            }
         }
      }
   }

   @Inject(
           method = {"mouseClicked"},
           at = {@At("HEAD")},
           cancellable = true
   )
   private void clickChestSortUi(Click var1, boolean var2, CallbackInfoReturnable<Boolean> var3) {
      if (this.client != null
              && var1.button() == 0
              && MoluchClient.get() != null
              && MoluchClient.get().chestSortManager() != null) {
         if (ChestSortRenderer.mouseClicked((HandledScreen<?>)(Object)this, var1.x(), var1.y())) {
            var3.setReturnValue(true);
         }
      }
   }

   @Inject(
           method = {"render"},
           at = {@At("HEAD")}
   )
   private void renderChestSortUi(DrawContext var1, int var2, int var3, float var4, CallbackInfo var5) {
      HandledScreen var6 = (HandledScreen)((Object)this);
      if (this.client != null && var6 instanceof HandledScreen && !(var6 instanceof InventoryScreen)) {
         ChestSortRenderer.render(var1, var6, var2, var3);
      }
   }

   @Inject(
           method = {"mouseScrolled"},
           at = {@At("HEAD")},
           cancellable = true
   )
   private void scrollPresetMissing(double var1, double var3, double var5, double var7, CallbackInfoReturnable<Boolean> var9) {
      if (UnHookModule.unhooked) return;

      if (((Object)this) instanceof InventoryScreen && MoluchClient.get() != null) {
         InventoryPresetManager var10 = MoluchClient.get().inventoryPresetManager();
         if (var10 != null && !var10.activePreset().isEmpty()) {
            int var11 = var10.missingItems().size();
            if (var11 > 8) {
               HandledScreenAccessor var12 = (HandledScreenAccessor)this;
               int var13 = var12.getScreenX() + 182;
               int var14 = var12.getScreenY() + 8;
               short var15 = 226;
               if (inside(var1, var3, var13, var14, 118, var15)) {
                  var10.scrollMissing(var7 < 0.0 ? 1 : -1, var11, 8);
                  var9.setReturnValue(true);
               }
            }
         }
      }
   }

   @Unique
   private static boolean inside(double var0, double var2, int var4, int var5, int var6, int var7) {
      return var0 >= (double)var4 && var0 < (double)(var4 + var6) && var2 >= (double)var5 && var2 < (double)(var5 + var7);
   }

   @Inject(
           method = {"render"},
           at = {@At("HEAD")}
   )
   private void onRender(CallbackInfo var1) {
      if (this.presetButton != null) {
         this.presetButton.visible = !UnHookModule.unhooked;
      }

      ItemScrollerModule var2 = ItemScrollerModule.getInstance();
      if (this.client != null && var2.isEnabled()) {
         boolean var3 = this.hasShiftDown();
         if (GLFW.glfwGetMouseButton(this.client.getWindow().getHandle(), 0) == 1
                 && var3
                 && this.focusedSlot != null
                 && this.focusedSlot.hasStack()
                 && (float)(System.currentTimeMillis() - this.time) > var2.delay.getValue()) {
            this.onMouseClick(this.focusedSlot, this.focusedSlot.id, 0, SlotActionType.QUICK_MOVE);
            this.time = System.currentTimeMillis();
         }
      }
   }

   @Unique
   private boolean hasShiftDown() {
      return InputUtil.isKeyPressed(MinecraftClient.getInstance().getWindow(), 340)
              || InputUtil.isKeyPressed(MinecraftClient.getInstance().getWindow(), 344);
   }

   @Unique
   private boolean hasControlDown() {
      return InputUtil.isKeyPressed(MinecraftClient.getInstance().getWindow(), 341)
              || InputUtil.isKeyPressed(MinecraftClient.getInstance().getWindow(), 345);
   }

   @Inject(
           method = {"keyPressed"},
           at = {@At("HEAD")},
           cancellable = true
   )
   private void onKeyPressed(KeyInput var1, CallbackInfoReturnable<Boolean> var2) {
      if (this.client != null && this.client.player != null) {
         LockSlotModule var3 = MoluchClient.get().moduleManager().get(LockSlotModule.class);
         if (this.client.options.dropKey.matchesKey(var1)
                 && this.focusedSlot != null
                 && this.focusedSlot.hasStack()
                 && var3 != null
                 && var3.isDropProtected(this.focusedSlot.getStack(), this.toInventorySlot(this.focusedSlot.id))) {
            var2.setReturnValue(true);
            var2.cancel();
         } else {
            ItemScrollerModule var4 = ItemScrollerModule.getInstance();
            if (var4 != null && var4.isEnabled()) {
               if (this.client.options.dropKey.matchesKey(var1)
                       && this.hasControlDown()
                       && this.hasShiftDown()
                       && this.focusedSlot != null
                       && this.focusedSlot.hasStack()) {
                  ItemStack var5 = this.focusedSlot.getStack();
                  Item var6 = var5.getItem();

                  for (Slot var8 : this.handler.slots) {
                     int var9 = this.toInventorySlot(var8.id);
                     if (var8.hasStack() && var8.getStack().getItem() == var6 && (var3 == null || !var3.isDropProtected(var8.getStack(), var9))) {
                        this.onMouseClick(var8, var8.id, 1, SlotActionType.THROW);
                     }
                  }

                  var2.setReturnValue(true);
                  var2.cancel();
               }
            }
         }
      }
   }

   @Unique
   private int toInventorySlot(int var1) {
      if (((Object)this) instanceof InventoryScreen) {
         return InventoryPresetManager.screenToLogicalSlot(var1);
      } else {
         if (((Object)this) instanceof GenericContainerScreen var2) {
            int var3 = ((GenericContainerScreenHandler)var2.getScreenHandler()).getRows() * 9;
            int var4 = var1 - var3;
            if (var4 >= 0 && var4 < 27) {
               return 9 + var4;
            }

            if (var4 >= 27 && var4 < 36) {
               return var4 - 27;
            }
         }

         return -1;
      }
   }
}