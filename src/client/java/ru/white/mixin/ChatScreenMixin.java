package ru.white.mixin;

import ru.white.MoluchClient;
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.module.impl.utils.UnHookModule;
import ru.white.utils.MouseButtonConverter;

import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {
   @Shadow
   protected EditBox input;

   @Unique
   private List<String> suggestions = Collections.emptyList();

   @Unique
   private int selected = 0;

   @Unique
   private int boxX, boxY, boxW, boxCount;

   @Unique
   private static final int LINE_H = 12;

   @Inject(method = "handleChatInput", at = @At("HEAD"), cancellable = true)
   private void interceptMessage(String message, boolean addToHistory, CallbackInfo ci) {
      if (message.isEmpty()) return;

      if (UnHookModule.unhooked) {
         String code = UnHookModule.getCode();

         // 1. Проверяем код разблокировки
         boolean matchesCode = code != null && !code.isEmpty() && message.trim().equals(code.trim());
         if (matchesCode) {
            ci.cancel();
            UnHookModule unhook = MoluchClient.get().moduleManager().get(UnHookModule.class);
            if (unhook != null) {
               unhook.setEnabled(false, false);
            } else {
               UnHookModule.unhooked = false;
               UnHookModule.deleteBackup();
            }
            return;
         }

         // 2. ВСЁ остальное (включая ".", "!", команды) — отправляется в чат как обычный текст
         // Ничего не блокируем, просто выходим
         return;
      }

      // Стандартная обработка команд (когда UnHook выключен)
      char prefix = MoluchClient.get().commandManager().getPrefix();
      if (message.charAt(0) != prefix) return;
      ci.cancel();
      MoluchClient.get().commandManager().handleMessage(message);
   }

   @Inject(method = "extractRenderState", at = @At("TAIL"))
   private void renderSuggestions(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      boxCount = 0;
      if (UnHookModule.unhooked) {
         suggestions = Collections.emptyList();
         return;
      }
      String text = input.getValue();
      char prefix = MoluchClient.get().commandManager().getPrefix();
      if (text.isEmpty() || text.charAt(0) != prefix) {
         suggestions = Collections.emptyList();
         return;
      }
      suggestions = MoluchClient.get().commandManager().getSuggestions(text);
      if (suggestions.isEmpty()) return;

      if (selected >= suggestions.size()) selected = 0;
      Font tr = Minecraft.getInstance().font;
      int count = Math.min(suggestions.size(), 10);
      int width = 0;
      for (int i = 0; i < count; i++) {
         width = Math.max(width, tr.width(suggestions.get(i)));
      }
      width += 6;
      int boxH = count * LINE_H;
      int x = input.getX() - 2;
      int y = input.getY() - boxH - 1;
      boxX = x;
      boxY = y;
      boxW = width;
      boxCount = count;

      context.fill(x, y, x + width, y + boxH, 0xE6000000);
      context.fill(x, y, x + width, y + 1, 0x40FFFFFF);
      for (int i = 0; i < count; i++) {
         int ly = y + i * LINE_H;
         boolean sel = i == selected;
         if (sel) context.fill(x, ly, x + width, ly + LINE_H, 0x55FFFFFF);
         context.text(tr, suggestions.get(i), x + 3, ly + 2,
                 sel ? 0xFFFFFF55 : 0xFFBBBBBB, false);
      }
   }

   @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
   private void keyPressed(KeyEvent input, CallbackInfoReturnable<Boolean> cir) {
      if (UnHookModule.unhooked || suggestions.isEmpty()) return;
      int n = suggestions.size();
      switch (input.input()) {
         case InputConstants.KEY_TAB -> {
            apply(suggestions.get(Math.min(selected, n - 1)));
            cir.setReturnValue(true);
         }
         case InputConstants.KEY_UP -> {
            selected = (selected - 1 + n) % n;
            cir.setReturnValue(true);
         }
         case InputConstants.KEY_DOWN -> {
            selected = (selected + 1) % n;
            cir.setReturnValue(true);
         }
         default -> {}
      }
   }

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
   private void mouseClicked(MouseButtonEvent click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
      if (UnHookModule.unhooked) return;
      int button = MouseButtonConverter.fromSdl(click.button());
      double mouseX = click.x();
      double mouseY = click.y();
      if (suggestions.isEmpty() || boxCount == 0 || button != 0) return;
      if (mouseX >= boxX && mouseX <= boxX + boxW
              && mouseY >= boxY && mouseY <= boxY + boxCount * LINE_H) {
         int idx = (int) ((mouseY - boxY) / LINE_H);
         if (idx >= 0 && idx < boxCount && idx < suggestions.size()) {
            apply(suggestions.get(idx));
            cir.setReturnValue(true);
         }
      }
   }

   @Unique
   private void apply(String suggestion) {
      input.setValue(suggestion);
      input.moveCursorToEnd(false);
      selected = 0;
   }
}