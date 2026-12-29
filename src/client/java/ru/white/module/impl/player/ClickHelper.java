package ru.white.module.impl.player;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.KeyPressEvent;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.RotationState;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.KeybindSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.module.impl.combat.AttackAura;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.module.impl.render.SwingAnimationModule;
import ru.white.theme.ThemeColors;
import ru.white.utils.ChatMessageUtils;
import ru.white.utils.FreeLookController;
import ru.white.utils.KeyName;
import ru.white.utils.KeyCodeConverter;
import ru.white.utils.TargetESP;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.math.StopwatchTimer;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.HudPanelDrawer;
import ru.white.utils.render.font.FontRegistry;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Vector2f;

@ModuleInfoAnnotation(
   name = "Click Helper",
   desc = "Помогает кликать по клавише",
   category = ModuleCategory.PLAYER
)
@Environment(EnvType.CLIENT)
public class ClickHelper extends Module {
   public KeybindSetting friend = new KeybindSetting(this, "Клавиша добавления в друзья", -1);
   public KeybindSetting perka = new KeybindSetting(this, "Клавиша кидание Эндер жемчуга", -1);
   public KeybindSetting coordsKey = new KeybindSetting(this, "Клавиша координат", -1);
   public final KeybindSetting chorusKey = new KeybindSetting(this, "Клавиша хоруса", -1);
   public final KeybindSetting expKey = new KeybindSetting(this, "Клавиша опыта", -1);
   public ModeSetting type = new ModeSetting(this, "Режим", "FunTime", "HolyWorld");
   public final KeybindSetting eyeKey = new KeybindSetting(this, "Дезориентация", -1).setVisible(() -> this.type.is("FunTime"));
   public final KeybindSetting sugarKey = new KeybindSetting(this, "Явная пыль", -1).setVisible(() -> this.type.is("FunTime"));
   public final KeybindSetting snowKey = new KeybindSetting(this, "Снежок", -1).setVisible(() -> this.type.is("FunTime"));
   public final KeybindSetting plastKey = new KeybindSetting(this, "Пласт", -1).setVisible(() -> this.type.is("FunTime"));
   public final KeybindSetting trapKey = new KeybindSetting(this, "Трапка", -1).setVisible(() -> this.type.is("FunTime"));
   public final KeybindSetting windKey = new KeybindSetting(this, "Заряд ветра", -1).setVisible(() -> this.type.is("FunTime"));
   public final KeybindSetting bojAurakey = new KeybindSetting(this, "Божья аура", -1).setVisible(() -> this.type.is("FunTime"));
   public final KeybindSetting keySerka = new KeybindSetting(this, "Клавиша радейки", -1).setVisible(() -> this.type.is("FunTime"));
   public final KeybindSetting keyHilka = new KeybindSetting(this, "Клавиша бож.воды", -1).setVisible(() -> this.type.is("FunTime"));
   public final KeybindSetting palladinKey = new KeybindSetting(this, "Клавиша Палладина", -1).setVisible(() -> this.type.is("FunTime"));
   public final KeybindSetting assassinKey = new KeybindSetting(this, "Клавиша Ассасина", -1).setVisible(() -> this.type.is("FunTime"));
   public final KeybindSetting sleepKey = new KeybindSetting(this, "Клавиша Снотворного", -1).setVisible(() -> this.type.is("FunTime"));
   public final KeybindSetting angerKey = new KeybindSetting(this, "Клавиша Гнева", -1).setVisible(() -> this.type.is("FunTime"));
   public final KeybindSetting holyStunKey = new KeybindSetting(this, "Клавиша стана", -1).setVisible(() -> this.type.is("HolyWorld"));
   public final KeybindSetting holyTrapKey = new KeybindSetting(this, "Клавиша трапки", -1).setVisible(() -> this.type.is("HolyWorld"));
   public final KeybindSetting holyExplosiveTrapKey = new KeybindSetting(this, "Клавиша взрывной трапки", -1).setVisible(() -> this.type.is("HolyWorld"));
   public final KeybindSetting holyExplosiveKey = new KeybindSetting(this, "Клавиша взрывной штуки", -1).setVisible(() -> this.type.is("HolyWorld"));
   public final KeybindSetting holySnowKey = new KeybindSetting(this, "Клавиша кома снега", -1).setVisible(() -> this.type.is("HolyWorld"));
   private boolean expHeld = false;
   private int expSlot = -1;
   private int expOldSlot = -1;
   private int expStep = 0;
   private final StopwatchTimer expTimer = new StopwatchTimer();
   private int oldSlot = -1;
   private int step = 0;
   private final StopwatchTimer timer = new StopwatchTimer();
   private boolean chorusHeld = false;
   private int chorusSlot = -1;
   private int chorusOldSlot = -1;
   private int chorusStep = 0;
   private final StopwatchTimer chorusTimer = new StopwatchTimer();
   private int itemSlot = -1;
   private Item targetItem = null;
   private String targetName = null;
   private final Map<Item, Float> animations = new HashMap<>();
   private final Map<Item, long[]> cdTracker = new ConcurrentHashMap<>();
   private static final int HUD_COLS = 20;
   private static final int HUD_CW = 24;
   private static final int HUD_CH = 24;
   private static final int HUD_GAP = 1;
   private static final float BADGE_PAD_X = 4.0F;
   private static final float BADGE_PAD_Y = 3.0F;
   private static final float BADGE_FONT = 5.0F;
   private final Map<Item, Animator> cdAnimations = new HashMap<>();
   private static final Item[] CD_ITEMS = new Item[]{
      Items.ENDER_EYE,
      Items.SUGAR,
      Items.SNOWBALL,
      Items.DRIED_KELP,
      Items.NETHERITE_SCRAP,
      Items.WIND_CHARGE,
      Items.PHANTOM_MEMBRANE,
      Items.NETHER_STAR,
      Items.POPPED_CHORUS_FRUIT,
      Items.PRISMARINE_SHARD,
      Items.FIRE_CHARGE
   };

