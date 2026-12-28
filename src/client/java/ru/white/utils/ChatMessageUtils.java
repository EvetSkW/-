package ru.white.utils;

import ru.white.MoluchClient;
import ru.white.utils.math.ColorUtils;

import java.awt.Color;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import net.minecraft.util.Formatting;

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

      MinecraftClient var1 = MinecraftClient.getInstance();
      if (var1.inGameHud != null && var1.inGameHud.getChatHud() != null) {
         MutableText var2 = Text.literal("")
                 .append(gradientText("SkuikDLC", new Color(ColorUtils.fade(90)), new Color(ColorUtils.fade(180))))
                 .append(Text.literal(" » ").formatted(Formatting.GRAY))
                 .append(Text.literal(var0).formatted(Formatting.WHITE));
         var1.inGameHud.getChatHud().addMessage(var2);
      }
   }

   public static void addChatMessageDev(String var0) {
      MinecraftClient var1 = MinecraftClient.getInstance();
      if (var1.inGameHud != null && var1.inGameHud.getChatHud() != null) {
         MutableText var2 = Text.literal("")
                 .append(gradientText("SkuikDLC [Dev]", new Color(ColorUtils.fade(90)), new Color(ColorUtils.fade(180))))
                 .append(Text.literal(" » ").formatted(Formatting.GRAY))
                 .append(Text.literal(var0).formatted(Formatting.WHITE));
         var1.inGameHud.getChatHud().addMessage(var2);
      }
   }

   public static Text gradientText(String var0, Color var1, Color var2) {
      MutableText var3 = Text.empty();
      int var4 = var0.length();

      for (int var5 = 0; var5 < var4; var5++) {
         float var6 = (float)var5 / (float)(var4 - 1);
         int var7 = (int)((float)var1.getRed() * (1.0F - var6) + (float)var2.getRed() * var6);
         int var8 = (int)((float)var1.getGreen() * (1.0F - var6) + (float)var2.getGreen() * var6);
         int var9 = (int)((float)var1.getBlue() * (1.0F - var6) + (float)var2.getBlue() * var6);
         TextColor var10 = TextColor.fromRgb(var7 << 16 | var8 << 8 | var9);
         MutableText var11 = Text.literal(String.valueOf(var0.charAt(var5))).copy().styled(var1x -> var1x.withColor(var10));
         var3 = var3.copy().append(var11);
      }

      return var3;
   }

   public static Text solidText(String var0, int var1) {
      TextColor var2 = TextColor.fromRgb(var1);
      return Text.literal(var0).styled(var1x -> var1x.withColor(var2));
   }

   private ChatMessageUtils() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}