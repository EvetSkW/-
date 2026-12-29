package ru.white.module.impl.player;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.MultiBoolSetting;
import ru.white.utils.PotionUsageTracker;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;

import java.util.ArrayList;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;

@ModuleInfoAnnotation(
   name = "Use World Tracker",
   desc = "Кулдауны хилок всех игроков в мире прямо над ником",
   category = ModuleCategory.PLAYER
)
@Environment(EnvType.CLIENT)
public class WorldUseTrackerModule extends Module {
   private static final float FONT_SIZE = 6.0F;
   private static final float PADDING = 3.5F;
   private static final float GAP = 4.0F;
   private static final float ROW_H = 12.0F;
   public final MultiBoolSetting items = new MultiBoolSetting(
      this,
      "Предметы",
      new BoolSetting(PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.NOTCH.label, true),
      new BoolSetting(PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.GAPPLE.label, true),
      new BoolSetting(PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.HEAL.label, true),
      new BoolSetting(PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.NAUSEA.label, true),
      new BoolSetting(PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.CHORUS.label, true),
      new BoolSetting(PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.KELP.label, false),
      new BoolSetting(PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.SCRAP.label, false)
   );
   public final BoolSetting names = new BoolSetting(this, "Названия", true);
   public final BoolSetting background = new BoolSetting(this, "Фон", true);
   public final BoolSetting blur = new BoolSetting(this, "Блюр фон", true)
      .setVisible(() -> this.background.getValue());
   public final BoolSetting debug = new BoolSetting(this, "Логи детекта", false)
      .onAction(() -> PotionUsageTracker.debug = get().debug.getValue());

   public static WorldUseTrackerModule get() {
      return ModuleRegistry.get(WorldUseTrackerModule.class);
   }

   @PriorityAnnotation
   public void onUpdate(TickEvent var1) {
      PotionUsageTracker.tick(var1);
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      PotionUsageTracker.clear();
   }

   @Override
   protected void onDisable() {
      PotionUsageTracker.debug = false;
   }

   @Override
   protected void onEnable() {
      PotionUsageTracker.debug = this.debug.getValue();
   }

   public void render(GuiGraphicsExtractor var1, Player var2, float var3, float var4) {
      if (this.isEnabled()) {
         ArrayList<PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli> var5 = new ArrayList<>();

         for (PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli var7 : PotionUsageTracker.of(
               var2.getUUID()
            )
            .keySet()) {
            if (this.items.getValue(var7.label)) {
               var5.add(var7);
            }
         }

         if (!var5.isEmpty()) {
            FontHelper var17 = FontRegistry.sf_regular;
            ArrayList<String> var18 = new ArrayList<>();
            ArrayList<String> var8 = new ArrayList<>();
            float var9 = 3.0F;

            for (PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli var11 : var5) {
               String var12 = this.names.getValue() ? var11.label + " " : "";
               String var13 = PotionUsageTracker.format(PotionUsageTracker.remaining(var2.getUUID(), var11));
               var18.add(var12);
               var8.add(var13);
               var9 += var17.getWidth(var12, 6.0F) + var17.getWidth(var13, 6.0F) + 4.0F;
            }

            float var19 = var3 - var9 / 2.0F;
            float var20 = var4 - 12.0F - 2.0F;
            if (this.background.getValue() && this.blur.getValue()) {
               DrawUtils.Blur.blur(
                  var19, var20, var9, 12.0F, 1.0F, 4.0F, ColorUtils.multAlpha(ColorUtils.getColor(0), 0.2F)
               );
            } else if (this.background.getValue()) {
               DrawUtils.Shape.rect(
                  var19, var20, var9, 12.0F, ColorUtils.multAlpha(ColorUtils.getColor(0), 0.4F), 4.0F
               );
            }

            MoluchClient.get().render2D().flushAll();
            float var21 = var19 + 3.5F;
            float var22 = var20 + 6.0F - 3.65F;

            for (int var14 = 0; var14 < var5.size(); var14++) {
               String var15 = (String)var18.get(var14);
               String var16 = (String)var8.get(var14);
               if (!var15.isEmpty()) {
                  var17.draw(var15, var21, var22, 6.0F, ColorUtils.getColor(220));
                  var21 += var17.getWidth(var15, 6.0F);
               }

               var17.draw(var16, var21, var22, 6.0F, ColorUtils.client());
               var21 += var17.getWidth(var16, 6.0F) + 4.0F;
            }
         }
      }
   }
}

