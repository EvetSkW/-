package ru.white.module.impl.player;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.KeyPressEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.KeybindSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.ChatMessageUtils;
import ru.white.utils.math.RenderMathUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix3x2fStack;
import org.lwjgl.glfw.GLFW;
import ru.white.mixin.HandledScreenAccessor;

@ModuleInfoAnnotation(
   name = "Auction Helper",
   category = ModuleCategory.PLAYER,
   desc = "Подсвечивает 3 самых дешёвых лота. Легитное сканирование АХ и продажа по биндам."
)
@Environment(EnvType.CLIENT)
public class AuctionHelper extends Module {
   public final KeybindSetting searchKey = new KeybindSetting(this, "Клавиша поиска");
   public final KeybindSetting sellKey = new KeybindSetting(this, "Клавиша продажи");
   public final BoolSetting autoNextPage = new BoolSetting(this, "Листать страницы", true);
   public final FloatSetting maxPagesSetting = new FloatSetting(
         this, "Макс. страниц", 20.0F, 1.0F, 200.0F, 1.0F
      )
      .setVisible(() -> this.autoNextPage.getValue());
   public final FloatSetting pricePercent = new FloatSetting(
      this, "Процент цены", 0.0F, -90.0F, 100.0F, 1.0F
   );
   public final ModeSetting profile = new ModeSetting(this, "Профиль задержек", "Обычно", "Быстро", "Параноик", "Ручной");
   public final FloatSetting reactionMs = new FloatSetting(
         this, "Реакция, мс", 380.0F, 100.0F, 1500.0F, 10.0F
      )
      .setVisible(() -> this.profile.is("Ручной"));
   public final FloatSetting readPageMs = new FloatSetting(
         this, "Чтение страницы, мс", 480.0F, 100.0F, 2500.0F, 10.0F
      )
      .setVisible(() -> this.profile.is("Ручной"));
   public final FloatSetting typeSpeed = new FloatSetting(
         this, "Печать, зн/сек", 10.0F, 3.0F, 40.0F, 1.0F
      )
      .setVisible(() -> this.profile.is("Ручной"));
   public final BoolSetting vanillaClick = new BoolSetting(this, "Клик как вручную", true);
   public final BoolSetting moveCursor = new BoolSetting(this, "Водить курсором", true)
      .setVisible(() -> this.vanillaClick.getValue());
   public final BoolSetting priceJitter = new BoolSetting(this, "Человечная цена", true);
   public final FloatSetting jitterPercent = new FloatSetting(
         this, "Разброс цены, %", 1.5F, 0.1F, 10.0F, 0.1F
      )
      .setVisible(() -> this.priceJitter.getValue());
   private static final long MIN_CLICK_GAP_MS = 190L;
   private static final long OPEN_TIMEOUT_MS = 4000L;
   private static final long PAGE_TIMEOUT_MS = 3500L;
   private static final float DURABILITY_TOLERANCE = 0.15F;
   private AuctionHelper.MoluchClient sellState = AuctionHelper.MoluchClient.IDLE;
   private long stateStart;
   private long stateDelay;
   private long lastClickAt;
   private long runStart;
   private boolean closeRequested;
   private int trackedSyncId = -1;
   private int trackedLotHash;
   private int trackedFullHash;
   private int clickedSyncId = -1;
   private int clickedLotHash;
   private int clickedFullHash;
   private String savedItemName = "";
   private int savedItemCount = 1;
   private long savedSellPrice = 0L;
   private List<String> handEnchants = new ArrayList<>();
   private ItemEnchantmentsComponent handEnchantComp = null;
   private float handDurabilityPercent = -1.0F;
   private Item savedItem = null;
   private int pagesScanned = 0;
   private int pagesUntilPause;
   private double lastSetCursorX = -1.0;
   private double lastSetCursorY = -1.0;
   private boolean cursorControlLost;
   private double cursorOffsetX;
   private double cursorOffsetY;
   private static final long LOT_ANIM_MS = 280L;
   private final Map<Integer, Integer> lotSignatures = new HashMap<>();
   private final Map<Integer, Long> lotChangedAt = new HashMap<>();
   private Screen animScreen;
   private int animContainerSlots;

   public static AuctionHelper get() {
      return ModuleRegistry.get(AuctionHelper.class);
   }

   @PriorityAnnotation
   public void onKey(KeyPressEvent var1) {
      if (mc.player != null && var1.getKey() != -1) {
         if (this.sellState != AuctionHelper.MoluchClient.IDLE) {
            if (var1.getKey() == this.sellKey.get()) {
               this.chat("§7[AH] Отменено.");
               this.resetState();
            }
         } else {
            if (var1.getKey() == this.searchKey.get()) {
               this.performSearch();
            } else if (var1.getKey() == this.sellKey.get()) {
               this.startSell();
            }
         }
      }
   }

