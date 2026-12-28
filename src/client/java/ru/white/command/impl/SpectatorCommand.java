package ru.white.command.impl;

import ru.white.MoluchClient;
import ru.white.command.AbstractCommand;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.CameraTarget;
import ru.white.utils.ChatMessageUtils;
import ru.white.utils.MinecraftAccessor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.Entity;

@Environment(EnvType.CLIENT)
public class SpectatorCommand extends AbstractCommand implements MinecraftAccessor {
   private static final List<String> ACTIONS = List.of("off", "next", "prev", "info");
   private static final int CHECK_RADIUS = 2;
   private boolean lastTerrainOk = true;

   public SpectatorCommand() {
      super("spec", ".spec [ник|id|off|next|prev|info]", "Вселиться в сущность (только клиент)");
      MoluchClient.eventHandler().subscribe(this);
   }

   @Override
   public void execute(String[] var1) {
      if (mc.player != null && mc.world != null) {
         if (var1.length != 0) {
            String var6 = var1[0].toLowerCase(Locale.ROOT);
            switch (var6) {
               case "off":
               case "stop":
               case "exit":
                  if (!CameraTarget.isActive()) {
                     ChatMessageUtils.addChatMessage("§7Ты никого не спектуешь");
                     return;
                  }

                  this.stop();
                  break;
               case "next":
                  this.cycle(1);
                  break;
               case "prev":
                  this.cycle(-1);
                  break;
               case "info":
                  this.info();
                  break;
               default:
                  Entity var5 = this.find(var1[0]);
                  if (var5 == null) {
                     ChatMessageUtils.addChatMessage("§cНе найдено: §r" + var1[0]);
                     return;
                  }

                  this.attach(var5);
            }
         } else if (CameraTarget.isActive()) {
            this.stop();
         } else {
            Entity var2 = mc.targetedEntity;
            if (var2 != null && var2 != mc.player) {
               this.attach(var2);
            } else {
               ChatMessageUtils.addChatMessage("§7Наведись на сущность или укажи ник: §f.spec <ник>");
            }
         }
      }
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (CameraTarget.validate()) {
         ChatMessageUtils.addChatMessage("§7Цель пропала — камера вернулась");
         this.lastTerrainOk = true;
      } else if (CameraTarget.isActive()) {
         boolean var2 = CameraTarget.isTerrainLoaded(CameraTarget.getTarget());
         if (var2 != this.lastTerrainOk) {
            ChatMessageUtils.addChatMessage(
               var2 ? "§aТерра вокруг цели прогрузилась" : "§eТерра вокруг цели не прогружена — сервер не шлёт эти чанки"
            );
            this.lastTerrainOk = var2;
         }
      }
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      CameraTarget.reset();
      this.lastTerrainOk = true;
   }

   @Override
   public List<String> getSuggestions(String var1) {
      String var2 = var1.toLowerCase(Locale.ROOT);
       Stream<String> var3 = mc.world == null
          ? Stream.empty()
          : mc.world.getPlayers().stream().filter(var0 -> var0 != mc.player).map(var0 -> var0.getName().getString());
       return Stream.concat(var3, ACTIONS.stream()).filter(var1x -> var1x.toLowerCase(Locale.ROOT).startsWith(var2)).distinct().collect(Collectors.toList());
   }

   private void attach(Entity var1) {
      if (var1 == mc.player) {
         ChatMessageUtils.addChatMessage("§7В себя вселяться незачем");
      } else if (!CameraTarget.start(var1)) {
         ChatMessageUtils.addChatMessage("§cНе получилось вселиться");
      } else {
         this.lastTerrainOk = CameraTarget.isTerrainLoaded(var1);
         ChatMessageUtils.addChatMessage(
            "§7Вселился в §f"
               + var1.getName().getString()
               + " §8["
               + var1.getId()
               + "]§7, §f"
               + (int)Math.sqrt(mc.player.squaredDistanceTo(var1))
               + "§7 блоков §8| §7терра: "
               + this.terrainStatus(var1)
         );
         if (!this.lastTerrainOk) {
            ChatMessageUtils.addChatMessage("§7Сервер не шлёт чанки в той точке — подгрузить их с клиента нельзя");
         }
      }
   }

   private String terrainStatus(Entity var1) {
      int var2 = CameraTarget.chunksInSquare(2);
      int var3 = CameraTarget.loadedChunksAround(var1, 2);
      String var4 = var3 == var2 ? "§a" : (var3 == 0 ? "§c" : "§e");
      return var4 + var3 + "§7/§f" + var2 + " §7чанков";
   }

   private void info() {
      Entity var1 = CameraTarget.getTarget();
      if (var1 == null) {
         ChatMessageUtils.addChatMessage("§7Ты никого не спектуешь");
      } else {
         ChatMessageUtils.addChatMessage("§7Цель: §f" + var1.getName().getString() + " §8[" + var1.getId() + "]");
         ChatMessageUtils.addChatMessage(
            "§7Дистанция: §f" + (int)Math.sqrt(mc.player.squaredDistanceTo(var1)) + " §8| §7терра: " + this.terrainStatus(var1)
         );
         ChatMessageUtils.addChatMessage(
            "§7Всего чанков у клиента: §f" + mc.world.getChunkManager().getLoadedChunkCount() + " §8| §7прорисовка: §f" + (int)mc.worldRenderer.getViewDistance()
         );
      }
   }

   private void stop() {
      Entity var1 = CameraTarget.getTarget();
      CameraTarget.stop();
      ChatMessageUtils.addChatMessage("§7Камера вернулась" + (var1 != null ? " от §f" + var1.getName().getString() : ""));
   }

   private Entity find(String var1) {
      String var2 = var1.toLowerCase(Locale.ROOT);

      for (AbstractClientPlayerEntity var4 : mc.world.getPlayers()) {
         if (var4 != mc.player && var4.getName().getString().equalsIgnoreCase(var1)) {
            return var4;
         }
      }

      for (AbstractClientPlayerEntity var9 : mc.world.getPlayers()) {
         if (var9 != mc.player && var9.getName().getString().toLowerCase(Locale.ROOT).startsWith(var2)) {
            return var9;
         }
      }

      try {
         Entity var7 = mc.world.getEntityById(Integer.parseInt(var1));
         if (var7 != null && var7 != mc.player) {
            return var7;
         }
      } catch (NumberFormatException var5) {
      }

      for (Entity var10 : mc.world.getEntities()) {
         if (var10 != mc.player && var10.getName().getString().toLowerCase(Locale.ROOT).startsWith(var2)) {
            return var10;
         }
      }

      return null;
   }

   private void cycle(int var1) {
      ArrayList var2 = new ArrayList(
         mc.world
            .getPlayers()
            .stream()
            .filter(var0 -> var0 != mc.player)
            .sorted(Comparator.comparingDouble(var0 -> var0.squaredDistanceTo(mc.player)))
            .collect(Collectors.toList())
      );
      if (var2.isEmpty()) {
         ChatMessageUtils.addChatMessage("§7Рядом никого нет");
      } else {
         int var3 = var2.indexOf(CameraTarget.getTarget());
         int var4 = var3 < 0 ? (var1 > 0 ? 0 : var2.size() - 1) : Math.floorMod(var3 + var1, var2.size());
         this.attach((Entity)var2.get(var4));
      }
   }
}

