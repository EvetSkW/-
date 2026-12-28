package ru.white.command.impl;

import ru.white.command.AbstractCommand;
import ru.white.utils.ChatMessageUtils;
import ru.white.utils.NeuroAimModel;
import ru.white.utils.NeuroAimModelManager;

import java.util.List;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class NeuroAimCommand extends AbstractCommand {
   private static final List<String> SUBCOMMANDS = List.of("create", "select", "train", "stop", "list", "delete", "info");

   public NeuroAimCommand() {
      super("neuro", ".neuro <create|select|train|stop|list|delete|info> [имя]", "Нейро-ротация: модели и тренировка");
   }

   @Override
   public void execute(String[] var1) {
      if (var1.length == 0) {
         this.help();
      } else {
         NeuroAimModelManager var2 = NeuroAimModelManager.get();
         String var3 = var1[0].toLowerCase();
         switch (var3) {
            case "create":
               if (var1.length < 2) {
                  ChatMessageUtils.addChatMessage("§7Использование: §f.neuro create <имя>");
                  return;
               }

               if (var2.create(var1[1])) {
                  ChatMessageUtils.addChatMessage("§a[Neuro] §7Модель §f" + var1[1] + "§7 создана и выбрана");
               } else {
                  ChatMessageUtils.addChatMessage("§cМодель §f" + var1[1] + "§c уже существует");
               }
               break;
            case "select":
               if (var1.length < 2) {
                  ChatMessageUtils.addChatMessage("§7Использование: §f.neuro select <имя>");
                  return;
               }

               if (var2.select(var1[1])) {
                  ChatMessageUtils.addChatMessage("§a[Neuro] §7Выбрана модель §f" + var1[1]);
               } else {
                  ChatMessageUtils.addChatMessage("§cМодель §f" + var1[1] + "§c не найдена");
               }
               break;
            case "train":
               var2.startTrain();
               break;
            case "stop":
               var2.stopTrain();
               break;
            case "delete":
               if (var1.length < 2) {
                  ChatMessageUtils.addChatMessage("§7Использование: §f.neuro delete <имя>");
                  return;
               }

               if (var2.delete(var1[1])) {
                  ChatMessageUtils.addChatMessage("§c[Neuro] §7Модель §f" + var1[1] + "§7 удалена");
               } else {
                  ChatMessageUtils.addChatMessage("§cМодель §f" + var1[1] + "§c не найдена");
               }
               break;
            case "list":
               if (var2.all().isEmpty()) {
                  ChatMessageUtils.addChatMessage("§7Моделей нет. §f.neuro create <имя>");
                  return;
               }

               String var6 = var2.all()
                  .stream()
                  .map(var1x -> (var1x == var2.getCurrent() ? "§a" : "§f") + var1x.name + "§7(" + var1x.samples + ")")
                  .collect(Collectors.joining("§7, "));
               ChatMessageUtils.addChatMessage("§7Модели: " + var6);
               break;
            case "info":
               NeuroAimModel var5 = var2.getCurrent();
               if (var5 == null) {
                  ChatMessageUtils.addChatMessage("§7Модель не выбрана");
                  return;
               }

               ChatMessageUtils.addChatMessage(
                  String.format(
                     "§a[Neuro] §f%s§7 — образцов: §f%d§7, ошибка: §f%s§7, запись: §f%s",
                     var5.name,
                     var5.samples,
                     var5.loss < 0.0 ? "—" : String.format("%.4f", var5.loss),
                     var2.getRecordingDuration()
                  )
               );
               break;
            default:
               this.help();
         }
      }
   }

   @Override
   public List<String> getSuggestions(String var1) {
      String[] var2 = var1.split(" ", -1);
      String var3 = var2[0].toLowerCase();
      if (var2.length == 1) {
         return SUBCOMMANDS.stream().filter(var1x -> var1x.startsWith(var3)).toList();
      } else if (!var3.equals("select") && !var3.equals("delete")) {
         return List.of();
      } else {
         String var4 = var2[1].toLowerCase();
         return NeuroAimModelManager.get()
            .all()
            .stream()
            .map(var0 -> var0.name)
            .filter(var1x -> var1x.toLowerCase().startsWith(var4))
            .map(var1x -> var3 + " " + var1x)
            .toList();
      }
   }

   private void help() {
      ChatMessageUtils.addChatMessage(
         "§7.neuro §fcreate §7<имя> §8| §fselect §7<имя> §8| §ftrain §8| §fstop §8| §flist §8| §finfo §8| §fdelete §7<имя>"
      );
      ChatMessageUtils.addChatMessage(
         "§8Тренировка: §7.neuro create my §8→ §7.neuro train §8→ води прицелом за дамми §8→ §7.neuro stop"
      );
   }
}
