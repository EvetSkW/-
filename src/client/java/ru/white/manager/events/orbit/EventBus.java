package ru.white.manager.events.orbit;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.Cancellable;
import ru.white.manager.events.orbit.listeners.LambdaListener;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public interface EventBus {
   void registerLambdaFactory(String var1, EventSubscriber.MoluchClient var2);

   boolean isListening(Class<?> var1);

   <T> T post(T var1);

   <T extends Cancellable> T post(T var1);

   void subscribe(Object var1);

   void subscribe(Class<?> var1);

   void subscribe(LambdaListener var1);

   void unsubscribe(Object var1);

   void unsubscribe(Class<?> var1);

   void unsubscribe(LambdaListener var1);
}