   private void performSearch() {
      ItemStack var1 = mc.player.getMainHandStack();
      if (var1.isEmpty()) {
         this.actionbar("§cНет предмета!");
      } else {
         String var2 = this.cleanItemName(var1.getName().getString());
         if (!var2.isEmpty()) {
            mc.player.networkHandler.sendChatCommand("ah search " + var2);
            this.actionbar("§aПоиск: " + var2);
         }
      }
   }

   private void startSell() {
      ItemStack var1 = mc.player.getMainHandStack();
      if (var1.isEmpty()) {
         this.actionbar("§cНет предмета!");
      } else {
         this.savedItemName = this.cleanItemName(var1.getName().getString());
         this.savedItemCount = var1.getCount();
         this.savedItem = var1.getItem();
         this.handEnchants = getEnchantNames(var1);
         ItemEnchantmentsComponent var2 = (ItemEnchantmentsComponent)var1.get(DataComponentTypes.ENCHANTMENTS);
         this.handEnchantComp = var2 != null && !var2.isEmpty() ? var2 : null;
         if (!this.savedItemName.isEmpty()) {
            if (this.hasMending(var1)) {
               this.handDurabilityPercent = -1.0F;
            } else {
               float var3 = this.getDurabilityPercent(var1);
               this.handDurabilityPercent = var3 < 0.999F ? var3 : -1.0F;
            }

            if (this.handEnchantComp != null || !this.handEnchants.isEmpty()) {
               String var4 = this.handEnchants.isEmpty() ? "ванильные зачары" : String.join(", ", this.handEnchants);
               this.chat("§e[AH] Зачарования: §f" + var4);
            }

            if (this.handDurabilityPercent >= 0.0F) {
               this.chat("§e[AH] Прочность: §f" + (int)(this.handDurabilityPercent * 100.0F) + "%");
            }

            this.actionbar("§e[AH] Анализ цен...");
            this.pagesScanned = 0;
            this.pagesUntilPause = RenderMathUtils.randomInt(3, 8);
            this.savedSellPrice = 0L;
            this.runStart = System.currentTimeMillis();
            this.cursorControlLost = false;
            this.lastSetCursorX = this.lastSetCursorY = -1.0;
            this.cursorOffsetX = (double)RenderMathUtils.random(-3.2, 3.2);
            this.cursorOffsetY = (double)RenderMathUtils.random(-3.2, 3.2);
            if (mc.currentScreen != null) {
               this.closeRequested = false;
               this.setState(AuctionHelper.MoluchClient.CLOSE_BEFORE_SEARCH, this.humanDelay(90.0, 220.0));
            } else {
               this.setState(
                  AuctionHelper.MoluchClient.TYPE_SEARCH, this.typingDelay("ah search " + this.savedItemName)
               );
            }
         }
      }
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (this.sellState != AuctionHelper.MoluchClient.IDLE) {
         if (mc.player != null && mc.player.networkHandler != null) {
            long var2 = 20000L + (long)this.maxPagesSetting.getValue().intValue() * 4000L;
            if (this.runStart > 0L && System.currentTimeMillis() - this.runStart > var2) {
               this.chat("§c[AH] Слишком долго, отменяю.");
               this.resetState();
            } else {
               switch (this.sellState) {
                  case CLOSE_BEFORE_SEARCH:
                     if (!this.closeRequested) {
                        this.closeRequested = true;
                        mc.player.closeHandledScreen();
                        this.setState(
                           AuctionHelper.MoluchClient.CLOSE_BEFORE_SEARCH, this.humanDelay(90.0, 220.0)
                        );
                        return;
                     }

                     if (mc.currentScreen != null || !this.stateElapsed()) {
                        return;
                     }

                     this.setState(
                        AuctionHelper.MoluchClient.TYPE_SEARCH,
                        this.typingDelay("ah search " + this.savedItemName)
                     );
                     break;
                  case TYPE_SEARCH:
                     if (mc.currentScreen != null) {
                        return;
                     }

                     if (!this.stateElapsed()) {
                        return;
                     }

                     mc.player.networkHandler.sendChatCommand("ah search " + this.savedItemName);
                     this.setState(AuctionHelper.MoluchClient.WAIT_OPEN, 0L);
                     break;
                  case WAIT_OPEN:
                     if (this.elapsed() > 4000L) {
                        this.chat("§c[AH] Аукцион не открылся.");
                        this.resetState();
                        return;
                     }

                     GenericContainerScreenHandler var12 = this.auctionHandler();
                     if (var12 == null) {
                        return;
                     }

                     this.rememberPage(var12);
                     this.setState(AuctionHelper.MoluchClient.SETTLE, this.readDelay(true));
                     break;
                  case SETTLE:
                     GenericContainerScreenHandler var11 = this.auctionHandler();
                     if (var11 == null) {
                        this.abortScreenGone();
                        return;
                     }

                     this.rememberPage(var11);
                     if (!this.stateElapsed()) {
                        return;
                     }

                     this.setState(AuctionHelper.MoluchClient.SCAN, 0L);
                     break;
                  case SCAN:
                     GenericContainerScreenHandler var10 = this.auctionHandler();
                     if (var10 == null) {
                        this.abortScreenGone();
                        return;
                     }

                     this.rememberPage(var10);
                     this.scanPage(var10);
                     break;
                  case PRE_NEXT:
                     GenericContainerScreenHandler var9 = this.auctionHandler();
                     if (var9 == null) {
                        this.abortScreenGone();
                        return;
                     }

                     if (var9.syncId != this.trackedSyncId || this.lotHash(var9) != this.trackedLotHash) {
                        this.rememberPage(var9);
                        this.setState(AuctionHelper.MoluchClient.SETTLE, this.readDelay(false));
                        return;
                     }

                     Slot var14 = this.findNextPageSlot(var9);
                     if (var14 == null) {
                        this.finishNoLots();
                        return;
                     }

                     this.aimCursor(var14);
                     if (!this.stateElapsed()) {
                        return;
                     }

                     if (System.currentTimeMillis() - this.lastClickAt < 190L) {
                        return;
                     }

                     this.setState(AuctionHelper.MoluchClient.CLICK_NEXT, 0L);
                     break;
                  case CLICK_NEXT:
                     GenericContainerScreenHandler var8 = this.auctionHandler();
                     if (var8 == null) {
                        this.abortScreenGone();
                        return;
                     }

                     Slot var13 = this.findNextPageSlot(var8);
                     if (var13 == null) {
                        this.finishNoLots();
                        return;
                     }

                     this.clickedSyncId = var8.syncId;
                     this.clickedLotHash = this.lotHash(var8);
                     this.clickedFullHash = this.containerHash(var8);
                     this.lastClickAt = System.currentTimeMillis();
                     this.pagesScanned++;
                     this.clickSlot(var13);
                     this.setState(AuctionHelper.MoluchClient.AWAIT_PAGE, 0L);
                     break;
                  case AWAIT_PAGE:
                     GenericContainerScreenHandler var7 = this.auctionHandler();
                     if (var7 == null) {
                        if (this.elapsed() > 3500L) {
                           this.abortScreenGone();
                        }

                        return;
                     }

                     boolean var5 = var7.syncId != this.clickedSyncId || this.lotHash(var7) != this.clickedLotHash;
                     boolean var6 = var5 || this.containerHash(var7) != this.clickedFullHash;
                     if (var5 || var6 && this.elapsed() > 700L) {
                        this.rememberPage(var7);
                        if (--this.pagesUntilPause <= 0) {
                           this.pagesUntilPause = RenderMathUtils.randomInt(3, 8);
                           this.setState(AuctionHelper.MoluchClient.LONG_PAUSE, this.humanDelay(750.0, 2400.0));
                        } else {
                           this.setState(AuctionHelper.MoluchClient.SETTLE, this.readDelay(false));
                        }
                        break;
                     }

                     if (this.elapsed() > 3500L) {
                        this.chat("§c[AH] Аукцион не ответил, останавливаюсь.");
                        this.resetState();
                     }

                     return;
                  case LONG_PAUSE:
                     GenericContainerScreenHandler var4 = this.auctionHandler();
                     if (var4 == null) {
                        this.abortScreenGone();
                        return;
                     }

                     this.rememberPage(var4);
                     if (!this.stateElapsed()) {
                        return;
                     }

                     this.setState(AuctionHelper.MoluchClient.SETTLE, this.readDelay(false));
                     break;
                  case CLOSE_AFTER_SCAN:
                     if (!this.closeRequested) {
                        this.closeRequested = true;
                        mc.player.closeHandledScreen();
                        this.setState(AuctionHelper.MoluchClient.CLOSE_AFTER_SCAN, this.humanDelay(140.0, 380.0));
                        return;
                     }

                     if (mc.currentScreen != null || !this.stateElapsed()) {
                        return;
                     }

                     if (this.savedSellPrice <= 0L) {
                        this.resetState();
                        return;
                     }

                     this.setState(
                        AuctionHelper.MoluchClient.TYPE_SELL, this.typingDelay("ah sell " + this.savedSellPrice)
                     );
                     break;
                  case TYPE_SELL:
                     if (mc.currentScreen != null) {
                        return;
                     }

                     if (!this.stateElapsed()) {
                        return;
                     }

                     if (this.savedSellPrice > 0L) {
                        mc.player.networkHandler.sendChatCommand("ah sell " + this.savedSellPrice);
                     }

                     this.resetState();
                     break;
                  default:
                     this.resetState();
               }
            }
         } else {
            this.resetState();
         }
      }
   }

