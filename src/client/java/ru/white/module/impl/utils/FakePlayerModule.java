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
import ru.white.utils.ClientEntityUtils;
import ru.white.utils.math.RenderMathUtils;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.animal.equine.ZombieHorse;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.skeleton.Stray;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.entity.monster.spider.CaveSpider;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

@ModuleInfoAnnotation(
   name = "Fake Player",
   desc = "Создает фейк игрока [Бан на SP / HW]",
   category = ModuleCategory.OTHER
)
@Environment(EnvType.CLIENT)
public class FakePlayerModule extends Module {
   public static RemotePlayer fakePlayer;
   private int fakeRegenTicks = 0;
   private long lastSoundTime = 0L;

   @PriorityAnnotation
   public void onRender(WorldRenderEvent var1) {
      if (mc.player != null && mc.level != null && fakePlayer != null) {
         fakePlayer.setYRot(0.0F);
         fakePlayer.setXRot(0.0F);
         fakePlayer.setYHeadRot(0.0F);
         fakePlayer.setYBodyRot(0.0F);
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
      if (mc.player != null && mc.level != null && fakePlayer != null) {
         if (var1.isSend()) {
            if (var1.getPacket() instanceof ServerboundAttackPacket var2 && var2.entityId() == fakePlayer.getId()) {
               this.onAttack();
            }

            if (var1.getPacket() instanceof ServerboundInteractPacket var3 && var3.entityId() == fakePlayer.getId()) {
               this.onInteraction(var3.hand(), var3.location());
            }
         } else if (var1.getPacket() instanceof ClientboundExplodePacket var4) {
            this.handleExplosion(var4);
         }
      }
   }

   public void onAttack() {
      this.handleAttack();
   }

   public void onInteraction(InteractionHand var1) {
   }

   public void onInteraction(InteractionHand var1, Vec3 var2) {
   }

   private void handleAttack() {
      if (!(mc.player.distanceToSqr(fakePlayer) > 36.0)) {
         float var1 = this.calculateDamage(mc.player, fakePlayer);
         long var2 = System.currentTimeMillis();
         if (var2 - this.lastSoundTime >= 100L) {
            boolean var4 = mc.player.getDeltaMovement().y < -0.08 && !mc.player.onGround() && !mc.player.isSprinting();
            mc.player.playSound(var4 ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 1.0F);
            this.lastSoundTime = var2;
         }

         this.applyFakeDamage(fakePlayer, var1);
      }
   }

   private float calculateDamage(Player var1, LivingEntity var2) {
      ItemStack var3 = var1.getMainHandItem();
      double var4 = var1.getAttributeValue(Attributes.ATTACK_DAMAGE);
      float var6 = var1.getAttackStrengthScale(0.5F);
      float var7 = (float)(var4 * (double)(0.2F + var6 * var6 * 0.8F));
      boolean var8 = var1.getDeltaMovement().y < -0.08 && !var1.onGround() && !var1.isSprinting();
      if (var8) {
         var7 *= 1.5F;
      }

      RegistryAccess var9 = var1.level().registryAccess();
      Registry<Enchantment> var10 = var9.lookupOrThrow(Registries.ENCHANTMENT);
      int var11 = var10.get(Enchantments.SHARPNESS.identifier()).map(var1x -> (int)EnchantmentHelper.getItemEnchantmentLevel((Holder<Enchantment>)var1x, var3)).orElse(0);
      if (var11 > 0) {
         float var12 = 0.5F + 0.5F * (float)var11;
         var7 += var12;
      }

      int var15 = var10.get(Enchantments.SMITE.identifier()).map(var1x -> (int)EnchantmentHelper.getItemEnchantmentLevel((Holder<Enchantment>)var1x, var3)).orElse(0);
      if (var15 > 0 && this.isUndead(var2)) {
         float var13 = 2.5F * (float)var15;
         var7 += var13;
      }

      int var16 = var10.get(Enchantments.BANE_OF_ARTHROPODS.identifier()).map(var1x -> (int)EnchantmentHelper.getItemEnchantmentLevel((Holder<Enchantment>)var1x, var3)).orElse(0);
      if (var16 > 0 && this.isArthropod(var2)) {
         float var14 = 2.5F * (float)var16;
         var7 += var14;
      }

      return var7;
   }

   private boolean isUndead(Entity var1) {
      return var1 instanceof Zombie
         || var1 instanceof Skeleton
         || var1 instanceof WitherSkeleton
         || var1 instanceof WitherBoss
         || var1 instanceof Zoglin
         || var1 instanceof ZombieHorse
         || var1 instanceof ZombieVillager
         || var1 instanceof Husk
         || var1 instanceof Stray
         || var1 instanceof Drowned
         || var1 instanceof Phantom;
   }

   private boolean isArthropod(Entity var1) {
      return var1 instanceof Spider
         || var1 instanceof CaveSpider
         || var1 instanceof Silverfish
         || var1 instanceof Endermite
         || var1 instanceof Bee;
   }

   private void applyFakeDamage(RemotePlayer var1, float var2) {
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
      var1.setInvulnerableTime(10);
      if (!var1.hasEffect(MobEffects.REGENERATION) || var1.getEffect(MobEffects.REGENERATION).getDuration() < 100) {
         var1.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 900, 1));
      }

