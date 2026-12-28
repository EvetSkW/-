package ru.white.manager.events.orbit;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.Cancellable;
import ru.white.manager.events.orbit.listeners.LambdaListener;
import ru.white.utils.render.ArrayListView;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class EventBusImpl implements EventBus {
   private final Map<Object, List<LambdaListener>> listenerCache;
   private final Map<Class<?>, List<LambdaListener>> staticListenerCache;
   private final Map<Class<?>, List<LambdaListener>> listenerMap;
   private final Supplier<List<LambdaListener>> listenerListFactory;
   private final List<ru.white.manager.events.orbit.EventBusImpl.MoluchClient> lambdaFactoryInfos = new CopyOnWriteArrayList<>();

   public EventBusImpl(
      Map<Object, List<LambdaListener>> var1,
      Map<Class<?>, List<LambdaListener>> var2,
      Map<Class<?>, List<LambdaListener>> var3,
      Supplier<List<LambdaListener>> var4
   ) {
      this.listenerCache = var1;
      this.staticListenerCache = var2;
      this.listenerMap = var3;
      this.listenerListFactory = var4;
   }

   public static EventBusImpl threadSafe() {
      return new EventBusImpl(
         Collections.synchronizedMap(new IdentityHashMap<>()), new ConcurrentHashMap<>(), new ConcurrentHashMap<>(), CopyOnWriteArrayList::new
      );
   }

   public static EventBusImpl threadUnsafe() {
      return new EventBusImpl(new IdentityHashMap<>(), new IdentityHashMap<>(), new IdentityHashMap<>(), CopyOnWriteArrayList::new);
   }

   @Override
   public void registerLambdaFactory(String var1, EventSubscriber.MoluchClient var2) {
      this.lambdaFactoryInfos.add(new ru.white.manager.events.orbit.EventBusImpl.MoluchClient(var1, var2));
   }

   @Override
   public boolean isListening(Class<?> var1) {
      List var2 = this.listenerMap.get(var1);
      return var2 != null && !var2.isEmpty();
   }

   public boolean isSubscribed(LambdaListener var1) {
      List var2 = this.listenerMap.get(var1.getTarget());
      return var2 != null && PrioritySorter.contains(var2, var1);
   }

   public boolean isSubscribed(Object var1) {
      return this.listenerCache.containsKey(var1);
   }

   public boolean isSubscribed(Class<?> var1) {
      for (LambdaListener var4 : this.staticListenerCache.get(var1)) {
         if (var4 instanceof EventSubscriber var5) {
            if (var5.owner != var1) {
               break;
            }

            if (!this.isSubscribed(var4)) {
               return true;
            }
         }
      }

      return true;
   }

    public boolean areAnySubscribed(Class<?> var1) {
       List<LambdaListener> var2 = this.staticListenerCache.get(var1);
      if (var2 == null) {
         return false;
      } else {
         for (LambdaListener var4 : var2) {
            if (this.isSubscribed(var4)) {
               return true;
            }
         }

         return false;
      }
   }

   public boolean areAllSubscribed(Class<?> var1) {
       List<LambdaListener> var2 = this.staticListenerCache.get(var1);
       if (var2 == null) {
          return false;
       } else {
          for (LambdaListener var4 : var2) {
             if (!this.isSubscribed(var4)) {
                return false;
             }
          }

          return true;
       }
    }

    @Override
    public <T> T post(T var1) {
       List<LambdaListener> var2 = this.listenerMap.get(var1.getClass());
      if (var2 != null) {
         for (LambdaListener var4 : var2) {
            try {
               var4.call(var1);
            } catch (Exception var6) {
               var6.printStackTrace();
            }
         }
      }

      return (T)var1;
   }

   @Override
   public <T extends Cancellable> T post(T var1) {
       List<LambdaListener> var2 = this.listenerMap.get(var1.getClass());
       if (var2 != null) {
          var1.setCancelled(false);

          for (LambdaListener var4 : var2) {
            try {
               var4.call(var1);
            } catch (Exception var6) {
               var6.printStackTrace();
            }

            if (var1.isCancelled()) {
               break;
            }
         }
      }

      return (T)var1;
   }

   @Override
   public void subscribe(Object var1) {
      if (!this.listenerCache.containsKey(var1)) {
         this.subscribe(this.getInstanceListeners(var1), false);
      }
   }

   @Override
   public void subscribe(Class<?> var1) {
      List var2 = this.getStaticListeners(var1);
      this.subscribe(var2, true);
   }

   @Override
   public void subscribe(LambdaListener var1) {
      this.subscribe(var1, true);
   }

   private void subscribe(List<LambdaListener> var1, boolean var2) {
      for (LambdaListener var4 : var1) {
         this.subscribe(var4, var2);
      }
   }

   private void subscribe(LambdaListener var1, boolean var2) {
      List var3 = this.listenerMap.computeIfAbsent(var1.getTarget(), var1x -> this.listenerListFactory.get());
      if (!var2 || !PrioritySorter.contains(var3, var1)) {
         PrioritySorter.insert(var3, var1);
      }
   }

   @Override
   public void unsubscribe(Object var1) {
      List var2 = this.listenerCache.get(var1);
      if (var2 != null) {
         this.unsubscribe(var2);
         this.listenerCache.remove(var1);
      }
   }

   @Override
   public void unsubscribe(Class<?> var1) {
      List var2 = this.staticListenerCache.get(var1);
      if (var2 != null) {
         this.unsubscribe(var2);
      }
   }

   @Override
   public void unsubscribe(LambdaListener var1) {
      List var2 = this.listenerMap.get(var1.getTarget());
      if (var2 != null) {
         PrioritySorter.remove(var2, var1);
      }
   }

   private void unsubscribe(List<LambdaListener> var1) {
      for (LambdaListener var3 : var1) {
         this.unsubscribe(var3);
      }
   }

   private List<LambdaListener> getStaticListeners(Class<?> var1) {
      return this.staticListenerCache.computeIfAbsent(var1, var1x -> this.getListeners((Class<?>)var1x, null, true));
   }

   private List<LambdaListener> getInstanceListeners(Object var1) {
      return this.listenerCache.computeIfAbsent(var1, var1x -> this.getListeners(var1x.getClass(), var1x, false));
   }

   private List<LambdaListener> getListeners(Class<?> var1, Object var2, boolean var3) {
      ArrayList var4 = new ArrayList();
      this.getListeners(var4, var1, var2, var3);
      return new ArrayListView<>(var4);
   }

   private void getListeners(List<LambdaListener> var1, Class<?> var2, Object var3, boolean var4) {
      while (var2 != null) {
         EventSubscriber.MoluchClient var5 = null;

         for (Method var9 : var2.getDeclaredMethods()) {
            if (this.isValid(var9, var4)) {
               if (EventSubscriber.requireLambdaFactoryRegistration() && var5 == null) {
                  var5 = this.getLambdaFactory(var2);
               }

               var1.add(new EventSubscriber(var5, var2, var3, var9));
            }
         }

         var2 = var2.getSuperclass();
      }
   }

   private boolean isValid(Method var1, boolean var2) {
      if (var2 && !Modifier.isStatic(var1.getModifiers())) {
         return false;
      } else if (!var1.isAnnotationPresent(PriorityAnnotation.class)) {
         return false;
      } else if (var1.getReturnType() != void.class) {
         return false;
      } else {
         return var1.getParameterCount() != 1 ? false : !var1.getParameters()[0].getType().isPrimitive();
      }
   }

   private EventSubscriber.MoluchClient getLambdaFactory(Class<?> var1) {
      for (ru.white.manager.events.orbit.EventBusImpl.MoluchClient var3 : this.lambdaFactoryInfos) {
         if (var1.getName().startsWith(var3.packagePrefix)) {
            return var3.factory;
         }
      }

      throw new MissingLambdaListenerException(var1);
   }

   @Environment(EnvType.CLIENT)
public final class MoluchClient  {
      final String packagePrefix;
      final EventSubscriber.MoluchClient factory;

      MoluchClient(String var1, EventSubscriber.MoluchClient var2) {
         this.packagePrefix = var1;
         this.factory = var2;
      }
   }
}

