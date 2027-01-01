package ru.white;

import ru.white.command.CommandManager;
import ru.white.config.ConfigManager;
import ru.white.friend.FriendManager;
import ru.white.inventorypreset.InventoryPresetManager;
import ru.white.lang.LanguageManager;
import ru.white.manager.ChestSortManager;
import ru.white.manager.GuiManager;
import ru.white.manager.events.orbit.EventBusImpl;
import ru.white.manager.rotation.ComponentManager;
import ru.white.module.api.ModuleManager;
import ru.white.module.impl.render.ClickGuiScreen;
import ru.white.module.impl.utils.UnHookModule;
import ru.white.party.PartyManager;
import ru.white.rpc.DiscordRPC;
import ru.white.utils.Initializer;
import ru.white.utils.player.BaritoneIntegration;
import ru.white.utils.render.Render2D;
import ru.white.utils.render.font.FontInitializer;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodHandles.Lookup;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Util;

@Environment(EnvType.CLIENT)
public class MoluchClient implements ClientModInitializer {
   private static final DateTimeFormatter WINDOW_DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
   private static final String[] WINDOW_ANIMATION = new String[]{"|", "/", "-", "\\"};
   private static final LocalDate START_DATE = LocalDate.now();
   public static MoluchClient get;
   private static final EventBusImpl eventHandler = EventBusImpl.threadSafe();
   private ModuleManager moduleManager;
   private Render2D render2D;
   private ClickGuiScreen clickGuiScreen;
   private ComponentManager componentManager;
   private CommandManager commandManager;
   private ConfigManager configManager;
   private FriendManager friendManager;
   private PartyManager partyManager;
   private InventoryPresetManager inventoryPresetManager;
   private ChestSortManager chestSortManager;
   private final DiscordRPC rpc = new DiscordRPC();
   public static String build = "1.8";
   private GuiManager guiManager;

   public static MoluchClient get() {
      return get;
   }

   public static String getWindowTitle() {
      if (UnHookModule.unhooked) {
         return "Minecraft 1.21.11";
      } else {
         String var0 = WINDOW_ANIMATION[(int)(System.currentTimeMillis() / 500L % (long)WINDOW_ANIMATION.length)];
         return "SkuikDLC 1.21.11 | build 1.8 " + var0 + " " + START_DATE.format(WINDOW_DATE);
      }
   }

   public static void updateWindowTitle() {
      MinecraftClient var0 = MinecraftClient.getInstance();
      if (var0.getWindow() != null) {
         var0.getWindow().setTitle(getWindowTitle());
      }
   }

   public void start() {
      eventHandler.registerLambdaFactory("", (var0, var1) -> (Lookup)var0.invoke(null, var1, MethodHandles.lookup()));
      FontInitializer.register();
   }

   public void onInitializeClient() {
      System.out.print("Вход");
      get = this;
      LanguageManager.init();
      this.start();
      BaritoneIntegration.init();
      this.rpc.startRpc();
      this.configManager = new ConfigManager();
      this.configManager.setup();
      this.friendManager = new FriendManager();
      this.friendManager.init();
      this.partyManager = new PartyManager();
      this.partyManager.init();
      this.inventoryPresetManager = new InventoryPresetManager();
      this.inventoryPresetManager.init();
      this.chestSortManager = new ChestSortManager();
      this.chestSortManager.init();
      this.moduleManager = new ModuleManager();
      this.moduleManager.init();
      this.componentManager = new ComponentManager();
      this.componentManager.init();
      this.commandManager = new CommandManager();
      this.commandManager.init();
      this.configManager.init();
      this.guiManager = new GuiManager();
      this.guiManager.init();
      this.render2D = new Render2D();
      this.clickGuiScreen = new ClickGuiScreen();
      ClickGuiScreen.selectedTheme = this.guiManager.getCurrentTheme();
      ClickGuiScreen.preSelectedTheme = this.guiManager.getCurrentTheme();
      this.startTitleAnimationThread();
      //MinecraftClient.getInstance().execute(() -> Util.getOperatingSystem().open(""));
      System.out.print("Вход");
      Initializer.init();
      get = this;
      Runtime.getRuntime().addShutdownHook(new Thread(this::unload));
   }

   private void startTitleAnimationThread() {
      Thread var1 = new Thread(() -> {
         while (true) {
            try {
               Thread.sleep(50L);
               MinecraftClient var0 = MinecraftClient.getInstance();
               if (var0 != null) {
                  var0.execute(() -> updateWindowTitle());
               }
            } catch (InterruptedException var1x) {
               return;
            }
         }
      });
      var1.setDaemon(true);
      var1.setName("TitleAnimationThread");
      var1.start();
   }

   public void unload() {
      if (this.configManager != null) {
         this.configManager.autoSave();
      }
   }

      public ModuleManager moduleManager() {
      return this.moduleManager;
   }

      public Render2D render2D() {
      return this.render2D;
   }

      public ClickGuiScreen clickGuiScreen() {
      return this.clickGuiScreen;
   }

      public ComponentManager componentManager() {
      return this.componentManager;
   }

      public CommandManager commandManager() {
      return this.commandManager;
   }

      public ConfigManager configManager() {
      return this.configManager;
   }

      public FriendManager friendManager() {
      return this.friendManager;
   }

      public PartyManager partyManager() {
      return this.partyManager;
   }

      public InventoryPresetManager inventoryPresetManager() {
      return this.inventoryPresetManager;
   }

      public ChestSortManager chestSortManager() {
      return this.chestSortManager;
   }

      public DiscordRPC rpc() {
      return this.rpc;
   }

      public GuiManager guiManager() {
      return this.guiManager;
   }

      public static EventBusImpl eventHandler() {
      return eventHandler;
   }
}