   private void scanPage(GenericContainerScreenHandler var1) {
      int var2 = var1.getRows() * 9;
      long var3 = Long.MAX_VALUE;
      int var5 = 0;
      float var6 = Float.MAX_VALUE;
      long var7 = Long.MAX_VALUE;

      for (int var9 = 0; var9 < var2; var9++) {
         Slot var10 = var1.getSlot(var9);
         int var11 = getPrice(var10);
         if (var11 > 0 && (this.savedItem == null || var10.getStack().getItem() == this.savedItem)) {
            if (this.handEnchantComp != null) {
               ItemEnchantmentsComponent var12 = (ItemEnchantmentsComponent)var10.getStack().get(DataComponentTypes.ENCHANTMENTS);
               if (!this.enchantCompMatch(this.handEnchantComp, var12)) {
                  continue;
               }
            } else if (!this.handEnchants.isEmpty()) {
               try {
                  if (!this.enchantsMatch(this.handEnchants, getEnchantNames(var10.getStack()))) {
                     continue;
                  }
               } catch (Exception var16) {
                  continue;
               }
            }

            long var20 = (long)var11 / (long)Math.max(var10.getStack().getCount(), 1);
            if (this.handDurabilityPercent >= 0.0F) {
               float var14 = this.getDurabilityPercent(var10.getStack());
               float var15 = Math.abs(var14 - this.handDurabilityPercent);
               if (var15 < var6 || var15 == var6 && var20 < var7) {
                  var6 = var15;
                  var7 = var20;
               }

               if (var15 > 0.15F) {
                  continue;
               }
            }

            var5++;
            if (var20 < var3) {
               var3 = var20;
            }
         }
      }

      if (var5 == 0 && this.handDurabilityPercent >= 0.0F && var7 != Long.MAX_VALUE) {
         this.chat("§e[AH] Точной прочности нет, ближайшая (" + (int)(var6 * 100.0F) + "% разница)");
         var3 = var7;
         var5 = 1;
      }

      if (var5 != 0 && var3 != Long.MAX_VALUE) {
         long var18 = this.humanizePrice(this.applyPriceModifier(var3 * (long)this.savedItemCount));
         this.savedSellPrice = var18;
         float var19 = this.pricePercent.getValue();
         String var21 = var19 == 0.0F ? "" : String.format(" §7[рынок %s%.0f%%]", var19 > 0.0F ? "+" : "", var19);
         this.chat("§a[AH] Нашёл " + var5 + " лотов" + var21 + ". Продаю за §l$" + this.formatNumber(var18));
         this.closeRequested = false;
         this.setState(AuctionHelper.MoluchClient.CLOSE_AFTER_SCAN, this.humanDelay(140.0, 380.0));
      } else {
         boolean var17 = this.autoNextPage.getValue() && this.pagesScanned < this.maxPagesSetting.getValue().intValue() && this.findNextPageSlot(var1) != null;
         if (var17) {
            this.setState(AuctionHelper.MoluchClient.PRE_NEXT, this.reactionDelay());
         } else {
            this.finishNoLots();
         }
      }
   }

