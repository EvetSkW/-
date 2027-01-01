package ru.white.module.api;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.KeyPressEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.impl.combat.AimAssistModule;
import ru.white.module.impl.combat.AntiBotModule;
import ru.white.module.impl.combat.AttackAura;
import ru.white.module.impl.combat.AutoChorusModule;
import ru.white.module.impl.combat.AutoSwapModule;
import net.minecraft.client.MinecraftClient;
import ru.white.screen.UnHookConfirmScreen;
import ru.white.module.impl.combat.AutoTotemModule;
import ru.white.module.impl.combat.CriticalsModule;
import ru.white.module.impl.combat.CrystalAura;
import ru.white.module.impl.combat.HitBoxesModule;
import ru.white.module.impl.combat.LegitAuraModule;
import ru.white.module.impl.combat.MaceHelper;
import ru.white.module.impl.combat.NoFriendDamageModule;
import ru.white.module.impl.combat.NoSlotChangeModule;
import ru.white.module.impl.combat.ProjectileAimAssist;
import ru.white.module.impl.combat.TriggerBot;
import ru.white.module.impl.combat.UseTrackerModule;
import ru.white.module.impl.movement.AirStuckModule;
import ru.white.module.impl.movement.NoSlow;
import ru.white.module.impl.movement.NoWebModule;
import ru.white.module.impl.movement.Speed;
import ru.white.module.impl.movement.SpiderModule;
import ru.white.module.impl.movement.SprintModule;
import ru.white.module.impl.movement.WaterSpeedModule;
import ru.white.module.impl.player.AuctionHelper;
import ru.white.module.impl.player.AutoAccept;
import ru.white.module.impl.player.AutoLeave;
import ru.white.module.impl.player.AutoTool;
import ru.white.module.impl.player.ClickHelper;
import ru.white.module.impl.player.ElytraHelper;
import ru.white.module.impl.player.FTBaseFinder;
import ru.white.module.impl.player.FreeCamera;
import ru.white.module.impl.player.FreeLookModule;
import ru.white.module.impl.player.InventoryMove;
import ru.white.module.impl.player.LockSlotModule;
import ru.white.module.impl.player.NoDelayModule;
import ru.white.module.impl.player.NoPushModule;
import ru.white.module.impl.player.PvpSafeModule;
import ru.white.module.impl.player.WindHopModule;
import ru.white.module.impl.player.WorldUseTrackerModule;
import ru.white.module.impl.render.AspectRatioModule;
import ru.white.module.impl.render.BlockEspModule;
import ru.white.module.impl.render.BoardSpoofer;
import ru.white.module.impl.render.ClickGuiModule;
import ru.white.module.impl.render.ColorGradeModule;
import ru.white.module.impl.render.CrosshairModule;
import ru.white.module.impl.render.CustomModel;
import ru.white.module.impl.render.ItemPhysicsModule;
import ru.white.module.impl.render.CustomParticles;
import ru.white.module.impl.render.CustomPetModule;
import ru.white.module.impl.render.Cosmetics;
import ru.white.module.impl.render.CustomCar;
import ru.white.module.impl.render.SantaHat;
import ru.white.module.impl.render.CustomSwordsModule;
import ru.white.module.impl.render.EntityEspModule;
import ru.white.module.impl.render.FireFliesModule;
import ru.white.module.impl.render.FogBlurModule;
import ru.white.module.impl.render.GammaModule;
import ru.white.module.impl.render.GlassBlock;
import ru.white.module.impl.render.GlassHandsModule;
import ru.white.module.impl.render.HandsModule;
import ru.white.module.impl.render.HealthAlertModule;
import ru.white.module.impl.render.HitIndicatorModule;
import ru.white.module.impl.render.HitMarker;
import ru.white.module.impl.render.HpCounterModule;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.module.impl.render.ItemHud;
import ru.white.module.impl.render.JumpCircle;
import ru.white.module.impl.render.JumpCubeModule;
import ru.white.module.impl.render.KillEffectModule;
import ru.white.module.impl.render.KineticLyrics;
import ru.white.module.impl.render.MoggEffectModule;
import ru.white.module.impl.render.NameTagModule;
import ru.white.module.impl.render.NoRenderModule;
import ru.white.module.impl.render.OptimizationModule;
import ru.white.module.impl.render.PlayerArrowsModule;
import ru.white.module.impl.render.ScanWorldModule;
import ru.white.module.impl.render.SeeInvisibles;
import ru.white.module.impl.render.ShaderESP;
import ru.white.module.impl.render.ShaderSkyModule;
import ru.white.module.impl.render.SvetochModule;
import ru.white.module.impl.render.SwingAnimationModule;
import ru.white.module.impl.render.TargetEspModule;
import ru.white.module.impl.render.TotemGhost;
import ru.white.module.impl.render.TrailsModule;
import ru.white.module.impl.render.Trajectories;
import ru.white.module.impl.render.TrapEsp;
import ru.white.module.impl.render.WardenChestEspModule;
import ru.white.module.impl.render.WorldGridESP;
import ru.white.module.impl.render.WorldTweaks;
import ru.white.module.impl.utils.AppleFarmerModule;
import ru.white.module.impl.utils.AutoDanj;
import ru.white.module.impl.utils.AutoDuel;
import ru.white.module.impl.utils.AutoJoinerModule;
import ru.white.module.impl.utils.AutoPotionModule;
import ru.white.module.impl.utils.AutoResell;
import ru.white.module.impl.utils.AutoWarden;
import ru.white.module.impl.utils.ChestStealer;
import ru.white.module.impl.utils.DungeonBarrelHelper;
import ru.white.module.impl.utils.FakePlayerModule;
import ru.white.module.impl.utils.IrcChatModule;
import ru.white.module.impl.utils.ItemScrollerModule;
import ru.white.module.impl.utils.NameProtectModule;
import ru.white.module.impl.utils.PartyManager;
import ru.white.module.impl.utils.UnHookModule;
import ru.white.module.impl.utils.WardenChestHelper;

