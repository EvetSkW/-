package ru.white.rpc;

import com.sun.jna.Structure;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class GameStateStructure extends Structure {
   public DiscordIntStringCallback2 disconnected;
   public DiscordUserCallback joinRequest;
   public DiscordStringCallback spectateGame;
   public DiscordUserCallback2 ready;
   public DiscordIntStringCallback errored;
   public DiscordStringCallback2 joinGame;

   protected List<String> getFieldOrder() {
      return Arrays.asList("ready", "disconnected", "errored", "joinGame", "spectateGame", "joinRequest");
   }
}
