package ru.white.command.impl;

import ru.white.command.AbstractCommand;
import ru.white.module.impl.render.BlockEspModule;
import ru.white.utils.ChatMessageUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

@Environment(EnvType.CLIENT)
public class BlockEspCommand extends AbstractCommand {
   public BlockEspCommand() {
      super("blockesp", ".blockesp <add|remove|list|clear> [блок]", "Управление Block ESP");
   }

   @Override
   public void execute(String[] var1) {
      if (var1.length < 1) {
         this.showHelp();
      } else {
         BlockEspModule var2 = BlockEspModule.getInstance();
         if (var2 == null) {
            ChatMessageUtils.addChatMessage("§cBlock ESP модуль не найден");
         } else {
            String var3 = var1[0].toLowerCase();
            switch (var3) {
               case "add":
                  if (var1.length < 2) {
                     ChatMessageUtils.addChatMessage("§7Использование: .blockesp add §f<блок>");
                     return;
                  }

                  Block var8 = this.findBlock(var1[1]);
                  if (var8 == null) {
                     ChatMessageUtils.addChatMessage("§cБлок §f" + var1[1] + "§c не найден");
                     return;
                  }

                  if (var2.addBlock(var8)) {
                     var2.rescan();
                     ChatMessageUtils.addChatMessage("§a" + var1[1] + "§r добавлен в Block ESP");
                  } else {
                     ChatMessageUtils.addChatMessage("§7" + var1[1] + " уже добавлен");
                  }
                  break;
               case "remove":
                  if (var1.length < 2) {
                     ChatMessageUtils.addChatMessage("§7Использование: .blockesp remove §f<блок>");
                     return;
                  }

                  Block var7 = this.findBlock(var1[1]);
                  if (var7 == null) {
                     ChatMessageUtils.addChatMessage("§cБлок §f" + var1[1] + "§c не найден");
                     return;
                  }

                  if (var2.removeBlock(var7)) {
                     ChatMessageUtils.addChatMessage("§c" + var1[1] + "§r удалён из Block ESP");
                  } else {
                     ChatMessageUtils.addChatMessage("§7" + var1[1] + " не был добавлен");
                  }
                  break;
               case "list":
                  if (var2.getTargetBlocks().isEmpty()) {
                     ChatMessageUtils.addChatMessage("§7Список блоков пуст");
                  } else {
                     String var6 = var2.getTargetBlocks()
                        .stream()
                        .map(var0 -> BuiltInRegistries.BLOCK.getKey(var0).getPath())
                        .collect(Collectors.joining("§7, §a"));
                     ChatMessageUtils.addChatMessage("§7Блоки §8[" + var2.getTargetBlocks().size() + "§8]§r: §a" + var6);
                  }
                  break;
               case "clear":
                  int var5 = var2.clearBlocks();
                  ChatMessageUtils.addChatMessage("§7Удалено §f" + var5 + "§7 блоков из Block ESP");
                  break;
               default:
                  this.showHelp();
            }
         }
      }
   }

   private Block findBlock(String var1) {
      String var2 = var1.toLowerCase();
      Identifier var3 = Identifier.tryParse(var2.contains(":") ? var2 : "minecraft:" + var2);
      if (var3 != null && BuiltInRegistries.BLOCK.containsKey(var3)) {
         Block var4 = (Block)BuiltInRegistries.BLOCK.getValue(var3);
         return var4 == Blocks.AIR && !var2.equals("air") && !var2.equals("minecraft:air") ? null : var4;
      } else {
         return null;
      }
   }

   @Override
   public List<String> getSuggestions(String var1) {
      String[] var2 = var1.split(" ", 2);
      String var3 = var2[0].toLowerCase();
      if (var2.length <= 1) {
         return List.of("add", "remove", "list", "clear").stream().filter(var1x -> var1x.startsWith(var3)).collect(Collectors.toList());
      } else if (!var3.equals("add") && !var3.equals("remove")) {
         return List.of();
      } else {
         String var4 = var2[1].toLowerCase();
         ArrayList var5 = new ArrayList();

         for (Identifier var7 : BuiltInRegistries.BLOCK.keySet()) {
            String var8 = var7.getPath();
            if (var8.startsWith(var4)) {
               var5.add(var3 + " " + var8);
               if (var5.size() >= 30) {
                  break;
               }
            }
         }

         return var5;
      }
   }

   private void showHelp() {
      ChatMessageUtils.addChatMessage("§7.blockesp add/remove §f<блок> §8| §7.blockesp list §8| §7.blockesp clear");
   }
}