   private void finishNoLots() {
      this.chat("§c[AH] Нет подходящих лотов (просмотрено страниц: " + this.pagesScanned + ").");
      this.savedSellPrice = 0L;
      this.closeRequested = false;
      this.setState(AuctionHelper.MoluchClient.CLOSE_AFTER_SCAN, this.humanDelay(140.0, 380.0));
   }

   private void abortScreenGone() {
      this.chat("§7[AH] Аукцион закрыт, останавливаюсь.");
      this.resetState();
   }

   private void clickSlot(Slot var1) {
      GenericContainerScreen var2 = this.auctionScreen();
      if (var2 != null) {
         if (this.vanillaClick.getValue()) {
            try {
               ((HandledScreenAccessor)var2).invokeMouseClick(var1, var1.id, 0, SlotActionType.PICKUP);
               return;
            } catch (Throwable var4) {
            }
         }

         mc.interactionManager
            .clickSlot(((GenericContainerScreenHandler)var2.getScreenHandler()).syncId, var1.id, 0, SlotActionType.PICKUP, mc.player);
      }
   }

   private void aimCursor(Slot var1) {
      if (this.moveCursor.getValue() && !this.cursorControlLost) {
         if (mc.mouse != null && mc.getWindow() != null && mc.isWindowFocused()) {
            GenericContainerScreen var2 = this.auctionScreen();
            if (var2 != null) {
               double var3 = mc.mouse.getX();
               double var5 = mc.mouse.getY();
               if (!(this.lastSetCursorX >= 0.0) || !(Math.abs(var3 - this.lastSetCursorX) > 8.0) && !(Math.abs(var5 - this.lastSetCursorY) > 8.0)) {
                  HandledScreenAccessor var7 = (HandledScreenAccessor)var2;
                  int var8 = mc.getWindow().getScaleFactor();
                  double var9 = ((double)(var7.getScreenX() + var1.x + 8) + this.cursorOffsetX) * (double)var8;
                  double var11 = ((double)(var7.getScreenY() + var1.y + 8) + this.cursorOffsetY) * (double)var8;
                  double var13 = var9 - var3;
                  double var15 = var11 - var5;
                  if (!(Math.abs(var13) < 1.5) || !(Math.abs(var15) < 1.5)) {
                     double var17 = (double)RenderMathUtils.random(0.32, 0.55);
                     double var19 = var3 + var13 * var17 + (double)RenderMathUtils.random(-0.8, 0.8);
                     double var21 = var5 + var15 * var17 + (double)RenderMathUtils.random(-0.8, 0.8);
                     GLFW.glfwSetCursorPos(mc.getWindow().getHandle(), var19, var21);
                     this.lastSetCursorX = var19;
                     this.lastSetCursorY = var21;
                  }
               } else {
                  this.cursorControlLost = true;
               }
            }
         }
      }
   }