   public static ClickHelper getInstance() {
      return ModuleRegistry.get(ClickHelper.class);
   }

   @PriorityAnnotation
   public void onKey(KeyPressEvent var1) {
      if (mc.player != null && mc.level != null) {
         this.handleBind_2(var1.getKey());
      }
   }

   private void startPearlSwap() {
      this.itemSlot = -1;

      for (int var1 = 0; var1 < 36; var1++) {
         ItemStack var2 = mc.player.getInventory().getItem(var1);
         if (var2.getItem() == Items.ENDER_PEARL) {
            this.itemSlot = var1;
            break;
         }
      }

      if (this.itemSlot == -1) {
         this.missingItem("Эндер-жемчуг");
      } else {
         this.oldSlot = mc.player.getInventory().getSelectedSlot();
         this.timer.reset();
         this.step = 1;
      }
   }

   private void setKey(boolean var1) {
      KeyMapping[] var2 = new KeyMapping[]{
         mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keyJump
      };
      long var3 = mc.getWindow().handle();

      for (KeyMapping var8 : var2) {
         boolean var9 = var1 && InputConstants.isKeyDown(var8.getDefaultKey().getValue());
         var8.setDown(var9);
      }
   }

   private void sendCoords() {
      if (mc.player != null) {
         mc.player.connection.sendChat("/cc " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ());
      }
   }

   @Override
   public void onDisable() {
      this.step = 0;
      if (this.chorusStep != 0) {
         this.abortChorus();
      }

      this.chorusHeld = false;
      super.onDisable();
   }

   private void handleFriendAction() {
      if (AttackAura.target == null) {
         HitResult var1 = mc.hitResult;
         if (var1 != null && var1.getType() == Type.ENTITY) {
            if (((EntityHitResult)var1).getEntity() instanceof Player var3) {
               String var4 = var3.getName().getString();
               if (!MoluchClient.get().friendManager().isFriend(var4)) {
                  MoluchClient.get().friendManager().add(var4);
               } else {
                  MoluchClient.get().friendManager().remove(var4);
               }
            }
         }
      }
   }

