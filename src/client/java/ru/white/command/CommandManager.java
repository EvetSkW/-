package ru.white.command;

import ru.white.command.impl.AutoDanjCommand;
import ru.white.command.impl.BindCommand;
import ru.white.command.impl.BlockEspCommand;
import ru.white.command.impl.ClanCommand;
import ru.white.command.impl.ConfigCommand;
import ru.white.command.impl.FriendCommand;
import ru.white.command.impl.GpsCommand;
import ru.white.command.impl.LyricsCommand;
import ru.white.command.impl.MacroCommand;
import ru.white.command.impl.NeuroAimCommand;
import ru.white.command.impl.PartyCommand;
import ru.white.command.impl.PrefixCommand;
import ru.white.command.impl.SpectatorCommand;
import ru.white.command.impl.WardenCommand;
import ru.white.command.impl.WaypointCommand;
import ru.white.utils.ChatMessageUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class CommandManager {
   private char prefix = '.';
   private final Map<String, AbstractCommand> commands = new LinkedHashMap<>();

   public void init() {
      this.register(new ConfigCommand());
      this.register(new FriendCommand());
      this.register(new PrefixCommand());
      this.register(new BlockEspCommand());
      this.register(new BindCommand());
      this.register(new GpsCommand());
      this.register(new WaypointCommand());
      this.register(new SpectatorCommand());
      this.register(new ClanCommand());
      this.register(new NeuroAimCommand());
      this.register(new PartyCommand());
      this.register(new MacroCommand());
      this.register(new WardenCommand());
      this.register(new AutoDanjCommand());
      this.register(new LyricsCommand());
   }

   public void register(AbstractCommand var1) {
      this.commands.put(var1.getName().toLowerCase(), var1);
   }

   public AbstractCommand getCommand(String var1) {
      return this.commands.get(var1.toLowerCase());
   }

   public char getPrefix() {
      return this.prefix;
   }

   public void setPrefix(char var1) {
      this.prefix = var1;
   }

   public boolean handleMessage(String var1) {
      if (!var1.isEmpty() && var1.charAt(0) == this.prefix) {
         String[] var2 = var1.substring(1).trim().split("\\s+");
         if (var2.length != 0 && !var2[0].isEmpty()) {
            String var3 = var2[0].toLowerCase();
            if (var3.equals("help")) {
               this.showHelp(Arrays.copyOfRange(var2, 1, var2.length));
               return true;
            } else {
               AbstractCommand var4 = this.commands.get(var3);
               if (var4 == null) {
                  ChatMessageUtils.addChatMessage("§cНеизвестная команда: §r" + var3);
                  this.showAll();
                  return true;
               } else {
                  var4.execute(Arrays.copyOfRange(var2, 1, var2.length));
                  return true;
               }
            }
         } else {
            this.showAll();
            return true;
         }
      } else {
         return false;
      }
   }

   public List<String> getSuggestions(String var1) {
      if (!var1.isEmpty() && var1.charAt(0) == this.prefix) {
         String var2 = var1.substring(1);
         if (var2.contains(" ")) {
            String[] var7 = var2.split(" ", 2);
            String var8 = var7[0].toLowerCase();
            String var9 = var7.length > 1 ? var7[1] : "";
            if (var8.equals("help")) {
               String var10 = var9.toLowerCase();
               return this.commands.keySet().stream().filter(var1x -> var1x.startsWith(var10)).map(var0 -> "help " + var0).collect(Collectors.toList());
            } else {
               AbstractCommand var6 = this.commands.get(var8);
               return var6 == null
                  ? Collections.emptyList()
                  : var6.getSuggestions(var9)
                     .stream()
                     .filter(var0 -> !var0.isBlank())
                     .map(var2x -> this.prefix + var8 + " " + var2x)
                     .collect(Collectors.toList());
            }
         } else {
            ArrayList var3 = new ArrayList(
               this.commands
                  .entrySet()
                  .stream()
                  .filter(var1x -> var1x.getKey().startsWith(var2.toLowerCase()))
                  .map(var1x -> this.prefix + var1x.getKey())
                  .collect(Collectors.toList())
            );
            if (".help".startsWith(var1.toLowerCase()) || var2.isEmpty()) {
               var3.add(this.prefix + "help");
            }

            AbstractCommand var4 = this.commands.get(var2.toLowerCase());
            if (var4 != null) {
               String var5 = var2.toLowerCase();
               var4.getSuggestions("")
                  .stream()
                  .filter(var0 -> !var0.isBlank())
                  .map(var2x -> this.prefix + var5 + " " + var2x)
                  .filter(var1x -> !var3.contains(var1x))
                  .forEach(var3::add);
            }

            return var3;
         }
      } else {
         return Collections.emptyList();
      }
   }

   private void showAll() {
      ChatMessageUtils.addChatMessage("§7Подсказка: §fвсе команды начинаются с §a" + this.prefix);
      ChatMessageUtils.addChatMessage("§7Напиши §a" + this.prefix + "help <команда>§7, чтобы узнать подробности");

      for (AbstractCommand var2 : this.commands.values()) {
         ChatMessageUtils.addChatMessage("§a" + var2.getUsage() + " §8- §7" + var2.getDescription());
      }
   }

   private void showHelp(String[] var1) {
      if (var1.length != 0 && !var1[0].isBlank()) {
         AbstractCommand var2 = this.commands.get(var1[0].toLowerCase());
         if (var2 == null) {
            ChatMessageUtils.addChatMessage("§cКоманда не найдена: §f" + var1[0]);
            ChatMessageUtils.addChatMessage("§7Используй §a" + this.prefix + "§7, чтобы увидеть список команд");
         } else {
            ChatMessageUtils.addChatMessage("§a" + var2.getUsage());
            ChatMessageUtils.addChatMessage("§7" + var2.getDescription());
         }
      } else {
         this.showAll();
      }
   }
}
