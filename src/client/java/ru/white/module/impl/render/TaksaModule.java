package ru.white.module.impl.render;

import ru.white.manager.CatCompanionController;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.module.impl.combat.AttackAura;
import ru.white.utils.render.PetModelRenderer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

@ModuleInfoAnnotation(
        name = "Taksa",
        desc = "Такса-компаньон, следующая за игроком",
        category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class TaksaModule extends Module {
   public final FloatSetting scale = new FloatSetting(this, "Масштаб", 1.0F, 0.4F, 2.0F, 0.05F);
   public final ModeSetting followPos = new ModeSetting(this, "Где идёт питомец", "Сзади", "Слева", "Справа");
   public final FloatSetting followDistance = new FloatSetting(this, "Дистанция следования", 1.6F, 0.8F, 4.0F, 0.1F);
   public final FloatSetting stuckTeleport = new FloatSetting(this, "Телепорт если далеко, сек", 10.0F, 0.0F, 30.0F, 1.0F);
   public final BoolSetting attackMode = new BoolSetting(this, "Режим атаки", false);

   private final BufferAllocator allocator = new BufferAllocator(65536);
   private final PetModelRenderer model = new PetModelRenderer();
   private CatCompanionController brain;
   private ClientPlayerEntity lastPlayer;
   private ClientWorld lastWorld;

   protected Identifier getPetTexture() {
      return Identifier.of("client", "textures/taksa.png");
   }

   @Override
   protected void onEnable() {
      this.brain = null;
      this.lastPlayer = null;
      this.lastWorld = null;
   }

   @Override
   protected void onDisable() {
      this.brain = null;
      this.lastPlayer = null;
      this.lastWorld = null;
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (mc.player != null && mc.world != null) {
         if (this.brain == null || this.lastPlayer != mc.player || this.lastWorld != mc.world) {
            this.lastPlayer = mc.player;
            this.lastWorld = mc.world;
            this.brain = new CatCompanionController();
            this.brain.setEntity(mc.player);
         }

         LivingEntity var2 = null;
         if (this.hasAttackMode()) {
            AttackAura var3 = AttackAura.get();
            if (this.attackMode.getValue() && var3 != null && var3.isEnabled()) {
               var2 = AttackAura.target;
            }
         }

         this.brain.setFollowPosition(this.followPos.getValue());
         this.brain.setFollowDistance(this.followDistance.getValue().doubleValue());
         this.brain.setStuckTeleportSeconds(this.stuckTeleport.getValue().doubleValue());
         this.brain.setAttackTarget(var2);
         this.brain.setHugTarget(this.hugsTarget());
         this.brain.setOrbitTarget(this.orbitsTarget());
         this.brain.setPounceTarget(this.pouncesTarget());
         this.brain.onUpdate(this.getPetType().equals("Сова"), this.getTeleportDistance());
      } else {
         this.brain = null;
         this.lastPlayer = null;
         this.lastWorld = null;
      }
   }

   @PriorityAnnotation
   public void onRender3D(WorldRenderEvent var1) {
      if (mc.player != null && mc.world != null && this.brain != null) {
         float var2 = var1.getTickDelta();
         Vec3d var3 = this.brain.getPos(var2);
         if (var3 != null && var3.lengthSquared() > 1.0E-6) {
            Vec3d var4 = mc.gameRenderer.getCamera().getCameraPos();
            Vec3d var5 = var3.subtract(var4);
            MatrixStack var6 = var1.getMatrixStack();
            Immediate var7 = VertexConsumerProvider.immediate(this.allocator);
            var6.push();
            var6.translate(var5.x, var5.y, var5.z);
            var6.scale(this.scale.getValue(), this.scale.getValue(), this.scale.getValue());
            this.model.setPet(this.getPetType(), this.getPetTexture());
            this.model.setRotationAngles((float)mc.player.age + var2, this.brain);
            this.model.render(var6, var7, 15728880);
            var7.draw();
            var6.pop();
         }
      }
   }

   protected String getPetType() {
      return "Такса";
   }

   protected boolean hasAttackMode() {
      return true;
   }

   protected boolean hugsTarget() {
      return false;
   }

   protected boolean orbitsTarget() {
      return false;
   }

   protected boolean pouncesTarget() {
      return false;
   }

   protected double getTeleportDistance() {
      return 20.0;
   }
}