   private void setState(AuctionHelper.MoluchClient var1, long var2) {
      this.sellState = var1;
      this.stateStart = System.currentTimeMillis();
      this.stateDelay = Math.max(0L, var2);
   }

   private long elapsed() {
      return System.currentTimeMillis() - this.stateStart;
   }

   private boolean stateElapsed() {
      return this.elapsed() >= this.stateDelay;
   }

   private float profileScale() {
      if (this.profile.is("Быстро")) {
         return 0.55F;
      } else {
         return this.profile.is("Параноик") ? 1.85F : 1.0F;
      }
   }

   private long humanDelay(double var1, double var3) {
      double var5 = (double)this.profileScale();
      double var7 = var1 * var5;
      double var9 = var3 * var5;
      double var11 = (double)RenderMathUtils.randomGaussian(var7, var9);
      if (Math.random() < 0.07) {
         var11 += (double)RenderMathUtils.random(180.0, 640.0);
      }

      return (long)var11;
   }

   private long reactionDelay() {
      double var1 = this.profile.is("Ручной") ? (double)this.reactionMs.getValue().floatValue() : 380.0;
      double var3 = 1.0 + (double)Math.min(this.pagesScanned, 40) * 0.011;
      return (long)((double)this.humanDelay(var1 * 0.6, var1 * 1.7) * var3);
   }

   private long readDelay(boolean var1) {
      double var2 = this.profile.is("Ручной") ? (double)this.readPageMs.getValue().floatValue() : 480.0;
      if (var1) {
         var2 *= 1.35;
      }

      return this.humanDelay(var2 * 0.6, var2 * 1.65);
   }

   private long typingDelay(String var1) {
      double var2 = this.profile.is("Ручной") ? Math.max(3.0, (double)this.typeSpeed.getValue().floatValue()) : 10.0;
      double var4 = (double)var1.length() / var2 * 1000.0;
      return this.humanDelay(var4 * 0.75, var4 * 1.3) + this.humanDelay(110.0, 340.0);
   }

   private GenericContainerScreen auctionScreen() {
      return mc.currentScreen instanceof GenericContainerScreen var1 ? var1 : null;
   }

   private GenericContainerScreenHandler auctionHandler() {
      GenericContainerScreen var1 = this.auctionScreen();
      return var1 == null ? null : (GenericContainerScreenHandler)var1.getScreenHandler();
   }

   private void rememberPage(GenericContainerScreenHandler var1) {
      this.trackedSyncId = var1.syncId;
      this.trackedLotHash = this.lotHash(var1);
      this.trackedFullHash = this.containerHash(var1);
   }

   private int lotHash(GenericContainerScreenHandler var1) {
      int var2 = var1.getRows() * 9;
      int var3 = 1;

      for (int var4 = 0; var4 < var2; var4++) {
         Slot var5 = var1.getSlot(var4);
         int var6 = getPrice(var5);
         if (var6 > 0) {
            ItemStack var7 = var5.getStack();
            var3 = var3 * 31 + Objects.hash(var4, var7.getItem(), var7.getCount(), var6);
         }
      }

      return var3;
   }

   private int containerHash(GenericContainerScreenHandler var1) {
      int var2 = var1.getRows() * 9;
      int var3 = 1;

      for (int var4 = 0; var4 < var2; var4++) {
         Slot var5 = var1.getSlot(var4);
         ItemStack var6 = var5.getStack();
         int var7 = var6.isEmpty() ? 0 : Objects.hash(var6.getItem(), var6.getCount(), getPrice(var5));
         var3 = var3 * 31 + var7;
      }

      return var3;
   }

   public static boolean isAuctionScreen(String var0) {
      return var0 != null && !var0.isEmpty()
         ? var0.contains("Аукцион")
            || var0.contains("Auction")
            || var0.contains("Маркет")
            || var0.contains("Поиск:")
            || var0.contains("П:")
            || var0.contains("ꈁꀀꈂꌲꈂꀁ")
            || var0.startsWith("0A2z")
         : false;
   }

   public void prepareLotAnimation(Screen var1, ScreenHandler var2) {
      if (this.animScreen != var1) {
         this.animScreen = var1;
         this.lotSignatures.clear();
         this.lotChangedAt.clear();
         this.animContainerSlots = var2 instanceof GenericContainerScreenHandler var3 ? var3.getRows() * 9 : 0;
      }
   }