   @PriorityAnnotation
   public void onCooldownTick(CooldownTickEvent var1) {
      if (mc.player != null && mc.level != null) {
         for (Item var5 : CD_ITEMS) {
            boolean var6 = mc.player.getCooldowns().isOnCooldown(var5.getDefaultInstance());
            long[] var7 = this.cdTracker.get(var5);
            if (var6) {
               if (var7 == null) {
                  this.cdTracker.put(var5, new long[]{mc.level.getGameTime(), -1L});
               } else if (var7[1] < 0L) {
                  float var8 = mc.player.getCooldowns().getCooldownPercent(var5.getDefaultInstance(), 0.0F);
                  long var9 = mc.level.getGameTime() - var7[0];
                  if (var9 > 0L && var8 > 0.0F && var8 < 1.0F) {
                     long var11 = (long)Math.round((float)var9 / (1.0F - var8));
                     if (var11 > 0L) {
                        var7[1] = var11;
                     }
                  }
               }
            } else if (var7 != null) {
               this.cdTracker.remove(var5);
            }
         }
      }
   }

   private void handleBind_2(int var1) {
      if (var1 == this.friend.get() && var1 != -1) {
         this.handleFriendAction();
      }

      if (var1 != -1 && this.step == 0 && this.chorusSlot == -1) {
         Item var2 = null;
         if (var1 == this.perka.get()) {
            var2 = Items.ENDER_PEARL;
         }

         if (this.type.is("FunTime")) {
            if (var1 == this.sugarKey.get()) {
               var2 = Items.SUGAR;
            } else if (var1 == this.eyeKey.get()) {
               var2 = Items.ENDER_EYE;
            } else if (var1 == this.snowKey.get()) {
               var2 = Items.SNOWBALL;
            } else if (var1 == this.plastKey.get()) {
               var2 = Items.DRIED_KELP;
            } else if (var1 == this.trapKey.get()) {
               var2 = Items.NETHERITE_SCRAP;
            } else if (var1 == this.windKey.get()) {
               var2 = Items.WIND_CHARGE;
            } else if (var1 == this.bojAurakey.get()) {
               var2 = Items.PHANTOM_MEMBRANE;
            }

            if (var1 == this.keyHilka.get()) {
               TargetESP.update(
                  new RotationState(
                     mc.player.getYRot() + RenderMathUtils.randomValue(-3.0F, 3.0F), 80.0F + RenderMathUtils.randomValue(2.0F, 8.0F)
                  ),
                  360.0F,
                  360.0F,
                  2,
                  200
               );
               this.startActionByName("Святая вода");
               return;
            }

            if (var1 == this.keySerka.get()) {
               this.startActionByName("Зелье Радиации");
               return;
            }

            if (var1 == this.palladinKey.get()) {
               TargetESP.update(
                  new RotationState(
                     mc.player.getYRot() + RenderMathUtils.randomValue(-3.0F, 3.0F), 80.0F + RenderMathUtils.randomValue(2.0F, 8.0F)
                  ),
                  360.0F,
                  360.0F,
                  2,
                  200
               );
               this.startActionByName("Зелье Палладина");
               return;
            }

            if (var1 == this.assassinKey.get()) {
               TargetESP.update(
                  new RotationState(
                     mc.player.getYRot() + RenderMathUtils.randomValue(-3.0F, 3.0F), 80.0F + RenderMathUtils.randomValue(2.0F, 8.0F)
                  ),
                  360.0F,
                  360.0F,
                  2,
                  200
               );
               this.startActionByName("Зелье Ассасина");
               return;
            }

            if (var1 == this.sleepKey.get()) {
               this.startActionByName("Снотворное");
               return;
            }

            if (var1 == this.angerKey.get()) {
               TargetESP.update(
                  new RotationState(
                     mc.player.getYRot() + RenderMathUtils.randomValue(-3.0F, 3.0F), 80.0F + RenderMathUtils.randomValue(2.0F, 8.0F)
                  ),
                  360.0F,
                  360.0F,
                  2,
                  200
               );
               this.startActionByName("Зелье Гнева");
               return;
            }

            if (var2 != null) {
               this.startAction(var2);
            }
         } else if (this.type.is("HolyWorld")) {
            if (var1 == this.holyStunKey.get()) {
               var2 = Items.NETHER_STAR;
            } else if (var1 == this.holyTrapKey.get()) {
               var2 = Items.POPPED_CHORUS_FRUIT;
            } else if (var1 == this.holyExplosiveTrapKey.get()) {
               var2 = Items.PRISMARINE_SHARD;
            } else if (var1 == this.holyExplosiveKey.get()) {
               var2 = Items.FIRE_CHARGE;
            } else if (var1 == this.holySnowKey.get()) {
               var2 = Items.SNOWBALL;
            }

            if (var2 != null) {
               this.startAction(var2);
            }
         }
      }
   }

