package ru.white.rpc;

import com.sun.jna.Callback;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public interface DiscordStringCallback2 extends Callback {
   void apply(String var1);
}