      if (!var1.hasEffect(MobEffects.ABSORPTION) || var1.getEffect(MobEffects.ABSORPTION).getDuration() < 20) {
         var1.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
      }

      if (var1.getHealth() <= 1.0F && var1.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
         this.triggerTotem(var1);
      }
   }

   private void triggerTotem(RemotePlayer var1) {
      mc.player.playSound(SoundEvents.TOTEM_USE, 1.0F, 1.0F);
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
            double var13 = RenderMathUtils.randomValue(0.0, (double)(var1.getBbHeight() / 2.0F));
            var3.spawnParticleTotem(
               var3.totemParticles,
               new Vec3(
                  var1.getX() + RenderMathUtils.randomValue(-0.2, 0.2),
                  var1.getY() + (double)RenderMathUtils.randomValue(0.1F, var1.getBbHeight()),
                  var1.getZ() + RenderMathUtils.randomValue(-0.2, 0.2)
               ),
               new Vec3(var9, var13, var11)
            );
         }
      } else {
         mc.particleEngine.createTrackingEmitter(var1, ParticleTypes.TOTEM_OF_UNDYING, 30);
      }

      var1.removeAllEffects();
      var1.setHealth(4.0F);
      var1.setAbsorptionAmount(12.0F);
      this.fakeRegenTicks = 1400;
   }

   private void handleExplosion(ClientboundExplodePacket var1) {
      Vec3 var2 = var1.center();
      double var3 = fakePlayer.position().distanceTo(var2);
      if (!(var3 > 11.0)) {
         float var5 = (float)((1.0 - var3 / 11.0) * 12.0);
         this.applyFakeDamage(fakePlayer, var5);
         mc.player.playSound((SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), 0.7F, 1.0F);
      }
   }

   public void onToggled(boolean var1) {
      if (mc.player != null && mc.level != null) {
         if (!var1) {
            if (fakePlayer != null) {
               fakePlayer.discard();
               fakePlayer = null;
            }
         } else {
            GameProfile var2 = new GameProfile(UUID.fromString("32d0a964-137a-2c03-7cc9-df6700000000"), "SKUIK_NPC");
            fakePlayer = new RemotePlayer(mc.level, var2);
            fakePlayer.setId(ClientEntityUtils.nextId(mc.level));
            fakePlayer.snapTo(
               mc.player.getX(),
               mc.player.getY(),
               mc.player.getZ(),
               mc.player.getYRot(),
               mc.player.getXRot()
            );
            fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_SWORD));
            fakePlayer.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
            fakePlayer.setHealth(20.0F);
            fakePlayer.setAbsorptionAmount(0.0F);
            mc.level.addEntity(fakePlayer);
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