import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class ModuleManager extends LinkedHashMap<Class<? extends Module>, Module> {

   public void init() {
      this.addSorted(
              new AttackAura(), new AutoChorusModule(), new LegitAuraModule(), new AutoSwapModule(),
              new AutoTotemModule(), new AimAssistModule(), new ProjectileAimAssist(), new NoFriendDamageModule(),
              new NoSlotChangeModule(), new HitBoxesModule(), new CriticalsModule(), new CrystalAura(),
              new MaceHelper(), new AntiBotModule(), new TriggerBot(), new UseTrackerModule(),
              new SprintModule(), new NoSlow(), new SpiderModule(), new NoWebModule(),
              new WaterSpeedModule(), new Speed(), new AirStuckModule(), new ClickGuiModule(),
              new PlayerArrowsModule(), new EntityEspModule(), new TargetEspModule(), new NameTagModule(),
              new NoRenderModule(), new BoardSpoofer(), new SwingAnimationModule(), new GlassHandsModule(),
              new GlassBlock(), new ShaderESP(), new ShaderSkyModule(), new WorldTweaks(),
              new OptimizationModule(), new CustomSwordsModule(), new HpCounterModule(), new HitIndicatorModule(),
              new HitMarker(), new CustomPetModule(), new Cosmetics(), new CustomCar(), new SantaHat(), new GammaModule(), new CustomParticles(),
              new HealthAlertModule(), new BlockEspModule(), new AspectRatioModule(), new TrapEsp(),
              new JumpCircle(), new WardenChestEspModule(), new JumpCubeModule(), new CrosshairModule(),
              new TrailsModule(), new WorldGridESP(), new Trajectories(), new ColorGradeModule(),
              new MoggEffectModule(), new FireFliesModule(), new SvetochModule(), new ScanWorldModule(),
              new FogBlurModule(), new TotemGhost(), new KillEffectModule(), new HandsModule(),
              new SeeInvisibles(),
              new HudSettingsModule(), new ItemHud(), new CustomModel(),
              new AutoAccept(), new NoPushModule(), new NoDelayModule(), new ClickHelper(),
              new WorldUseTrackerModule(), new InventoryMove(), new ElytraHelper(), new WindHopModule(),
              new AutoLeave(), new AutoTool(), new AuctionHelper(), new LockSlotModule(),
              new FreeCamera(), new FreeLookModule(), new PvpSafeModule(), new AppleFarmerModule(),
              new UnHookModule(), new NameProtectModule(),
              new AutoJoinerModule(), new FakePlayerModule(), new ChestStealer(),
              new WardenChestHelper(), new AutoResell(),
              new ItemScrollerModule(), new AutoDuel(), new AutoPotionModule(), new DungeonBarrelHelper(),
              new AutoDanj(), new FTBaseFinder(), new AutoWarden(),
              new KineticLyrics(),
              new ItemPhysicsModule()
      );
      this.values().stream().filter(Module::isAutoEnabled).forEach(var0 -> var0.setEnabled(true, false));
      MoluchClient.eventHandler().subscribe(this);
   }

   public void addSorted(Module... var1) {
      Arrays.stream(var1).forEach(var1x -> this.put((Class<? extends Module>) var1x.getClass(), var1x));
   }

   public void unregister(Module... var1) {
      Arrays.stream(var1).forEach(var1x -> this.remove(var1x.getClass()));
   }

   @PriorityAnnotation
   public void onKeyboardPress(KeyPressEvent var1) {
      // Пока активен UnHook — клавиши игнорируются (ClickGUI не открыть, модули не включить)
      if (UnHookModule.unhooked) {
         return;
      }

      this.values().stream()
              .filter(var1x -> var1x.getKey() == var1.getKey())
              .forEach(var1x -> {
                 if (var1x instanceof UnHookModule) {
                    MinecraftClient.getInstance().setScreen(new UnHookConfirmScreen(null));
                    return;
                 }
                 var1x.toggle();
              });
   }

   public <T extends Module> T get(String var1) {
      return this.values().stream()
              .filter(var1x -> var1x.getName().equalsIgnoreCase(var1))
              .map(var0 -> (T) var0)
              .findFirst().orElse(null);
   }

   public <T extends Module> T get(Class<T> var1) {
      return this.values().stream()
              .filter(var1x -> var1.isAssignableFrom(var1x.getClass()))
              .map(var1::cast)
              .findFirst().orElse(null);
   }

   public List<Module> get(ModuleCategory var1) {
      return this.values().stream()
              .filter(var1x -> var1x.getCategory() == var1)
              .collect(Collectors.toList());
   }

   public Module getModule(String var1) {
      return this.values().stream()
              .filter(var1x -> var1x.getName().equalsIgnoreCase(var1))
              .findFirst().orElse(null);
   }

   @Override
   public Collection<Module> values() {
      return super.values().stream()
              .sorted(Comparator.comparing(Module::getName, String.CASE_INSENSITIVE_ORDER))
              .collect(Collectors.toList());
   }
}