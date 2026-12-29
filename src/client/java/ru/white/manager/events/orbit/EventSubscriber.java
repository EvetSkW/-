package ru.white.manager.events.orbit;

import ru.white.MoluchClient;
import ru.white.manager.events.orbit.listeners.LambdaListener;

import java.lang.invoke.LambdaMetafactory;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.MethodHandles.Lookup;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class EventSubscriber implements LambdaListener {
   private static final EventSubscriber.iiliilliliilliliilliliillilliililliililiililli LOOKUP_FACTORY;
   private static final Map<Method, MethodHandle> methodHandleCache = new ConcurrentHashMap<>();
   private final Class<?> target;
   private final boolean isStatic;
   private final int priority;
   private final Consumer<Object> executor;
   public final Class<?> owner;

   public EventSubscriber(
      EventSubscriber.MoluchClient var1, Class<?> var2, Object var3, Method var4
   ) {
      this.target = var4.getParameters()[0].getType();
      this.isStatic = Modifier.isStatic(var4.getModifiers());
      this.priority = var4.getAnnotation(PriorityAnnotation.class).priority();
      this.owner = var2;

      try {
         this.executor = this.isStatic
            ? (Consumer)staticLambdaFactory(var1, var2, var4).invoke()
            : (Consumer)instanceLambdaFactory(var1, var2, var4).invoke((Object)var3);
      } catch (Throwable var6) {
         throw new RuntimeException(var6);
      }
   }

   private static MethodHandle staticLambdaFactory(
      EventSubscriber.MoluchClient var0, Class<?> var1, Method var2
   ) throws Throwable {
      String var3 = var2.getName();
      Lookup var4 = LOOKUP_FACTORY.of(var0, var1);
      MethodType var5 = MethodType.methodType(void.class, var2.getParameters()[0].getType());
      MethodHandle var6 = var4.findStatic(var1, var3, var5);
      MethodType var7 = MethodType.methodType(Consumer.class);
      return LambdaMetafactory.metafactory(var4, "accept", var7, MethodType.methodType(void.class, Object.class), var6, var5).getTarget();
   }

   private static MethodHandle instanceLambdaFactory(
      EventSubscriber.MoluchClient var0, Class<?> var1, Method var2
   ) throws Throwable {
      MethodHandle var3 = methodHandleCache.get(var2);
      if (var3 != null) {
         return var3;
      } else {
         String var4 = var2.getName();
         Lookup var5 = LOOKUP_FACTORY.of(var0, var1);
         MethodType var6 = MethodType.methodType(void.class, var2.getParameters()[0].getType());
         MethodHandle var7 = var5.findVirtual(var1, var4, var6);
         MethodType var8 = MethodType.methodType(Consumer.class, var1);
         var3 = LambdaMetafactory.metafactory(var5, "accept", var8, MethodType.methodType(void.class, Object.class), var7, var6).getTarget();
         methodHandleCache.put(var2, var3);
         return var3;
      }
   }

   @Override
   public void call(Object var1) {
      this.executor.accept(var1);
   }

   @Override
   public Class<?> getTarget() {
      return this.target;
   }

   @Override
   public int getPriority() {
      return this.priority;
   }

   @Override
   public boolean isStatic() {
      return this.isStatic;
   }

   public static boolean requireLambdaFactoryRegistration() {
      return LOOKUP_FACTORY.requireLambdaFactory;
   }

   static {
      EventSubscriber.iiliilliliilliliilliliillilliililliililiililli var0;
      try {
         try {
            final Method var1 = MethodHandles.class.getDeclaredMethod("privateLookupIn", Class.class, Lookup.class);
            var0 = new EventSubscriber.iiliilliliilliliilliliillilliililliililiililli(true) {
               @Override
               public Lookup of(EventSubscriber.MoluchClient var1x, Class<?> var2) throws ReflectiveOperationException {
                  return var1x.create(var1, var2);
               }
            };
         } catch (NoSuchMethodException var3) {
            final Constructor var2 = Lookup.class.getDeclaredConstructor(Class.class);
            var2.setAccessible(true);
            var0 = new EventSubscriber.iiliilliliilliliilliliillilliililliililiililli(false) {
               @Override
               public Lookup of(EventSubscriber.MoluchClient var1, Class<?> var2x) throws ReflectiveOperationException {
                  return (Lookup)var2.newInstance(var2x);
               }
            };
         }
      } catch (SecurityException | ReflectiveOperationException var4) {
         var0 = new EventSubscriber.iiliilliliilliliilliliillilliililliililiililli(false) {
            @Override
            public Lookup of(EventSubscriber.MoluchClient var1, Class<?> var2) {
               return MethodHandles.publicLookup().in(var2);
            }
         };
      }

      LOOKUP_FACTORY = var0;
   }

   @Environment(EnvType.CLIENT)
   abstract static class iiliilliliilliliilliliillilliililliililiililli {
      public final boolean requireLambdaFactory;

      public iiliilliliilliliilliliillilliililliililiililli(boolean var1) {
         this.requireLambdaFactory = var1;
      }

      public abstract Lookup of(EventSubscriber.MoluchClient var1, Class<?> var2) throws ReflectiveOperationException;
   }

   @Environment(EnvType.CLIENT)
   public interface MoluchClient {
      Lookup create(Method var1, Class<?> var2) throws ReflectiveOperationException;
   }
}

