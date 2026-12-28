package ru.white.manager.events.orbit;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class MissingLambdaListenerException extends RuntimeException {
   public MissingLambdaListenerException(Class<?> var1) {
      super("No registered lambda listener for '" + var1.getName() + "'.");
   }
}
