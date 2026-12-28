package ru.white.module.impl.utils;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.PacketEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.impl.render.CustomParticles;
import ru.white.module.impl.render.TotemGhost;
import ru.white.utils.math.RenderMathUtils;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.CaveSpiderEntity;
import net.minecraft.entity.mob.DrownedEntity;
import net.minecraft.entity.mob.EndermiteEntity;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.mob.PhantomEntity;
import net.minecraft.entity.mob.SilverfishEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.StrayEntity;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.entity.mob.ZoglinEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.mob.ZombieHorseEntity;
import net.minecraft.entity.mob.ZombieVillagerEntity;
import net.minecraft.entity.passive.BeeEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket.Handler;
import net.minecraft.network.packet.s2c.play.ExplosionS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;

@ModuleInfoAnnotation(
   name = "Fake Player",
   desc = "Создает фейк игрока [Бан на SP / HW]",
   category = ModuleCategory.OTHER
)
@Environment(EnvType.CLIENT)
public class FakePlayerModule extends Module implements Handler {
   public static OtherClientPlayerEntity fakePlayer;
   private int fakeRegenTicks = 0;
   private long lastSoundTime = 0L;

   @PriorityAnnotation
   public void onRender(WorldRenderEvent var1) {
      if (mc.player != null && mc.world != null && fakePlayer != null) {
         fakePlayer.setYaw(0.0F);
         fakePlayer.setPitch(0.0F);
         fakePlayer.setHeadYaw(0.0F);
         fakePlayer.setBodyYaw(0.0F);
         fakePlayer.setMainArm(mc.player.getMainArm());
         if (this.fakeRegenTicks > 0) {
            this.fakeRegenTicks--;
            if (this.fakeRegenTicks % 20 == 0) {
               fakePlayer.setHealth(Math.min(fakePlayer.getHealth() + 1.0F, 20.0F));
            }
         }
      }
   }

   @PriorityAnnotation
   public void onPacket(PacketEvent var1) {
      if (mc.player != null && mc.world != null && fakePlayer != null) {
         if (var1.isSend()) {
            if (var1.getPacket() instanceof PlayerInteractEntityC2SPacket var2 && mc.crosshairTarget instanceof EntityHitResult var6) {
               Entity var8 = var6.getEntity();
               if (var8 != null && var8.getId() == fakePlayer.getId()) {
                  var2.handle(this);
               }
            }

            if (var1.getPacket() instanceof ExplosionS2CPacket var5) {
               this.handleExplosion(var5);
            }
         }
      }
   }

   public void attack() {
      this.handleAttack();
   }

   public void interact(Hand var1) {
   }

   public void interactAt(Hand var1, Vec3d var2) {
   }

   private void handleAttack() {
      if (!(mc.player.squaredDistanceTo(fakePlayer) > 36.0)) {
         float var1 = this.calculateDamage(mc.player, fakePlayer);
         long var2 = System.currentTimeMillis();
         if (var2 - this.lastSoundTime >= 100L) {
            boolean var4 = mc.player.getVelocity().y < -0.08 && !mc.player.isOnGround() && !mc.player.isSprinting();
            mc.player.playSound(var4 ? SoundEvents.ENTITY_PLAYER_ATTACK_CRIT : SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.0F, 1.0F);
            this.lastSoundTime = var2;
         }

         this.applyFakeDamage(fakePlayer, var1);
      }
   }

   private float calculateDamage(PlayerEntity var1, LivingEntity var2) {
      ItemStack var3 = var1.getMainHandStack();
      double var4 = var1.getAttributeValue(EntityAttributes.ATTACK_DAMAGE);
      float var6 = var1.getAttackCooldownProgress(0.5F);
      float var7 = (float)(var4 * (double)(0.2F + var6 * var6 * 0.8F));
      boolean var8 = var1.getVelocity().y < -0.08 && !var1.isOnGround() && !var1.isSprinting();
      if (var8) {
         var7 *= 1.5F;
      }

      DynamicRegistryManager var9 = var1.getEntityWorld().getRegistryManager();
      Registry<Enchantment> var10 = var9.getOrThrow(RegistryKeys.ENCHANTMENT);
      int var11 = var10.getEntry(Enchantments.SHARPNESS.getValue()).map(var1x -> (int)EnchantmentHelper.getLevel((RegistryEntry<Enchantment>)var1x, var3)).orElse(0);
      if (var11 > 0) {
         float var12 = 0.5F + 0.5F * (float)var11;
         var7 += var12;
      }

      int var15 = var10.getEntry(Enchantments.SMITE.getValue()).map(var1x -> (int)EnchantmentHelper.getLevel((RegistryEntry<Enchantment>)var1x, var3)).orElse(0);
      if (var15 > 0 && this.isUndead(var2)) {
         float var13 = 2.5F * (float)var15;
         var7 += var13;
      }

      int var16 = var10.getEntry(Enchantments.BANE_OF_ARTHROPODS.getValue()).map(var1x -> (int)EnchantmentHelper.getLevel((RegistryEntry<Enchantment>)var1x, var3)).orElse(0);
      if (var16 > 0 && this.isArthropod(var2)) {
         float var14 = 2.5F * (float)var16;
         var7 += var14;
      }

      return var7;
   }