   public Float lotProgress(Slot var1) {
      if (this.animContainerSlots > 0 && var1.id < this.animContainerSlots) {
         ItemStack var2 = var1.getStack();
         int var3 = var2.isEmpty() ? 0 : Objects.hash(var2.getItem(), var2.getCount());
         Integer var4 = this.lotSignatures.get(var1.id);
         long var5 = System.currentTimeMillis();
         if (var4 == null || var4 != var3) {
            this.lotSignatures.put(var1.id, var3);
            this.lotChangedAt.put(var1.id, var5);
         }

         if (var2.isEmpty()) {
            return null;
         } else {
            long var7 = this.lotChangedAt.getOrDefault(var1.id, var5);
            long var9 = (long)(var1.id / 9 + var1.id % 9) * 14L;
            float var11 = (float)(var5 - var7 - var9) / 280.0F;
            return MathHelper.clamp(var11, 0.0F, 1.0F);
         }
      } else {
         return null;
      }
   }

   public void drawAnimatedLot(DrawContext var1, Slot var2, int var3, float var4) {
      float var5 = 1.0F - (1.0F - var4) * (1.0F - var4) * (1.0F - var4);
      float var6 = 1.0F - var5;
      ItemStack var7 = var2.getStack();
      int var8 = var2.x;
      int var9 = var2.y;
      float var10 = (float)var8 + 8.0F;
      float var11 = (float)var9 + 8.0F;
      Matrix3x2fStack var12 = var1.getMatrices();
      var12.pushMatrix();
      var12.translate(var10 + var6 * var6 * 16.0F, var11 - var6 * 5.0F);
      var12.rotate(var6 * 0.5F);
      var12.scale(0.55F + 0.45F * var5, 0.55F + 0.45F * var5);
      var12.translate(-var10, -var11);
      var1.drawItem(var7, var8, var9);
      var12.popMatrix();
      var1.drawStackOverlay(mc.textRenderer, var7, var8, var9);
      int var13 = (int)((1.0F - var5) * 130.0F);
      if (var13 > 4) {
         var1.fill(var8, var9, var8 + 16, var9 + 16, var13 << 24);
      }

      if (var3 > 0) {
         this.renderSlot(var1, var2, var3);
      }
   }

   public void renderSlot(DrawContext var1, Slot var2, int var3) {
      int var4 = switch (var3) {
         case 1 -> 1616248661;
         case 2 -> 1627389781;
         default -> 1627367936;
      };

      int var5 = switch (var3) {
         case 1 -> -16720640;
         case 2 -> -2237184;
         default -> -30720;
      };
      int var6 = var2.x;
      int var7 = var2.y;
      var1.fill(var6, var7, var6 + 16, var7 + 16, var4);
      var1.fill(var6, var7, var6 + 16, var7 + 1, var5);
      var1.fill(var6, var7 + 15, var6 + 16, var7 + 16, var5);
      var1.fill(var6, var7, var6 + 1, var7 + 16, var5);
      var1.fill(var6 + 15, var7, var6 + 16, var7 + 16, var5);
   }

   public static int getPrice(Slot var0) {
      if (!var0.hasStack()) {
         return 0;
      } else {
         LoreComponent var1 = (LoreComponent)var0.getStack().getComponents().get(DataComponentTypes.LORE);
         if (var1 == null) {
            return 0;
         } else {
            for (Text var3 : var1.lines()) {
               String var4 = var3.getString();
               if (var4.contains("$") || var4.toLowerCase().contains("цена")) {
                  String var5 = var4.replaceAll("[^0-9]", "");
                  if (!var5.isEmpty()) {
                     try {
                        return Integer.parseInt(var5);
                     } catch (NumberFormatException var7) {
                     }
                  }
               }
            }

            return 0;
         }
      }
   }

   private long applyPriceModifier(long var1) {
      if (var1 <= 0L) {
         return var1;
      } else {
         float var3 = this.pricePercent.getValue();
         return var3 == 0.0F ? var1 : Math.max(1L, Math.round((double)var1 * (1.0 + (double)var3 / 100.0)));
      }
   }

   private long humanizePrice(long var1) {
      if (var1 <= 0L) {
         return 1L;
      } else if (!this.priceJitter.getValue()) {
         return this.roundPrice(var1);
      } else {
         double var3 = (double)this.jitterPercent.getValue().floatValue() / 100.0;
         long var5 = Math.max(1L, var1 + (long)Math.round((float)var1 * RenderMathUtils.random(-var3, var3)));
         long var7 = this.pickRoundStep(var5);
         long var9 = Math.max(var7, Math.round((double)var5 / (double)var7) * var7);
         if (var9 > 1000L && Math.random() < 0.22) {
            var9 -= (long)RenderMathUtils.randomInt(1, 9);
         }

         return Math.max(1L, var9);
      }
   }

