package ru.white.mixin;

import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.module.impl.utils.UnHookModule;

@Mixin(ChatComponent.class)
public class ChatHudMixin {

    @Inject(method = "logChatMessage", at = @At("HEAD"), cancellable = true)
    private void white$skipClientLog(GuiMessage message, CallbackInfo ci) {
        if (message == null || message.content() == null) {
            return;
        }

        String text = message.content().getString();

        // 1. Уведомления клиента не пишем в лог
        if (text.contains("SkuikDLC") || text.contains("UnHook")) {
            ci.cancel();
            return;
        }

        // 2. Код восстановления не должен попасть в лог никогда
        String code = UnHookModule.getCode();
        if (code != null && !code.isEmpty() && text.contains(code)) {
            ci.cancel();
        }
    }
}