package ru.white.command.impl;

import ru.white.command.AbstractCommand;
import ru.white.module.impl.render.KineticLyrics;
import ru.white.utils.ChatMessageUtils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class LyricsCommand extends AbstractCommand {
   public LyricsCommand() {
      super("lyrics", ".lyrics <название> - <артист>", "Загрузить текст трека для Kinetic Lyrics");
   }

   @Override
   public void execute(String[] var1) {
      KineticLyrics var2 = KineticLyrics.get();
      if (var2 != null) {
         if (var1.length == 0) {
            var2.resetManual();
            ChatMessageUtils.addChatMessage("§7Kinetic Lyrics: ручной трек сброшен");
         } else {
            String var3 = String.join(" ", var1);
            String var4 = var3;
            String var5 = "";
            int var6 = var3.indexOf(" - ");
            if (var6 >= 0) {
               var4 = var3.substring(0, var6);
               var5 = var3.substring(var6 + 3);
            }

            var4 = var4.trim();
            var5 = var5.trim();
            if (var4.isEmpty()) {
               ChatMessageUtils.addChatMessage("§cУкажи название: §f.lyrics Название - Артист");
            } else {
               var2.setEnabled(true);
               var2.playManualTrack(var4, var5);
               ChatMessageUtils.addChatMessage(
                  "§7Kinetic Lyrics: §f" + var4 + (var5.isEmpty() ? "" : " §8-§f " + var5) + "§7, текст загружается из lrclib.net"
               );
            }
         }
      }
   }
}