   private long pickRoundStep(long var1) {
      long var3 = Math.max(1L, var1 / 200L);
      long[] var5 = new long[]{10000L, 5000L, 1000L, 500L, 100L, 50L, 10L, 5L, 1L};
      ArrayList var6 = new ArrayList();

      for (long var10 : var5) {
         if (var10 <= var3) {
            var6.add(var10);
         }
      }

      if (var6.isEmpty()) {
         return 1L;
      } else {
         int var12 = (int)(Math.pow(Math.random(), 1.6) * (double)var6.size());
         return (Long)var6.get(Math.min(var12, var6.size() - 1));
      }
   }

   private long roundPrice(long var1) {
      if (var1 <= 0L) {
         return 1L;
      } else if (var1 >= 1000L) {
         long var3 = var1 / 1000L;
         return var1 % 1000L >= 500L ? var3 * 1000L + 500L : var3 * 1000L;
      } else {
         return var1 / 10L * 10L;
      }
   }

   public static List<String> getEnchantNames(ItemStack var0) {
      ArrayList var1 = new ArrayList();
      if (var0 != null && !var0.isEmpty()) {
         LoreComponent var2 = (LoreComponent)var0.getComponents().get(DataComponentTypes.LORE);
         if (var2 == null) {
            return var1;
         } else {
            for (Text var4 : var2.lines()) {
               String var5 = var4.getString().trim();
               if (!var5.isEmpty()
                  && !var5.contains("$")
                  && !var5.toLowerCase().contains("цена")
                  && !var5.contains("Продавец")
                  && !var5.contains("Истекает")
                  && !var5.contains("Нажмите")
                  && !var5.contains("Починка")
                  && (var5.matches(".*[IVX1-9]+$") || isKnownEnchant(var5))) {
                  var1.add(var5);
               }
            }

            return var1;
         }
      } else {
         return var1;
      }
   }

   private static boolean isKnownEnchant(String var0) {
      return var0.contains("Острота")
         || var0.contains("Эффективность")
         || var0.contains("Прочность")
         || var0.contains("Удача")
         || var0.contains("Добыча")
         || var0.contains("Небесная кара")
         || var0.contains("Заговор огня")
         || var0.contains("Бич")
         || var0.contains("Разящий")
         || var0.contains("Вампиризм")
         || var0.contains("Окисление")
         || var0.contains("Яд")
         || var0.contains("Детекция")
         || var0.contains("Бульдозер")
         || var0.contains("Магнит")
         || var0.contains("Авто-Плавка")
         || var0.contains("Паутина")
         || var0.contains("Пингер")
         || var0.contains("Опытный")
         || var0.contains("Шёлковое")
         || var0.contains("Шелковое")
         || var0.contains("Подводная")
         || var0.contains("Защита")
         || var0.contains("Отделка")
         || var0.contains("Улучшение")
         || var0.contains("Шипы")
         || var0.contains("Легкость")
         || var0.contains("Книга");
   }

