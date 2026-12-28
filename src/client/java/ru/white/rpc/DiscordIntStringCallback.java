package ru.white.rpc;

import com.sun.jna.Callback;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public interface DiscordIntStringCallback extends Callback {
   void apply(int var1, String var2);
}
