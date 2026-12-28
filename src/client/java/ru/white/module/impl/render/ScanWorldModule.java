package ru.white.module.impl.render;

import ru.white.manager.event_impl.AttackTargetEvent;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.PacketEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ColorSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.shader.ScanWorldRenderer;

import java.awt.Color;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

@ModuleInfoAnnotation(
   name = "Scan World",
   category = ModuleCategory.RENDER,
   desc = "Сканирующая волна по миру"
)
@Environment(EnvType.CLIENT)
public class ScanWorldModule extends Module {
   public ModeSetting typeColor = new ModeSetting(this, "Режим цвета", "Тема", "Свой");
   public ColorSetting tintColor = new ColorSetting(this, "Цвет", -11477761).setVisible(() -> this.typeColor.is("Свой"));
   public BoolSetting periodic = new BoolSetting(this, "Периодически", true);
   public FloatSetting interval = new FloatSetting(this, "Интервал", 3.0F, 1.0F, 15.0F, 0.5F)
      .setVisible(() -> this.periodic.getValue());
   public BoolSetting onTotem = new BoolSetting(this, "При тотеме", true);
   public BoolSetting onKill = new BoolSetting(this, "При убийстве", true);
   public FloatSetting duration = new FloatSetting(this, "Длительность", 2.5F, 0.5F, 8.0F, 0.1F);
   public FloatSetting width = new FloatSetting(this, "Ширина", 10.0F, 1.0F, 32.0F, 1.0F);
   public FloatSetting maxRadius = new FloatSetting(this, "Радиус", 80.0F, 10.0F, 256.0F, 2.0F);
   private static final byte DEATH_STATUS = 3;
   private static final byte TOTEM_STATUS = 35;
   private static final long KILL_WINDOW_MS = 6500L;
   private long lastTriggerTime;
   private int lastTargetId = -1;
   private long lastAttackTime;

   public int getColor() {
      return this.typeColor.is("Тема") ? ColorUtils.getClientColor1(1) : this.tintColor.getValue();
   }

   @Override
   protected void onEnable() {
      this.lastTargetId = -1;
      if (mc.player != null) {
         this.lastTriggerTime = System.currentTimeMillis();
         ScanWorldRenderer.getInstance().startScan(mc.player.position());
      }
   }

   @Override
   protected void onDisable() {
      ScanWorldRenderer.getInstance().stopScan();
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      this.lastTargetId = -1;
      ScanWorldRenderer.getInstance().stopScan();
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (mc.player != null && mc.level != null) {
         if (this.periodic.getValue()) {
            long var2 = System.currentTimeMillis();
            long var4 = (long)(this.interval.getValue() * 1000.0F);
            if (var2 - this.lastTriggerTime >= var4) {
               Vec3 var6 = mc.player.position();
               ScanWorldRenderer.getInstance().startScan(var6);
               this.lastTriggerTime = var2;
            }
         }
      }
   }

   @PriorityAnnotation
   public void onAttack(AttackTargetEvent var1) {
      if (var1.getTarget() instanceof LivingEntity var2 && var2 != mc.player) {
         this.lastTargetId = var2.getId();
         this.lastAttackTime = System.currentTimeMillis();
         return;
      }
   }

   @PriorityAnnotation
   public void onPacket(PacketEvent var1) {
      if (var1.getPacket() instanceof ClientboundEntityEventPacket var2) {
         if (mc.level != null) {
            if (var2.getEventId() == 35 && this.onTotem.getValue()) {
               Entity var6 = var2.getEntity(mc.level);
               if (var6 == null) {
                  return;
               }

               ScanWorldRenderer.getInstance().startScan(var6.position());
            } else if (var2.getEventId() == 3 && this.onKill.getValue()) {
               if (!(var2.getEntity(mc.level) instanceof LivingEntity var4)) {
                  return;
               }

               if (var4.getId() != this.lastTargetId) {
                  return;
               }

               if (System.currentTimeMillis() - this.lastAttackTime > 6500L) {
                  return;
               }

               this.lastTargetId = -1;
               ScanWorldRenderer.getInstance().startScan(var4.position());
            }
         }
      }
   }

   @PriorityAnnotation
   public void onRender3D(WorldRenderEvent var1) {
      if (mc.player != null && mc.level != null) {
         int var2 = this.getColor();
         int var3 = var2 >> 16 & 0xFF;
         int var4 = var2 >> 8 & 0xFF;
         int var5 = var2 & 0xFF;
         ScanWorldRenderer var6 = ScanWorldRenderer.getInstance();
         var6.setDuration(this.duration.getValue());
         var6.setWidth(this.width.getValue());
         var6.setMaxRadius(this.maxRadius.getValue());
         var6.setOuterColor(new Color(var3, var4, var5, 90));
         var6.setMidColor(new Color(var3, var4, var5, 90));
         var6.setInnerColor(new Color(var3, var4, var5, 180));
         var6.setScanlineColor(new Color(var3, var4, var5, 90));
         var6.render(
            var1.getMatrixStack().last().pose(),
            ru.white.utils.math.ProjectionUtils.getProjectionMatrix(((Integer)mc.options.fov().get()).floatValue())
         );
      }
   }
}