   private boolean enchantCompMatch(ItemEnchantmentsComponent var1, ItemEnchantmentsComponent var2) {
      if (var2 != null && !var2.isEmpty()) {
         for (RegistryEntry var4 : var1.getEnchantments()) {
            if (var1.getLevel(var4) != var2.getLevel(var4)) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private boolean enchantsMatch(List<String> var1, List<String> var2) {
      if (var1.isEmpty()) {
         return true;
      } else if (var2.isEmpty()) {
         return false;
      } else {
         for (String var4 : var1) {
            String var5 = this.extractBase(var4);
            int var6 = this.extractLevel(var4);
            boolean var7 = false;

            for (String var9 : var2) {
               if ((this.extractBase(var9).contains(var5) || var5.contains(this.extractBase(var9))) && this.extractLevel(var9) == var6) {
                  var7 = true;
                  break;
               }
            }

            if (!var7) {
               return false;
            }
         }

         return true;
      }
   }

   private String extractBase(String var1) {
      return var1.replaceAll("\\s+[IVX0-9]+$", "").trim();
   }

   private int extractLevel(String var1) {
      String var2 = var1.trim();
      int var3 = var2.lastIndexOf(32);
      if (var3 == -1) {
         return 1;
      } else {
         String var4 = var2.substring(var3 + 1);
         int var5 = this.parseRoman(var4);
         if (var5 > 0) {
            return var5;
         } else {
            try {
               return Integer.parseInt(var4);
            } catch (NumberFormatException var7) {
               return 1;
            }
         }
      }
   }

   private int parseRoman(String var1) {
      return switch (var1) {
         case "I" -> 1;
         case "II" -> 2;
         case "III" -> 3;
         case "IV" -> 4;
         case "V" -> 5;
         case "VI" -> 6;
         case "VII" -> 7;
         case "VIII" -> 8;
         case "IX" -> 9;
         case "X" -> 10;
         case "XI" -> 11;
         case "XII" -> 12;
         case "XIII" -> 13;
         case "XIV" -> 14;
         case "XV" -> 15;
         default -> 0;
      };
   }

   private String cleanItemName(String var1) {
      if (var1 != null && !var1.isEmpty()) {
         var1 = var1.replaceAll("§.", "");
         StringBuilder var2 = new StringBuilder();

         for (char var6 : var1.toCharArray()) {
            if (Character.isLetterOrDigit(var6) || var6 == ' ' || var6 == '-' || var6 == '\'' || var6 == '_') {
               var2.append(var6);
            }
         }

         return var2.toString()
            .trim()
            .replace("Пузырёк опыта 15 Ур", "Пузырек с уровнем 15")
            .replace("Пузырёк опыта 30 Ур", "Пузырек с уровнем 30")
            .replace("Пузырёк опыта 45 Ур", "Пузырек с уровнем 45")
            .replace("Пузырёк опыта 50 Ур", "Пузырек с уровнем 50")
            .replace("xxx", "")
            .replace("TNT - TIER WHITE", "Таер вайт")
            .replace("TNT - TIER BLACK", "Таер блэк")
            .replace("Динамит", "Динамит обычный")
            .replace("Яйцо призыва крестьянина-зомби", "яйцо зомби-крестьянина")
            .replace("Снежок заморозка", "Снежок заморозка");
      } else {
         return "";
      }
   }

   private float getDurabilityPercent(ItemStack var1) {
      Integer var2 = (Integer)var1.get(DataComponentTypes.DAMAGE);
      Integer var3 = (Integer)var1.get(DataComponentTypes.MAX_DAMAGE);
      return var2 != null && var3 != null && var3 != 0 ? (float)(var3 - var2) / (float)var3.intValue() : 1.0F;
   }

   private boolean hasMending(ItemStack var1) {
      ItemEnchantmentsComponent var2 = (ItemEnchantmentsComponent)var1.get(DataComponentTypes.ENCHANTMENTS);
      if (var2 != null && !var2.isEmpty()) {
         for (RegistryEntry var4 : var2.getEnchantments()) {
            if (var4.getIdAsString().contains("mending")) {
               return true;
            }
         }
      }

      LoreComponent var6 = (LoreComponent)var1.getComponents().get(DataComponentTypes.LORE);
      if (var6 != null) {
         for (Text var5 : var6.lines()) {
            if (var5.getString().contains("Починка")) {
               return true;
            }
         }
      }

      return false;
   }

   private Slot findNextPageSlot(GenericContainerScreenHandler var1) {
      int var2 = var1.getRows() * 9;
      int var3 = Math.max(0, var2 - 9);

      for (int var4 = var3; var4 < var2; var4++) {
         Slot var5 = var1.getSlot(var4);
         if (var5.hasStack()) {
            String var6 = var5.getStack().getName().getString().replaceAll("§.", "");
            if (var6.contains("Следующая страница")) {
               return var5;
            }
         }
      }

      return null;
   }

   private String formatNumber(long var1) {
      return String.format("%,d", var1).replace(',', '.');
   }

   private void actionbar(String var1) {
      ChatMessageUtils.addChatMessage(var1);
   }

   private void chat(String var1) {
      ChatMessageUtils.addChatMessage(var1);
   }

   private void resetState() {
      this.sellState = AuctionHelper.MoluchClient.IDLE;
      this.stateStart = 0L;
      this.stateDelay = 0L;
      this.runStart = 0L;
      this.closeRequested = false;
      this.trackedSyncId = -1;
      this.trackedLotHash = 0;
      this.trackedFullHash = 0;
      this.clickedSyncId = -1;
      this.clickedLotHash = 0;
      this.clickedFullHash = 0;
      this.savedItemName = "";
      this.savedItemCount = 1;
      this.savedSellPrice = 0L;
      this.handEnchants.clear();
      this.handEnchantComp = null;
      this.handDurabilityPercent = -1.0F;
      this.savedItem = null;
      this.pagesScanned = 0;
      this.pagesUntilPause = 0;
      this.cursorControlLost = false;
      this.lastSetCursorX = this.lastSetCursorY = -1.0;
      this.cursorOffsetX = (double)RenderMathUtils.random(-3.2, 3.2);
      this.cursorOffsetY = (double)RenderMathUtils.random(-3.2, 3.2);
      this.lotSignatures.clear();
      this.lotChangedAt.clear();
   }

   @Override
   public void onDisable() {
      this.resetState();
      super.onDisable();
   }

   @Environment(EnvType.CLIENT)
   static enum MoluchClient {
      IDLE,
      CLOSE_BEFORE_SEARCH,
      TYPE_SEARCH,
      WAIT_OPEN,
      SETTLE,
      SCAN,
      PRE_NEXT,
      CLICK_NEXT,
      AWAIT_PAGE,
      LONG_PAUSE,
      CLOSE_AFTER_SCAN,
      TYPE_SELL;
   }
}