   private boolean isUndead(Entity var1) {
      return var1 instanceof ZombieEntity
         || var1 instanceof SkeletonEntity
         || var1 instanceof WitherSkeletonEntity
         || var1 instanceof WitherEntity
         || var1 instanceof ZoglinEntity
         || var1 instanceof ZombieHorseEntity
         || var1 instanceof ZombieVillagerEntity
         || var1 instanceof HuskEntity
         || var1 instanceof StrayEntity
         || var1 instanceof DrownedEntity
         || var1 instanceof PhantomEntity;
   }

   private boolean isArthropod(Entity var1) {
      return var1 instanceof SpiderEntity
         || var1 instanceof CaveSpiderEntity
         || var1 instanceof SilverfishEntity
         || var1 instanceof EndermiteEntity
         || var1 instanceof BeeEntity;
   }

   private void applyFakeDamage(OtherClientPlayerEntity var1, float var2) {
      float var3 = var1.getAbsorptionAmount();
      if (var3 > 0.0F) {
         float var4 = Math.min(var3, var2);
         var1.setAbsorptionAmount(var3 - var4);
         var2 -= var4;
      }

      if (var2 > 0.0F) {
         float var6 = var1.getHealth();
         float var5 = Math.max(var1.getHealth() - var2, 0.5F);
         var1.setHealth(var5);
      }

      var1.hurtTime = 10;
      var1.timeUntilRegen = 10;
      if (!var1.hasStatusEffect(StatusEffects.REGENERATION) || var1.getStatusEffect(StatusEffects.REGENERATION).getDuration() < 100) {
         var1.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 900, 1));
      }

      if (!var1.hasStatusEffect(StatusEffects.ABSORPTION) || var1.getStatusEffect(StatusEffects.ABSORPTION).getDuration() < 20) {
         var1.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 100, 1));
      }

      if (var1.getHealth() <= 1.0F && var1.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
         this.triggerTotem(var1);
      }
   }

   private void triggerTotem(OtherClientPlayerEntity var1) {
      mc.player.playSound(SoundEvents.ITEM_TOTEM_USE, 1.0F, 1.0F);
      TotemGhost var2 = MoluchClient.get().moduleManager().get(TotemGhost.class);
      if (var2 != null) {
         var2.spawnGhost(var1);
      }

      CustomParticles var3 = MoluchClient.get()
         .moduleManager()
         .get(CustomParticles.class);
      if (var3.totem.getValue()) {
         for (int var4 = 0; (float)var4 < var3.onTtSizs.getValue(); var4++) {
            double var5 = RenderMathUtils.randomValue(0.0, Math.PI * 2);
            double var7 = RenderMathUtils.randomValue(2.5, 4.0);
            double var9 = Math.cos(var5) * var7;
            double var11 = Math.sin(var5) * var7;
            double var13 = RenderMathUtils.randomValue(0.0, (double)(var1.getHeight() / 2.0F));
            var3.spawnParticleTotem(
               var3.totemParticles,
               new Vec3d(
                  var1.getX() + RenderMathUtils.randomValue(-0.2, 0.2),
                  var1.getY() + (double)RenderMathUtils.randomValue(0.1F, var1.getHeight()),
                  var1.getZ() + RenderMathUtils.randomValue(-0.2, 0.2)
               ),
               new Vec3d(var9, var13, var11)
            );
         }
      } else {
         mc.particleManager.addEmitter(var1, ParticleTypes.TOTEM_OF_UNDYING, 30);
      }

      var1.clearStatusEffects();
      var1.setHealth(4.0F);
      var1.setAbsorptionAmount(12.0F);
      this.fakeRegenTicks = 1400;
   }

   private void handleExplosion(ExplosionS2CPacket var1) {
      Vec3d var2 = var1.center();
      double var3 = fakePlayer.getEntityPos().distanceTo(var2);
      if (!(var3 > 11.0)) {
         float var5 = (float)((1.0 - var3 / 11.0) * 12.0);
         this.applyFakeDamage(fakePlayer, var5);
         mc.player.playSound((SoundEvent)SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 0.7F, 1.0F);
      }
   }

   public void onToggled(boolean var1) {
      if (mc.player != null && mc.world != null) {
         if (!var1) {
            if (fakePlayer != null) {
               fakePlayer.discard();
               fakePlayer = null;
            }
         } else {
            GameProfile var2 = new GameProfile(UUID.fromString("32d0a964-137a-2c03-7cc9-df6700000000"), "SKUIK_NPC");
            fakePlayer = new OtherClientPlayerEntity(mc.world, var2);
            fakePlayer.refreshPositionAndAngles(
               mc.player.getX(),
               mc.player.getY(),
               mc.player.getZ(),
               mc.player.getYaw(),
               mc.player.getPitch()
            );
            fakePlayer.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.NETHERITE_SWORD));
            fakePlayer.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
            fakePlayer.setHealth(20.0F);
            fakePlayer.setAbsorptionAmount(0.0F);
            mc.world.addEntity(fakePlayer);
         }
      }
   }

   @Override
   public void onEnable() {
      this.onToggled(true);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.onToggled(false);
      super.onDisable();
   }
}