   private void handleExpKey() {
      if (mc.player != null && mc.gameMode != null && mc.gui.screen() == null) {
         int var1 = this.expKey.get();
         if (var1 == -1) {
            if (this.expStep != 0) {
               this.abortExp();
            }

            this.expHeld = false;
         } else {
            int sdlKey = KeyCodeConverter.toSdl(var1);
            boolean var2 = sdlKey >= 0 && InputConstants.isKeyDown(sdlKey);
            if (!this.expHeld && var2 && this.step == 0 && this.expStep == 0) {
               int var3 = -1;

               for (int var4 = 0; var4 < 36; var4++) {
                  if (mc.player.getInventory().getItem(var4).getItem() == Items.EXPERIENCE_BOTTLE) {
                     var3 = var4;
                     break;
                  }
               }

               if (var3 == -1) {
                  this.missingItem("Пузырёк опыта");
               } else {
                  this.expSlot = var3;
                  this.expOldSlot = mc.player.getInventory().getSelectedSlot();
                  this.expStep = 1;
                  this.expTimer.reset();
               }
            }

            this.expHeld = var2;
            if (this.expStep == 2 && !var2) {
               this.expStep = 3;
               this.expTimer.reset();
            }

            switch (this.expStep) {
               case 1:
                  if (this.expSlot > 9) {
                     this.setKey(false);
                  }

                  if (this.expTimer.hasTimePassed(50L)) {
                     if (this.expSlot < 9) {
                        mc.player.getInventory().setSelectedSlot(this.expSlot);
                        mc.gameMode.ensureHasSentCarriedItem();
                     } else {
                        this.setKey(true);
                        mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, this.expSlot, this.expOldSlot, ContainerInput.SWAP, mc.player);
                     }

                     this.expStep = 2;
                  }
                  break;
               case 2:
                  mc.options.keyUse.setDown(true);
                  TargetESP.update(new RotationState(FreeLookController.freeYaw, 90.0F), 90.0F, 90.0F, 2, 25);
                  break;
               case 3:
                  mc.options.keyUse.setDown(false);
                  if (this.expSlot > 9) {
                     this.setKey(false);
                  }

                  if (this.expTimer.hasTimePassed(50L)) {
                     if (this.expSlot < 9) {
                        mc.player.getInventory().setSelectedSlot(this.expOldSlot);
                        mc.gameMode.ensureHasSentCarriedItem();
                     } else {
                        mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, this.expSlot, this.expOldSlot, ContainerInput.SWAP, mc.player);
                        mc.player.connection.send(new ServerboundContainerClosePacket(mc.player.inventoryMenu.containerId));
                        mc.player.closeContainer();
                        this.setKey(true);
                     }

                     this.expSlot = -1;
                     this.expStep = 0;
                  }
            }
         }
      }
   }

   private void abortExp() {
      if (mc.player != null && this.expSlot != -1) {
         if (this.expSlot < 9) {
            mc.player.getInventory().setSelectedSlot(this.expOldSlot);
            mc.gameMode.ensureHasSentCarriedItem();
         } else {
            mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, this.expSlot, this.expOldSlot, ContainerInput.SWAP, mc.player);
            mc.player.connection.send(new ServerboundContainerClosePacket(mc.player.inventoryMenu.containerId));
            mc.player.closeContainer();
         }

         this.setKey(true);
      }

      this.expSlot = -1;
      this.expStep = 0;
   }

   private void startAction(Item var1) {
      if (mc.player != null) {
         this.targetName = null;
         this.targetItem = var1;
         this.findSlotAndStart();
      }
   }

   private void startActionByName(String var1) {
      if (mc.player != null) {
         this.targetItem = null;
         this.targetName = var1.toLowerCase();
         this.findSlotAndStart();
      }
   }

   private void missingItem(String var1) {
      ChatMessageUtils.addChatMessage("§cНе найден предмет §8• §f" + var1);
   }

   private String clickHelperName() {
      if (this.targetName != null) {
         String var1 = this.targetName;

         return switch (var1) {
            case "святая вода" -> "Божья вода";
            case "зелье радиации" -> "Зелье радиации";
            case "зелье палладина" -> "Зелье Палладина";
            case "зелье ассасина" -> "Зелье Ассасина";
            case "снотворное" -> "Снотворное";
            case "зелье гнева" -> "Зелье Гнева";
            default -> this.targetName;
         };
      } else if (this.targetItem == Items.SUGAR) {
         return "Явная пыль";
      } else if (this.targetItem == Items.ENDER_EYE) {
         return "Дезориентация";
      } else if (this.targetItem == Items.SNOWBALL) {
         return this.type.is("HolyWorld") ? "Ком снега" : "Снежок";
      } else if (this.targetItem == Items.DRIED_KELP) {
         return "Пласт";
      } else if (this.targetItem == Items.NETHERITE_SCRAP) {
         return "Трапка";
      } else if (this.targetItem == Items.WIND_CHARGE) {
         return "Заряд ветра";
      } else if (this.targetItem == Items.PHANTOM_MEMBRANE) {
         return "Божья аура";
      } else if (this.targetItem == Items.NETHER_STAR) {
         return "Стан";
      } else if (this.targetItem == Items.POPPED_CHORUS_FRUIT) {
         return "Трапка";
      } else if (this.targetItem == Items.PRISMARINE_SHARD) {
         return "Взрывная трапка";
      } else if (this.targetItem == Items.FIRE_CHARGE) {
         return "Взрывной заряд";
      } else if (this.targetItem == Items.ENDER_PEARL) {
         return "Эндер-жемчуг";
      } else {
         return this.targetItem == null ? "Неизвестный предмет" : this.targetItem.getName(new ItemStack(this.targetItem)).getString();
      }
   }

   private void findSlotAndStart() {
      this.itemSlot = -1;

      for (int var1 = 0; var1 < 36; var1++) {
         ItemStack var2 = mc.player.getInventory().getItem(var1);
         if (!var2.isEmpty()) {
            if (this.targetName != null) {
               String var3 = var2.getHoverName().getString().toLowerCase();
               if (var3.contains(this.targetName)) {
                  this.itemSlot = var1;
                  break;
               }
            } else if (this.targetItem != null && var2.getItem() == this.targetItem) {
               this.itemSlot = var1;
               break;
            }
         }
      }

      if (this.itemSlot == -1) {
         this.missingItem(this.clickHelperName());
      } else {
         this.oldSlot = mc.player.getInventory().getSelectedSlot();
         this.timer.reset();
         this.step = 1;
      }
   }

   private KeybindSetting[] hudKeys() {
      return this.type.is("HolyWorld")
         ? new KeybindSetting[]{
            this.perka, this.holyStunKey, this.holyTrapKey, this.holyExplosiveTrapKey, this.holyExplosiveKey, this.holySnowKey, this.chorusKey
         }
         : new KeybindSetting[]{
            this.perka, this.eyeKey, this.sugarKey, this.snowKey, this.plastKey, this.trapKey, this.windKey, this.bojAurakey, this.chorusKey
         };
   }

   private Item[] hudItems() {
      return this.type.is("HolyWorld")
         ? new Item[]{Items.ENDER_PEARL, Items.NETHER_STAR, Items.POPPED_CHORUS_FRUIT, Items.PRISMARINE_SHARD, Items.FIRE_CHARGE, Items.SNOWBALL, Items.CHORUS_FRUIT}
         : new Item[]{
            Items.ENDER_PEARL,
            Items.ENDER_EYE,
            Items.SUGAR,
            Items.SNOWBALL,
            Items.DRIED_KELP,
            Items.NETHERITE_SCRAP,
            Items.WIND_CHARGE,
            Items.PHANTOM_MEMBRANE,
            Items.CHORUS_FRUIT
         };
   }

   public Item[] getPreviewItems() {
      return this.hudItems();
   }

   public String[] getPreviewBindNames() {
      KeybindSetting[] var1 = this.hudKeys();
      String[] var2 = new String[var1.length];

      for (int var3 = 0; var3 < var1.length; var3++) {
         var2[var3] = var1[var3].get() == -1 ? "-" : KeyName.keyName(var1[var3].get());
      }

      return var2;
   }

   private List<Integer> hudActive(KeybindSetting[] var1, Item[] var2) {
      ArrayList var3 = new ArrayList();

      for (int var4 = 0; var4 < var1.length; var4++) {
         if (var1[var4].get() != -1 && this.countItem(var2[var4]) > 0) {
            var3.add(var4);
         }
      }

      return var3;
   }

   private float badgeWidth(int var1) {
      return FontRegistry.sf_regular.getWidth(KeyName.keyName(var1), 5.0F) + 8.0F;
   }

   private float[] hudOffsets(List<Integer> var1, KeybindSetting[] var2) {
      float[] var3 = new float[var1.size()];
      float var4 = 0.0F;

      for (int var5 = 0; var5 < var1.size(); var5++) {
         if (var5 % 20 == 0) {
            var4 = 0.0F;
         } else {
            float var6 = this.badgeWidth(var2[var1.get(var5 - 1)].get());
            float var7 = this.badgeWidth(var2[var1.get(var5)].get());
            var4 += Math.max(24.0F, (var6 + var7) / 2.0F) + 1.0F;
         }

         var3[var5] = var4;
      }

      return var3;
   }

   public Vector2f getHudSize() {
      KeybindSetting[] var1 = this.hudKeys();
      Item[] var2 = this.hudItems();
      List var3 = this.hudActive(var1, var2);
      if (var3.isEmpty()) {
         return new Vector2f(0.0F, 0.0F);
      } else {
         float var4 = HudSettingsModule.getInstance().sizeHud.getValue();
         float[] var5 = this.hudOffsets(var3, var1);
         float var6 = 24.0F * var4;
         float var7 = 24.0F * var4;
         float var8 = 1.0F * var4;
         float var9 = 0.0F;

         for (int var10 = 0; var10 < var3.size(); var10++) {
             float var11 = this.badgeWidth(var1[(int)(Integer)var3.get(var10)].get()) * var4;
            float var12 = var5[var10] * var4;
            var9 = Math.max(var9, var12 + Math.max(var6, var6 / 2.0F + var11 / 2.0F));
         }

         int var13 = (var3.size() + 20 - 1) / 20;
         return new Vector2f(var9, (float)var13 * var7 + (float)(var13 - 1) * var8);
      }
   }

   public void renderHud(GuiGraphicsExtractor var1, float var2, float var3) {
      if (mc.player != null && mc.level != null) {
         KeybindSetting[] var4 = this.hudKeys();
         Item[] var5 = this.hudItems();
         List var6 = this.hudActive(var4, var5);
         if (!var6.isEmpty()) {
            float var7 = HudSettingsModule.getInstance().sizeHud.getValue();
            float var8 = 20.0F * var7;
            float var9 = 20.0F * var7;
            float var10 = 0.0F * var7;
            float var11 = 1.0F * var7;
            float[] var12 = this.hudOffsets(var6, var4);

            for (int var13 = 0; var13 < var6.size(); var13++) {
               int var14 = (Integer)var6.get(var13);
               int var15 = var4[var14].get();
               Item var16 = var5[var14];
               int var17 = var13 / 20;
               float var18 = var2 + var12[var13] * var7;
               float var19 = var3 + (float)var17 * (var9 + var10 + var11);
               HudPanelDrawer.draw(var18, var19, var8, var9, 5.0F * var7, HudSettingsModule.getInstance().alphaHUD.getValue());
               Animator var20 = this.cdAnimations.computeIfAbsent(var16, var0 -> new Animator());
               var20.update();
               var20.run((double)mc.player.getCooldowns().getCooldownPercent(var16.getDefaultInstance(), 0.0F), 0.12F, EasingFunctions.LINEAR);
               float var21 = RenderMathUtils.clamp(var20.get(), 0.0F, 1.0F);
               if (var21 > 0.001F) {
                  float var22 = var9 * var21;
                  float var23 = 5.0F * var7 * RenderMathUtils.clamp((var21 - 0.85F) / 0.15F, 0.0F, 1.0F);
                  DrawUtils.Shape.rect(
                     var18, var19 + var9 - var22, var8, var22, ColorUtils.getColor(80, 10, 10, 0.7F), var23, var23, 5.0F * var7, 5.0F * var7
                  );
               }

               float var39 = 2.0F;
               float var40 = (float)mc.getWindow().getGuiScale();
               float var24 = var39 / var40;
               var1.pose().pushMatrix();
               var1.pose().translate((var18 + var8 / 2.0F) * var24, (var19 + var9 / 2.0F - 1.0F * var7) * var24);
               var1.pose().scale(var24 * 0.5F * var7, var24 * 0.5F * var7);
               var1.item(new ItemStack(var16), -8, -9);
               var1.pose().popMatrix();
               String var25 = "x" + this.countItem(var16);
               float var26 = 5.0F * var7;
               float var27 = FontRegistry.sf_regular.getWidth(var25, var26);
               FontRegistry.sf_regular
                  .draw(var25, var18 + var8 - var27 - 3.0F * var7, var19 + var9 - 8.0F * var7, var26, ThemeColors.getTextColor());
               float var28 = var19 + var9 + var11;
               DrawUtils.Shape.rect(var18, var28, var8, var10, -870835936, 2.0F * var7);
               boolean var29 = mc.player.getCooldowns().isOnCooldown(var16.getDefaultInstance());
               float var30 = 0.0F;
               float var31 = 0.0F;
               if (var29) {
                  long[] var32 = this.cdTracker.get(var16);
                  if (var32 != null && var32[1] > 0L) {
                     float var33 = mc.player.getCooldowns().getCooldownPercent(var16.getDefaultInstance(), 0.0F);
                     var31 = (float)var32[1] / 20.0F;
                     var30 = var33 * var31;
                  }
               }

               String var43 = KeyName.keyName(var15);
               float var44 = 5.0F * var7;
               float var34 = FontRegistry.sf_regular.getHeight(var44);
               float var35 = this.badgeWidth(var15) * var7;
               float var36 = var34 + 6.0F * var7;
               float var37 = var18 - var35 / 2.0F + var8 / 2.0F;
               float var38 = var19 - var36 / 2.0F - 9.0F * var7;
               HudPanelDrawer.drawChip(var37, var38, var35, var36, 4.0F * var7, HudSettingsModule.getInstance().alphaHUD.getValue());
               FontRegistry.sf_regular
                  .drawCentered(var43, var18 + var8 / 2.0F, var19 - var34 / 2.0F - 9.0F * var7, var44, ThemeColors.getTextColor());
            }
         }
      }
   }

   private String keyShortName(int var1) {
      if (var1 <= 0) {
         return "";
      } else {
         try {
            String var2 = com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD.getOrCreate(var1).getDisplayName().getString();
            return (var2.length() <= 3 ? var2 : String.valueOf(var2.charAt(0))).toUpperCase();
         } catch (Exception var3) {
            return "?";
         }
      }
   }

   private int countItem(Item var1) {
      if (mc.player == null) {
         return 0;
      } else {
         int var2 = 0;

         for (int var3 = 0; var3 < 36; var3++) {
            ItemStack var4 = mc.player.getInventory().getItem(var3);
            if (var4.getItem() == var1) {
               var2 += var4.getCount();
            }
         }

         return var2;
      }
   }

   private void handleChorusKey() {
      if (mc.player != null && mc.gameMode != null && mc.gui.screen() == null) {
         int var1 = this.chorusKey.get();
         if (var1 == -1) {
            if (this.chorusStep != 0) {
               this.abortChorus();
            }

            this.chorusHeld = false;
         } else {
            int sdlKey = KeyCodeConverter.toSdl(var1);
            boolean var2 = sdlKey >= 0 && InputConstants.isKeyDown(sdlKey);
            if (!this.chorusHeld && var2 && this.step == 0 && this.chorusStep == 0) {
               int var3 = -1;

               for (int var4 = 0; var4 < 36; var4++) {
                  if (mc.player.getInventory().getItem(var4).getItem() == Items.CHORUS_FRUIT) {
                     var3 = var4;
                     break;
                  }
               }

               if (var3 == -1) {
                  this.missingItem("Хорус");
               } else {
                  this.chorusSlot = var3;
                  this.chorusOldSlot = mc.player.getInventory().getSelectedSlot();
                  this.chorusStep = 1;
                  this.chorusTimer.reset();
               }
            }

            this.chorusHeld = var2;
            if (this.chorusStep == 2 && !var2) {
               this.chorusStep = 3;
               this.chorusTimer.reset();
            }

            switch (this.chorusStep) {
               case 1:
                  if (this.chorusSlot > 9) {
                     this.setKey(false);
                  }

                  if (this.chorusTimer.hasTimePassed(50L)) {
                     if (this.chorusSlot < 9) {
                        mc.player.getInventory().setSelectedSlot(this.chorusSlot);
                        mc.gameMode.ensureHasSentCarriedItem();
                     } else {
                        this.setKey(true);
                        mc.gameMode
                           .handleContainerInput(mc.player.inventoryMenu.containerId, this.chorusSlot, this.chorusOldSlot, ContainerInput.SWAP, mc.player);
                     }

                     this.chorusStep = 2;
                  }
                  break;
               case 2:
                  mc.options.keyUse.setDown(true);
                  break;
               case 3:
                  mc.options.keyUse.setDown(false);
                  if (this.chorusSlot > 9) {
                     this.setKey(false);
                  }

                  if (this.chorusTimer.hasTimePassed(50L)) {
                     if (this.chorusSlot < 9) {
                        mc.player.getInventory().setSelectedSlot(this.chorusOldSlot);
                        mc.gameMode.ensureHasSentCarriedItem();
                     } else {
                        mc.gameMode
                           .handleContainerInput(mc.player.inventoryMenu.containerId, this.chorusSlot, this.chorusOldSlot, ContainerInput.SWAP, mc.player);
                        mc.player.connection.send(new ServerboundContainerClosePacket(mc.player.inventoryMenu.containerId));
                        mc.player.closeContainer();
                        this.setKey(true);
                     }

                     this.chorusSlot = -1;
                     this.chorusStep = 0;
                  }
            }
         }
      }
   }

   private void abortChorus() {
      if (mc.player != null && this.chorusSlot != -1) {
         if (this.chorusSlot < 9) {
            mc.player.getInventory().setSelectedSlot(this.chorusOldSlot);
            mc.gameMode.ensureHasSentCarriedItem();
         } else {
            mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, this.chorusSlot, this.chorusOldSlot, ContainerInput.SWAP, mc.player);
            mc.player.connection.send(new ServerboundContainerClosePacket(mc.player.inventoryMenu.containerId));
            mc.player.closeContainer();
         }

         this.setKey(true);
      }

      this.chorusSlot = -1;
      this.chorusStep = 0;
   }

   @PriorityAnnotation
   public void onUpdate2(TickEvent var1) {
      if (mc.player != null && mc.gameMode != null) {
         this.handleChorusKey();
         this.handleExpKey();
         if (this.step != 0) {
            this.setKey(false);
            AttackAura.stoptick = 3;
            if (this.timer.hasTimePassed(50L)) {
               this.timer.reset();
               switch (this.step) {
                  case 1:
                     TargetESP.update(
                        new RotationState(mc.gameRenderer.mainCamera().yRot(), mc.gameRenderer.mainCamera().xRot()),
                        RenderMathUtils.randomLerp(400.0F, 900.0F),
                        RenderMathUtils.randomLerp(400.0F, 900.0F),
                        (int)RenderMathUtils.randomLerp(4.0F, 7.0F),
                        100
                     );
                     if (this.itemSlot < 9) {
                        mc.player.getInventory().setSelectedSlot(this.itemSlot);
                        mc.gameMode.ensureHasSentCarriedItem();
                     } else {
                        mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, this.itemSlot, this.oldSlot, ContainerInput.SWAP, mc.player);
                     }

                     this.step = 2;
                     break;
                  case 2:
                     SwingAnimationModule.interactItem(InteractionHand.MAIN_HAND);
                     this.step = 3;
                     break;
                  case 3:
                     if (this.itemSlot < 9) {
                        mc.player.getInventory().setSelectedSlot(this.oldSlot);
                        mc.gameMode.ensureHasSentCarriedItem();
                     } else {
                        mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, this.itemSlot, this.oldSlot, ContainerInput.SWAP, mc.player);
                     }

                     this.step = 4;
                     break;
                  case 4:
                     if (this.itemSlot >= 9) {
                        mc.player.connection.send(new ServerboundContainerClosePacket(mc.player.inventoryMenu.containerId));
                        mc.player.closeContainer();
                     }

                     this.setKey(true);
                     this.step = 0;
                     this.targetItem = null;
                     this.targetName = null;
               }
            }
         }
      }
   }
}

