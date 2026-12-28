package ru.white.rpc;

import com.sun.jna.Callback;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public interface DiscordUserCallback extends Callback {
   void apply(DiscordUserInfo var1);
}
