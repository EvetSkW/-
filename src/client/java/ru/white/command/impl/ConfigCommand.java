package ru.white.command.impl;

import ru.white.MoluchClient;
import ru.white.command.AbstractCommand;
import ru.white.utils.ChatMessageUtils;

import java.io.IOException;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ConfigCommand extends AbstractCommand {
   private static final List<String> SUBCOMMANDS = List.of("save", "load", "reset", "list", "dir");

   public ConfigCommand() {
      super("cfg", ".cfg <save|load|reset|list|dir> [name]", "Конфиги");
   }

   @Override
   public void execute(String[] var1) {
      if (var1.length == 0) {
         this.showHelp();
      } else {
         String var2 = var1[0].toLowerCase();
         switch (var2) {
            case "save":
               if (var1.length < 2) {
                  ChatMessageUtils.addChatMessage("Использование: .cfg save <название>");
                  return;
               }

               MoluchClient.get().configManager().save(var1[1]);
               ChatMessageUtils.addChatMessage("Конфиг §a" + var1[1] + "§r сохранён");
               break;
            case "load":
               if (var1.length < 2) {
                  ChatMessageUtils.addChatMessage("Использование: .cfg load <название>");
                  return;
               }

               boolean var8 = MoluchClient.get().configManager().load(var1[1]);
               if (var8) {
                  ChatMessageUtils.addChatMessage("Конфиг §a" + var1[1] + "§r загружен");
               } else {
                  ChatMessageUtils.addChatMessage("§cКонфиг §r" + var1[1] + "§c не найден");
               }
               break;
            case "reset":
               MoluchClient.get().configManager().reset();
               ChatMessageUtils.addChatMessage("§aВсе модули, настройки и бинды сброшены §7");
               break;
            case "list":
               List var7 = MoluchClient.get().configManager().listConfigs();
               if (var7.isEmpty()) {
                  ChatMessageUtils.addChatMessage("§7Нет сохранённых конфигов");
               } else {
                  ChatMessageUtils.addChatMessage("§7Конфиги §8[" + var7.size() + "§8]§r: " + String.join("§7, §r", var7));
               }
               break;
            case "dir":
               String var4 = MoluchClient.get().configManager().getConfigDir().toAbsolutePath().toString();

               try {
                  new ProcessBuilder("explorer.exe", var4).start();
               } catch (IOException var6) {
                  ChatMessageUtils.addChatMessage("§cНе удалось открыть папку: " + var4);
               }
               break;
            default:
               this.showHelp();
         }
      }
   }

   @Override
   public List<String> getSuggestions(String var1) {
      String[] var2 = var1.split(" ", -1);
      String var3 = var2[0].toLowerCase();
      if (var2.length == 1) {
         return SUBCOMMANDS.stream().filter(var1x -> var1x.startsWith(var3)).toList();
      } else if (var3.equals("load")) {
         String var4 = var2[1].toLowerCase();
         return MoluchClient.get()
            .configManager()
            .listConfigs()
            .stream()
            .filter(var1x -> var1x.toLowerCase().startsWith(var4))
            .map(var0 -> "load " + var0)
            .toList();
      } else {
         return List.of();
      }
   }

   private void showHelp() {
      ChatMessageUtils.addChatMessage("§7.cfg save <name> §8| §7.cfg load <name> §8| §7.cfg reset §8| §7.cfg list §8| §7.cfg dir");
   }
}

