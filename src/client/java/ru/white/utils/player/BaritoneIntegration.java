package ru.white.utils.player;

import ru.white.MoluchClient;
import ru.white.utils.DebugLog;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;

@Environment(EnvType.CLIENT)
public final class BaritoneIntegration {
   private static final String API = String.join(".", "baritone", "api");
   private static final BaritoneIntegration.MoluchClient CONFIG = new BaritoneIntegration.MoluchClient();
   private static boolean attempted;
   private static boolean connected;
   private static Object settings;
   private static Object customGoalProcess;
   private static Object pathingBehavior;
   private static Method setGoalAndPath;
   private static Method cancelEverything;
   private static Method isPathing;
   private static Constructor<?> goalBlock;

   private BaritoneIntegration() {
   }

   public static BaritoneIntegration.MoluchClient config() {
      return CONFIG;
   }

   public static boolean isConnected() {
      return connected;
   }

   public static synchronized void init() {
      if (!attempted) {
         attempted = true;

         try {
            ClassLoader var0 = ru.white.utils.player.BaritoneIntegration.MoluchClient.class.getClassLoader();
            Class var1 = Class.forName(API + ".BaritoneAPI", true, var0);
            Class var2 = Class.forName(API + ".IBaritoneProvider", true, var0);
            Class var3 = Class.forName(API + ".IBaritone", true, var0);
            Class var4 = Class.forName(API + ".pathing.goals.Goal", true, var0);
            Class var5 = Class.forName(API + ".pathing.goals.GoalBlock", true, var0);
            Class var6 = Class.forName(API + ".process.ICustomGoalProcess", true, var0);
            Class var7 = Class.forName(API + ".behavior.IPathingBehavior", true, var0);
            settings = var1.getMethod("getSettings").invoke(null);
            Object var8 = var1.getMethod("getProvider").invoke(null);
            Object var9 = var2.getMethod("getPrimaryBaritone").invoke(var8);
            customGoalProcess = var3.getMethod("getCustomGoalProcess").invoke(var9);
            pathingBehavior = var3.getMethod("getPathingBehavior").invoke(var9);
            setGoalAndPath = var6.getMethod("setGoalAndPath", var4);
            goalBlock = var5.getConstructor(int.class, int.class, int.class);
            cancelEverything = var7.getMethod("cancelEverything");

            try {
               isPathing = var7.getMethod("isPathing");
            } catch (NoSuchMethodException var11) {
               isPathing = var7.getMethod("hasPath");
            }

            connected = true;
            DebugLog.print("Baritone connected");
         } catch (Throwable var12) {
            DebugLog.print("Baritone not found: " + var12);
         }
      }
   }

   public static void setPath(BlockPos var0) {
      if (connected && var0 != null) {
         try {
            syncSettings();
            setGoalAndPath.invoke(customGoalProcess, goalBlock.newInstance(var0.getX(), var0.getY(), var0.getZ()));
         } catch (Throwable var2) {
            DebugLog.error("setPath failed", var2);
         }
      }
   }

   public static void cancel() {
      if (connected) {
         try {
            cancelEverything.invoke(pathingBehavior);
         } catch (Throwable var1) {
         }
      }
   }

   public static boolean hasPath() {
      if (connected && isPathing != null) {
         try {
            return (Boolean)isPathing.invoke(pathingBehavior);
         } catch (Throwable var1) {
            return false;
         }
      } else {
         return false;
      }
   }

   private static void syncSettings() {
      if (connected) {
         try {
            push("avoidance", CONFIG.avoidance);
            push("maxFallHeightNoWater", CONFIG.maxFallHeightNoWater);
            push("blockFreeLook", CONFIG.blockFreeLook);
            push("randomLooking", CONFIG.randomLooking);
            push("randomLooking113", CONFIG.randomLooking113);
            push("allowBreak", CONFIG.allowBreak);
            push("allowPlace", CONFIG.allowPlace);
            push("blocksToAvoid", new ArrayList<>(CONFIG.blocksToAvoid));
         } catch (Throwable var1) {
            DebugLog.error("syncSettings failed", var1);
         }
      }
   }

   private static void push(String var0, Object var1) throws Exception {
      Field var2 = settings.getClass().getField(var0);
      Object var3 = var2.get(settings);
      var3.getClass().getField("value").set(var3, var1);
   }

   @Environment(EnvType.CLIENT)
   public static final class MoluchClient {
      public boolean avoidance;
      public int maxFallHeightNoWater = 3;
      public boolean blockFreeLook = true;
      public double randomLooking = 1.0;
      public double randomLooking113 = 1.0;
      public boolean allowBreak = true;
      public boolean allowPlace;
      public final List<Block> blocksToAvoid = new ArrayList<>();
   }
}