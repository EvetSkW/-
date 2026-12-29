package ru.white.utils.player;

import ru.white.MoluchClient;
import ru.white.utils.MinecraftAccessor;

import it.unimi.dsi.fastutil.objects.Object2DoubleArrayMap;
import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public class PlayerSimulation implements MinecraftAccessor {
   public final Player player;
   public final PlayerSimulation.MoluchClient input;
   public Vec3 pos;
   public Vec3 velocity;
   public AABB boundingBox;
   public float yaw;
   public float pitch;
   public boolean sprinting;
   public float fallDistance;
   public int jumpingCooldown;
   public boolean isJumping;
   public boolean isFallFlying;
   public boolean onGround;
   public boolean horizontalCollision;
   public boolean verticalCollision;
   public boolean touchingWater;
   public boolean isSwimming;
   public boolean submergedInWater;
   private final Object2DoubleMap<TagKey<Fluid>> fluidHeight;
   private final HashSet<TagKey<Fluid>> submergedFluidTag;
   private int simulatedTicks = 0;
   private boolean clipLedged = false;
   private static final double STEP_HEIGHT = 0.5;

   public PlayerSimulation(
      Player var1,
      PlayerSimulation.MoluchClient var2,
      Vec3 var3,
      Vec3 var4,
      AABB var5,
      float var6,
      float var7,
      boolean var8,
      float var9,
      int var10,
      boolean var11,
      boolean var12,
      boolean var13,
      boolean var14,
      boolean var15,
      boolean var16,
      boolean var17,
      boolean var18,
      Object2DoubleMap<TagKey<Fluid>> var19,
      HashSet<TagKey<Fluid>> var20
   ) {
      this.player = var1;
      this.input = var2;
      this.pos = var3;
      this.velocity = var4;
      this.boundingBox = var5;
      this.yaw = var6;
      this.pitch = var7;
      this.sprinting = var8;
      this.fallDistance = var9;
      this.jumpingCooldown = var10;
      this.isJumping = var11;
      this.isFallFlying = var12;
      this.onGround = var13;
      this.horizontalCollision = var14;
      this.verticalCollision = var15;
      this.touchingWater = var16;
      this.isSwimming = var17;
      this.submergedInWater = var18;
      this.fluidHeight = var19;
      this.submergedFluidTag = var20;
   }

   public static PlayerSimulation simulateLocalPlayer(int var0) {
      PlayerSimulation var1 = fromClientPlayer(
         PlayerSimulation.MoluchClient.fromClientPlayer(mc.player.input.keyPresses)
      );

      for (int var2 = 0; var2 < var0; var2++) {
         var1.tick();
      }

      return var1;
   }

   public static PlayerSimulation simulateOtherPlayer(Player var0, int var1) {
      PlayerSimulation var2 = fromOtherPlayer(var0, PlayerSimulation.MoluchClient.guessInput(var0));

      for (int var3 = 0; var3 < var1; var3++) {
         var2.tick();
      }

      return var2;
   }

   private static Object2DoubleMap<TagKey<Fluid>> fluidHeightMap(Player player) {
      Object2DoubleArrayMap<TagKey<Fluid>> heights = new Object2DoubleArrayMap<>();
      heights.put(FluidTags.WATER, player.getFluidHeight(FluidTags.WATER));
      heights.put(FluidTags.LAVA, player.getFluidHeight(FluidTags.LAVA));
      return heights;
   }

   private static HashSet<TagKey<Fluid>> fluidOnEyes(Player player) {
      HashSet<TagKey<Fluid>> tags = new HashSet<>();
      if (player.isEyeInFluid(FluidTags.WATER)) {
         tags.add(FluidTags.WATER);
      }
      if (player.isEyeInFluid(FluidTags.LAVA)) {
         tags.add(FluidTags.LAVA);
      }
      return tags;
   }

   public static PlayerSimulation fromClientPlayer(PlayerSimulation.MoluchClient var0) {
      LocalPlayer var1 = mc.player;
      return new PlayerSimulation(
         var1,
         var0,
         var1.position(),
         var1.getDeltaMovement(),
         var1.getBoundingBox(),
         var1.getYRot(),
         var1.getXRot(),
         var1.isSprinting(),
         (float)var1.fallDistance,
         var1.noJumpDelay,
         var1.jumping,
         var1.isFallFlying(),
         var1.onGround(),
         var1.horizontalCollision,
         var1.verticalCollision,
         var1.isInWater(),
         var1.isSwimming(),
         var1.isUnderWater(),
         fluidHeightMap(var1),
         fluidOnEyes(var1)
      );
   }

   public static PlayerSimulation fromOtherPlayer(Player var0, PlayerSimulation.MoluchClient var1) {
      return new PlayerSimulation(
         var0,
         var1,
         var0.position(),
         var0.position().subtract(new Vec3(var0.xo, var0.yo, var0.zo)),
         var0.getBoundingBox(),
         var0.getYRot(),
         var0.getXRot(),
         var0.isSprinting(),
         (float)var0.fallDistance,
         var0.noJumpDelay,
         var0.jumping,
         var0.isFallFlying(),
         var0.onGround(),
         var0.horizontalCollision,
         var0.verticalCollision,
         var0.isInWater(),
         var0.isSwimming(),
         var0.isUnderWater(),
         fluidHeightMap(var0),
         fluidOnEyes(var0)
      );
   }

   public Vec3 pos() {
      return this.player.position();
   }

   public void tick() {
      this.simulatedTicks++;
      this.clipLedged = false;
      if (!(this.pos.y <= -70.0)) {
         this.input.update();
         this.checkWaterState();
         this.updateSubmergedInWaterState();
         this.updateSwimming();
         if (this.jumpingCooldown > 0) {
            this.jumpingCooldown--;
         }

         this.isJumping = this.input.keyPresses.jump();
         double var1 = this.velocity.x;
         double var3 = this.velocity.y;
         double var5 = this.velocity.z;
         if (Math.abs(this.velocity.x) < 0.003) {
            var1 = 0.0;
         }

         if (Math.abs(this.velocity.y) < 0.003) {
            var3 = 0.0;
         }

         if (Math.abs(this.velocity.z) < 0.003) {
            var5 = 0.0;
         }

         if (this.onGround) {
            this.isFallFlying = false;
         }

         this.velocity = new Vec3(var1, var3, var5);
         if (this.isJumping) {
            double var7 = this.isInLava() ? this.getFluidHeight(FluidTags.LAVA) : this.getFluidHeight(FluidTags.WATER);
            boolean var9 = this.isTouchingWater() && var7 > 0.0;
            double var10 = this.getSwimHeight();
            if (!var9 || this.onGround && !(var7 > var10)) {
               if (!this.isInLava() || this.onGround && !(var7 > var10)) {
                  if ((this.onGround || var9 && var7 <= var10) && this.jumpingCooldown == 0) {
                     this.jump();
                     this.jumpingCooldown = 10;
                  }
               } else {
                  this.swimUpward(FluidTags.LAVA);
               }
            } else {
               this.swimUpward(FluidTags.WATER);
            }
         }

         float var12 = this.input.movementSideways * 0.98F;
         float var8 = this.input.movementForward * 0.98F;
         float var13 = 0.0F;
         if (this.hasStatusEffect(MobEffects.SLOW_FALLING) || this.hasStatusEffect(MobEffects.LEVITATION)) {
            this.onLanding();
         }

         this.travel(new Vec3((double)var12, (double)var13, (double)var8));
      }
   }

   private void travel(Vec3 var1) {
      if (this.isSwimming && !this.player.isPassenger()) {
         double var2 = this.getRotationVector().y;
         double var4 = var2 < -0.2 ? 0.085 : 0.06;
         BlockPos var6 = new BlockPos(
            Mth.floor(this.pos.x),
            Mth.floor(this.pos.y + 1.0 - 0.1),
            Mth.floor(this.pos.z)
         );
         if (var2 <= 0.0 || this.input.keyPresses.jump() || !this.player.level().getBlockState(var6).getFluidState().isEmpty()) {
            this.velocity = this.velocity.add(0.0, (var2 - this.velocity.y) * var4, 0.0);
         }
      }

      double var19 = this.velocity.y;
      double var20 = 0.08;
      boolean var21 = this.velocity.y <= 0.0;
      if (this.velocity.y <= 0.0 && this.hasStatusEffect(MobEffects.SLOW_FALLING)) {
         var20 = 0.01;
         this.onLanding();
      }

      if (this.isTouchingWater() && this.player.isAffectedByFluids()) {
         double var25 = this.pos.y;
         float var28 = this.isSprinting() ? 0.9F : 0.8F;
         float var30 = 0.02F;
         float var32 = (float)this.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY);
         if (!this.onGround) {
            var32 *= 0.5F;
         }

         if (var32 > 0.0F) {
            var28 += (0.54600006F - var28) * var32 / 3.0F;
            var30 += (this.getMovementSpeed() - var30) * var32 / 3.0F;
         }

         if (this.hasStatusEffect(MobEffects.DOLPHINS_GRACE)) {
            var28 = 0.96F;
         }

         this.updateVelocity(var30, var1);
         this.move(this.velocity);
         Vec3 var33 = this.velocity;
         if (this.horizontalCollision && this.isClimbing()) {
            var33 = new Vec3(var33.x, 0.2, var33.z);
         }

         this.velocity = var33.multiply((double)var28, 0.8, (double)var28);
         Vec3 var34 = this.player.getFluidFallingAdjustedMovement(var20, var21, this.velocity);
         this.velocity = var34;
         if (this.horizontalCollision && this.doesNotCollide(var34.x, var34.y + 0.6 - this.pos.y + var25, var34.z)) {
            this.velocity = new Vec3(var34.x, 0.3, var34.z);
         }
      } else if (this.isInLava() && this.player.isAffectedByFluids()) {
         double var24 = this.pos.y;
         this.updateVelocity(0.02F, var1);
         this.move(this.velocity);
         if (this.getFluidHeight(FluidTags.LAVA) <= this.getSwimHeight()) {
            this.velocity = this.velocity.multiply(0.5, 0.8, 0.5);
            this.velocity = this.player.getFluidFallingAdjustedMovement(var20, var21, this.velocity);
         } else {
            this.velocity = this.velocity.scale(0.5);
         }

         if (!this.player.isNoGravity()) {
            this.velocity = this.velocity.add(0.0, -var20 / 4.0, 0.0);
         }

         if (this.horizontalCollision
            && this.doesNotCollide(this.velocity.x, this.velocity.y + 0.6 - this.pos.y + var24, this.velocity.z)) {
            this.velocity = new Vec3(this.velocity.x, 0.3, this.velocity.z);
         }
      } else if (this.isFallFlying) {
         Vec3 var9 = this.velocity;
         if (var9.y > -0.5) {
            this.fallDistance = 1.0F;
         }

         Vec3 var10 = this.getRotationVector();
         float var11 = this.pitch * (float) (Math.PI / 180.0);
         double var12 = Math.sqrt(var10.x * var10.x + var10.z * var10.z);
         double var14 = this.velocity.horizontalDistance();
         double var16 = var10.length();
         float var18 = Mth.cos((double)var11);
         var18 = (float)((double)var18 * (double)var18 * Math.min(1.0, var16 / 0.4));
         var9 = this.velocity.add(0.0, var20 * (-1.0 + (double)var18 * 0.75), 0.0);
         if (var9.y < 0.0 && var12 > 0.0) {
            double var7 = var9.y * -0.1 * (double)var18;
            var9 = var9.add(var10.x * var7 / var12, var7, var10.z * var7 / var12);
         }

         if (var11 < 0.0F && var12 > 0.0) {
            double var22 = var14 * (double)(-Mth.sin((double)var11)) * 0.04;
            var9 = var9.add(-var10.x * var22 / var12, var22 * 3.2, -var10.z * var22 / var12);
         }

         if (var12 > 0.0) {
            var9 = var9.add((var10.x / var12 * var14 - var9.x) * 0.1, 0.0, (var10.z / var12 * var14 - var9.z) * 0.1);
         }

         this.velocity = var9.multiply(0.99, 0.98, 0.99);
         this.move(this.velocity);
      } else {
         BlockPos var23 = this.getVelocityAffectingPos();
         float var8 = this.player.level().getBlockState(var23).getBlock().getFriction();
         float var27 = this.onGround ? var8 * 0.91F : 0.91F;
         Vec3 var29 = this.applyMovementInput(var1, var8);
         double var31 = var29.y;
         if (this.hasStatusEffect(MobEffects.LEVITATION)) {
            MobEffectInstance var13 = this.getStatusEffect(MobEffects.LEVITATION);
            if (var13 != null) {
               var31 += (0.05 * (double)(var13.getAmplifier() + 1) - var29.y) * 0.2;
            }
         } else if (this.player.level().isClientSide() && !this.player.level().hasChunkAt(var23)) {
            var31 = this.pos.y > (double)this.player.level().getMinY() ? -0.1 : 0.0;
         } else if (!this.player.isNoGravity()) {
            var31 -= var20;
         }

         if (this.player.shouldDiscardFriction()) {
            this.velocity = new Vec3(var29.x, var31, var29.z);
         } else {
            this.velocity = new Vec3(var29.x * (double)var27, var31 * 0.98F, var29.z * (double)var27);
         }
      }

      if (this.player.getAbilities().flying && !this.player.isPassenger()) {
         this.velocity = new Vec3(this.velocity.x, var19 * 0.6, this.velocity.z);
         this.onLanding();
      }
   }

   private Vec3 applyMovementInput(Vec3 var1, float var2) {
      this.updateVelocity(this.getMovementSpeed(var2), var1);
      this.velocity = this.applyClimbingSpeed(this.velocity);
      this.move(this.velocity);
      Vec3 var3 = this.velocity;
      BlockPos var4 = this.posToBlockPos(this.pos);
      BlockState var5 = this.getState(var4);
      if ((this.horizontalCollision || this.isJumping)
         && (this.isClimbing() || var5 != null && var5.is(Blocks.POWDER_SNOW) && PowderSnowBlock.canEntityWalkOnPowderSnow(this.player))) {
         var3 = new Vec3(var3.x, 0.2, var3.z);
      }

      return var3;
   }

   private void updateVelocity(float var1, Vec3 var2) {
      Vec3 var3 = Entity.getInputVector(var2, var1, this.yaw);
      this.velocity = this.velocity.add(var3);
   }

   private float getMovementSpeed(float var1) {
      return this.onGround ? this.getMovementSpeed() * (0.21600002F / (var1 * var1 * var1)) : this.getAirStrafingSpeed();
   }

   private float getAirStrafingSpeed() {
      float var1 = 0.02F;
      return this.input.keyPresses.sprint() ? var1 + 0.006F : var1;
   }

   private float getMovementSpeed() {
      return 0.1F;
   }

   private void move(Vec3 var1) {
      Vec3 var2 = this.adjustMovementForSneaking(var1);
      Vec3 var3 = this.adjustMovementForCollisions(var2);
      if (var3.lengthSqr() > 1.0E-7) {
         this.pos = this.pos.add(var3);
         this.boundingBox = this.player.dimensions.makeBoundingBox(this.pos);
      }

      boolean var4 = !Mth.equal(var1.x, var3.x);
      boolean var5 = !Mth.equal(var1.z, var3.z);
      this.horizontalCollision = var4 || var5;
      this.verticalCollision = var1.y != var3.y;
      this.onGround = this.verticalCollision && var1.y < 0.0;
      if (!this.isTouchingWater()) {
         this.checkWaterState();
      }

      if (this.onGround) {
         this.onLanding();
      } else if (var1.y < 0.0) {
         this.fallDistance = this.fallDistance - (float)var1.y;
      }

      Vec3 var6 = this.velocity;
      if (this.horizontalCollision || this.verticalCollision) {
         this.velocity = new Vec3(var4 ? 0.0 : var6.x, this.onGround ? 0.0 : var6.y, var5 ? 0.0 : var6.z);
      }
   }

   private Vec3 adjustMovementForCollisions(Vec3 var1) {
      AABB var2 = new AABB(-0.3, 0.0, -0.3, 0.3, 1.8, 0.3).move(this.pos);
      List var3 = Collections.emptyList();
      Vec3 var4;
      if (var1.lengthSqr() == 0.0) {
         var4 = var1;
      } else {
         var4 = Entity.collideBoundingBox(this.player, var1, var2, this.player.level(), var3);
      }

      boolean var5 = var1.x != var4.x;
      boolean var6 = var1.y != var4.y;
      boolean var7 = var1.z != var4.z;
      boolean var8 = this.onGround || var6 && var1.y < 0.0;
      if (this.player.maxUpStep() > 0.0F && var8 && (var5 || var7)) {
         Vec3 var9 = Entity.collideBoundingBox(
            this.player, new Vec3(var1.x, (double)this.player.maxUpStep(), var1.z), var2, this.player.level(), var3
         );
         Vec3 var10 = Entity.collideBoundingBox(
            this.player,
            new Vec3(0.0, (double)this.player.maxUpStep(), 0.0),
            var2.expandTowards(var1.x, 0.0, var1.z),
            this.player.level(),
            var3
         );
         Vec3 var11 = Entity.collideBoundingBox(
               this.player, new Vec3(var1.x, 0.0, var1.z), var2.move(var10), this.player.level(), var3
            )
            .add(var10);
         if (var10.y < (double)this.player.maxUpStep() && var11.horizontalDistanceSqr() > var9.horizontalDistanceSqr()) {
            var9 = var11;
         }

         if (var9.horizontalDistanceSqr() > var4.horizontalDistanceSqr()) {
            return var9.add(
               Entity.collideBoundingBox(
                  this.player, new Vec3(0.0, -var9.y + var1.y, 0.0), var2.move(var9), this.player.level(), var3
               )
            );
         }
      }

      return var4;
   }

   private void onLanding() {
      this.fallDistance = 0.0F;
   }

   public void jump() {
      this.velocity = this.velocity.add(0.0, (double)this.getJumpVelocity() - this.velocity.y, 0.0);
      if (this.isSprinting()) {
         float var1 = (float)Math.toRadians((double)this.yaw);
         this.velocity = this.velocity
            .add((double)(-Mth.sin((double)var1)) * 0.2, 0.0, (double)Mth.cos((double)var1) * 0.2);
      }
   }

   private Vec3 applyClimbingSpeed(Vec3 var1) {
      if (!this.isClimbing()) {
         return var1;
      } else {
         this.onLanding();
         double var2 = Mth.clamp(var1.x, -0.15F, 0.15F);
         double var4 = Mth.clamp(var1.z, -0.15F, 0.15F);
         double var6 = Math.max(var1.y, -0.15F);
         if (var6 < 0.0 && !this.getState(this.posToBlockPos(this.pos)).is(Blocks.SCAFFOLDING) && this.player.isSuppressingSlidingDownLadder()) {
            var6 = 0.0;
         }

         return new Vec3(var2, var6, var4);
      }
   }

   public boolean isClimbing() {
      BlockPos var1 = this.posToBlockPos(this.pos);
      BlockState var2 = this.getState(var1);
      return var2.is(BlockTags.CLIMBABLE) ? true : var2.getBlock() instanceof TrapDoorBlock && this.canEnterTrapdoor(var1, var2);
   }

   private boolean canEnterTrapdoor(BlockPos var1, BlockState var2) {
      if (!(Boolean)var2.getValue(TrapDoorBlock.OPEN)) {
         return false;
      } else {
         BlockState var3 = this.player.level().getBlockState(var1.below());
         return var3.is(Blocks.LADDER)
            && ((Direction)var3.getValue(LadderBlock.FACING)).equals(var2.getValue(TrapDoorBlock.FACING));
      }
   }

   private Vec3 adjustMovementForSneaking(Vec3 var1) {
      if (var1.y <= 0.0 && this.isStandingOnSurface()) {
         double var2 = var1.x;
         double var4 = var1.z;

         double var6;
         for (var6 = 0.05;
            var2 != 0.0 && this.player.level().noCollision(this.player, this.boundingBox.move(var2, -0.5, 0.0));
            var2 += var2 > 0.0 ? -var6 : var6
         ) {
            if (var2 < var6 && var2 >= -var6) {
               var2 = 0.0;
               break;
            }
         }

         while (var4 != 0.0 && this.player.level().noCollision(this.player, this.boundingBox.move(0.0, -0.5, var4))) {
            if (var4 < var6 && var4 >= -var6) {
               var4 = 0.0;
               break;
            }

            var4 += var4 > 0.0 ? -var6 : var6;
         }

         while (var2 != 0.0 && var4 != 0.0 && this.player.level().noCollision(this.player, this.boundingBox.move(var2, -0.5, var4))) {
            var2 = var2 < var6 && var2 >= -var6 ? 0.0 : (var2 > 0.0 ? var2 - var6 : var2 + var6);
            if (var4 < var6 && var4 >= -var6) {
               var4 = 0.0;
               break;
            }

            var4 += var4 > 0.0 ? -var6 : var6;
         }

         if (var1.x != var2 || var1.z != var4) {
            this.clipLedged = true;
         }

         if (this.shouldClipAtLedge()) {
            var1 = new Vec3(var2, var1.y, var4);
         }
      }

      return var1;
   }

   protected boolean shouldClipAtLedge() {
      return this.input.keyPresses.shift() || this.input.forceSafeWalk;
   }

   private boolean isStandingOnSurface() {
      return this.onGround
         || (double)this.fallDistance < 0.5
            && !this.player.level().noCollision(this.player, this.boundingBox.move(0.0, (double)this.fallDistance - 0.5, 0.0));
   }

   private boolean isSprinting() {
      return this.sprinting;
   }

   private float getJumpVelocity() {
      return 0.42F * this.getJumpVelocityMultiplier() + this.getJumpBoostVelocityModifier();
   }

   private float getJumpBoostVelocityModifier() {
      if (this.hasStatusEffect(MobEffects.JUMP_BOOST)) {
         MobEffectInstance var1 = this.getStatusEffect(MobEffects.JUMP_BOOST);
         return 0.1F * (float)(var1.getAmplifier() + 1);
      } else {
         return 0.0F;
      }
   }

   private float getJumpVelocityMultiplier() {
      float var1 = 0.0F;
      Block var2 = this.getState(this.posToBlockPos(this.pos)).getBlock();
      if (var2 != null) {
         var1 = var2.getJumpFactor();
      }

      float var3 = 0.0F;
      Block var4 = this.getState(this.getVelocityAffectingPos()).getBlock();
      if (var4 != null) {
         var3 = var4.getJumpFactor();
      }

      return var1 == 1.0F ? var3 : var1;
   }

   private boolean doesNotCollide(double var1, double var3, double var5) {
      return this.doesNotCollide(this.boundingBox.move(var1, var3, var5));
   }

   private boolean doesNotCollide(AABB var1) {
      return this.player.level().noCollision(this.player, var1) && !this.player.level().containsAnyLiquid(var1);
   }

   private void swimUpward(TagKey<Fluid> var1) {
      this.velocity = this.velocity.add(0.0, 0.04F, 0.0);
   }

   private BlockPos getVelocityAffectingPos() {
      return BlockPos.containing(this.pos.x, this.boundingBox.minY - 0.5000001, this.pos.z);
   }

   private double getSwimHeight() {
      return (double)this.player.getEyeHeight() < 0.4 ? 0.0 : 0.4;
   }

   private boolean isTouchingWater() {
      return this.touchingWater;
   }

   public boolean isInLava() {
      return this.fluidHeight.getDouble(FluidTags.LAVA) > 0.0;
   }

   private void checkWaterState() {
      if (this.player.getVehicle() instanceof Boat) {
         Boat var1 = (Boat)this.player.getVehicle();
         if (!var1.isUnderWater()) {
            this.touchingWater = false;
            return;
         }
      }

      if (this.updateMovementInFluid(FluidTags.WATER, 0.014)) {
         this.onLanding();
         this.touchingWater = true;
      } else {
         this.touchingWater = false;
      }
   }

   private void updateSwimming() {
      if (this.isSwimming) {
         this.isSwimming = this.isSprinting() && this.isTouchingWater() && !this.player.isPassenger();
      } else {
         this.isSwimming = this.isSprinting()
            && this.isSubmergedInWater()
            && !this.player.isPassenger()
            && this.player.level().getFluidState(this.posToBlockPos(this.pos)).is(FluidTags.WATER);
      }
   }

   private void updateSubmergedInWaterState() {
      this.submergedInWater = this.submergedFluidTag.contains(FluidTags.WATER);
      this.submergedFluidTag.clear();
      double var1 = this.getEyeY() - 0.11111111F;
      if (this.player.getVehicle() instanceof Boat var4
         && !var4.isUnderWater()
         && var4.getBoundingBox().maxY >= var1
         && var4.getBoundingBox().minY <= var1) {
         return;
      }

      BlockPos var8 = BlockPos.containing(this.pos.x, var1, this.pos.z);
      FluidState var5 = this.player.level().getFluidState(var8);
      double var6 = (double)((float)var8.getY() + var5.getHeight(this.player.level(), var8));
      if (var6 > var1) {
         this.submergedFluidTag.addAll(var5.typeHolder().tags().toList());
      }
   }

   private double getEyeY() {
      return this.pos.y + (double)this.player.getEyeHeight();
   }

   public boolean isSubmergedInWater() {
      return this.submergedInWater && this.isTouchingWater();
   }

   private double getFluidHeight(TagKey<Fluid> var1) {
      return this.fluidHeight.getDouble(var1);
   }

   private boolean updateMovementInFluid(TagKey<Fluid> var1, double var2) {
      if (this.isRegionUnloaded()) {
         return false;
      } else {
         AABB var4 = this.boundingBox.deflate(0.001);
         int var5 = Mth.floor(var4.minX);
         int var6 = Mth.ceil(var4.maxX);
         int var7 = Mth.floor(var4.minY);
         int var8 = Mth.ceil(var4.maxY);
         int var9 = Mth.floor(var4.minZ);
         int var10 = Mth.ceil(var4.maxZ);
         double var11 = 0.0;
         boolean var13 = true;
         boolean var14 = false;
         Vec3 var15 = Vec3.ZERO;
         int var16 = 0;
         MutableBlockPos var17 = new MutableBlockPos();

         for (int var18 = var5; var18 < var6; var18++) {
            for (int var19 = var7; var19 < var8; var19++) {
               for (int var20 = var9; var20 < var10; var20++) {
                  var17.set(var18, var19, var20);
                  FluidState var21 = this.player.level().getFluidState(var17);
                  if (var21.is(var1)) {
                     double var22 = (double)((float)var19 + var21.getHeight(this.player.level(), var17));
                     if (var22 >= var4.minY) {
                        var14 = true;
                        var11 = Math.max(var22 - var4.minY, var11);
                        if (var13) {
                           Vec3 var24 = var21.getFlow(this.player.level(), var17);
                           if (var11 < 0.4) {
                              var24 = var24.scale(var11);
                           }

                           var15 = var15.add(var24);
                           var16++;
                        }
                     }
                  }
               }
            }
         }

         if (var15.length() > 0.0) {
            if (var16 > 0) {
               var15 = var15.scale(1.0 / (double)var16);
            }

            var15 = var15.scale(var2);
            if (Math.abs(this.velocity.x) < 0.003 && Math.abs(this.velocity.z) < 0.003 && var15.length() < 0.0045) {
               var15 = var15.normalize().scale(0.0045);
            }

            this.velocity = this.velocity.add(var15);
         }

         this.fluidHeight.put(var1, var11);
         return var14;
      }
   }

   private boolean isRegionUnloaded() {
      AABB var1 = this.boundingBox.inflate(1.0);
      int var2 = Mth.floor(var1.minX);
      int var3 = Mth.ceil(var1.maxX);
      int var4 = Mth.floor(var1.minZ);
      int var5 = Mth.ceil(var1.maxZ);
      return !this.player.level().hasChunksAt(var2, var4, var3, var5);
   }

   private Vec3 getRotationVector() {
      return this.getRotationVector(this.pitch, this.yaw);
   }

   private Vec3 getRotationVector(float var1, float var2) {
      float var3 = (float)((double)var1 * Math.PI / 180.0);
      float var4 = (float)((double)(-var2) * Math.PI / 180.0);
      float var5 = Mth.cos((double)var4);
      float var6 = Mth.sin((double)var4);
      float var7 = Mth.cos((double)var3);
      float var8 = Mth.sin((double)var3);
      return new Vec3((double)(var6 * var7), (double)(-var8), (double)(var5 * var7));
   }

   public boolean hasStatusEffect(Holder<MobEffect> var1) {
      MobEffectInstance var2 = this.player.getEffect(var1);
      return var2 != null && var2.getDuration() >= this.simulatedTicks;
   }

   private MobEffectInstance getStatusEffect(Holder<MobEffect> var1) {
      MobEffectInstance var2 = this.player.getEffect(var1);
      return var2 != null && var2.getDuration() >= this.simulatedTicks ? var2 : null;
   }

   public double getAttributeValue(Holder<Attribute> var1) {
      return this.player.getAttributes().getValue(var1);
   }

   public PlayerSimulation clone() {
      return new PlayerSimulation(
         this.player,
         this.input,
         this.pos,
         this.velocity,
         this.boundingBox,
         this.yaw,
         this.pitch,
         this.sprinting,
         this.fallDistance,
         this.jumpingCooldown,
         this.isJumping,
         this.isFallFlying,
         this.onGround,
         this.horizontalCollision,
         this.verticalCollision,
         this.touchingWater,
         this.isSwimming,
         this.submergedInWater,
         new Object2DoubleArrayMap(this.fluidHeight),
         new HashSet<>(this.submergedFluidTag)
      );
   }

   public BlockPos posToBlockPos(Vec3 var1) {
      return new BlockPos(Mth.floor(var1.x), Mth.floor(var1.y), Mth.floor(var1.z));
   }

   public BlockState getState(BlockPos var1) {
      return this.player.level().getBlockState(var1);
   }

   @Environment(EnvType.CLIENT)
   public static class MoluchClient extends ClientInput {
      public boolean forceSafeWalk = false;
      public float movementForward;
      public float movementSideways;
      public Input keyPresses;
      public static final double MAX_WALKING_SPEED = 0.121;

      public MoluchClient(Input var1) {
         this.keyPresses = var1;
      }

      public void update() {
         if (this.keyPresses.forward() != this.keyPresses.backward()) {
            this.movementForward = this.keyPresses.forward() ? 1.0F : -1.0F;
         } else {
            this.movementForward = 0.0F;
         }

         if (this.keyPresses.left() == this.keyPresses.right()) {
            this.movementSideways = 0.0F;
         } else {
            this.movementSideways = this.keyPresses.left() ? 1.0F : -1.0F;
         }

         if (this.keyPresses.shift()) {
            this.movementSideways *= 0.3F;
            this.movementForward *= 0.3F;
         }
      }

      public String toString() {
         return "SimulatedPlayerInput(forwards={"
            + this.keyPresses.forward()
            + "}, backwards={"
            + this.keyPresses.backward()
            + "}, left={"
            + this.keyPresses.left()
            + "}, right={"
            + this.keyPresses.right()
            + "}, jumping={"
            + this.keyPresses.jump()
            + "}, sprinting="
            + this.keyPresses.sprint()
            + ", slowDown="
            + this.keyPresses.shift()
            + ")";
      }

      public static PlayerSimulation.MoluchClient fromClientPlayer(Input var0) {
         return new PlayerSimulation.MoluchClient(var0);
      }

      public static PlayerSimulation.MoluchClient guessInput(Player var0) {
         Vec3 var1 = var0.position().subtract(new Vec3(var0.xo, var0.yo, var0.zo));
         double var2 = var1.horizontalDistanceSqr();
         Input var4 = new Input(false, false, false, false, !var0.onGround(), var0.isShiftKeyDown(), var2 >= 0.014641);
         if (var2 > 0.0025000000000000005) {
            double var5 = MovementUtils.getDegreesRelativeToView(var1, var0.getYRot());
            double var7 = Mth.wrapDegrees(var5);
            var4 = MovementUtils.getDirectionalInputForDegrees(var4, var7);
         }

         return new PlayerSimulation.MoluchClient(var4);
      }
   }
}

