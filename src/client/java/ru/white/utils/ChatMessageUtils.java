package ru.white.utils;

import ru.white.MoluchClient;
import ru.white.utils.math.ColorUtils;

import java.awt.Color;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;

@Environment(EnvType.CLIENT)
public final class ChatMessageUtils implements MinecraftAccessor {

   private static String lastMessage = "";
   private static long lastMessageTime = 0L;

   public static void addChatMessage(String var0) {
      long now = System.currentTimeMillis();
      if (var0 != null && var0.equals(lastMessage) && now - lastMessageTime < 3000L) {
         return;
      }
      lastMessage = var0;
      lastMessageTime = now;

      Minecraft var1 = Minecraft.getInstance();
      if (var1.gui != null && var1.gui.hud.getChat() != null) {
         MutableComponent var2 = Component.literal("")
                 .append(gradientText("SkuikDLC", new Color(ColorUtils.fade(90)), new Color(ColorUtils.fade(180))))
                 .append(Component.literal(" » ").withStyle(ChatFormatting.GRAY))
                 .append(Component.literal(var0).withStyle(ChatFormatting.WHITE));
         var1.gui.hud.getChat().addClientSystemMessage(var2);
      }
   }

   public static void addChatMessageDev(String var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.gui != null && var1.gui.hud.getChat() != null) {
         MutableComponent var2 = Component.literal("")
                 .append(gradientText("SkuikDLC [Dev]", new Color(ColorUtils.fade(90)), new Color(ColorUtils.fade(180))))
                 .append(Component.literal(" » ").withStyle(ChatFormatting.GRAY))
                 .append(Component.literal(var0).withStyle(ChatFormatting.WHITE));
         var1.gui.hud.getChat().addClientSystemMessage(var2);
      }
   }

   public static Component gradientText(String var0, Color var1, Color var2) {
      MutableComponent var3 = Component.empty();
      int var4 = var0.length();

      for (int var5 = 0; var5 < var4; var5++) {
         float var6 = (float)var5 / (float)(var4 - 1);
         int var7 = (int)((float)var1.getRed() * (1.0F - var6) + (float)var2.getRed() * var6);
         int var8 = (int)((float)var1.getGreen() * (1.0F - var6) + (float)var2.getGreen() * var6);
         int var9 = (int)((float)var1.getBlue() * (1.0F - var6) + (float)var2.getBlue() * var6);
         TextColor var10 = TextColor.fromRgb(var7 << 16 | var8 << 8 | var9);
         MutableComponent var11 = Component.literal(String.valueOf(var0.charAt(var5))).copy().withStyle(var1x -> var1x.withColor(var10));
         var3 = var3.copy().append(var11);
      }

      return var3;
   }

   public static Component solidText(String var0, int var1) {
      TextColor var2 = TextColor.fromRgb(var1);
      return Component.literal(var0).withStyle(var1x -> var1x.withColor(var2));
   }

   private ChatMessageUtils() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}