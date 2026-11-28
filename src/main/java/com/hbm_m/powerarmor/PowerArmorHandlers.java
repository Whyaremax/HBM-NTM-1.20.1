package com.hbm_m.powerarmor;

import java.util.List;

import com.hbm_m.main.MainRegistry;
import com.hbm_m.item.protection.EuphemiumArmorItem;
import com.hbm_m.item.protection.MiningHelmetItem;
import com.hbm_m.item.protection.FabulousHatItem;
import com.hbm_m.platform.PlayerPersistentData;
import com.hbm_m.sound.ModSounds;

import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

//? if forge {
import com.hbm_m.powerarmor.resist.DamageResistanceHandler;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
//?}

/**
 * Combined handler for Power Armor events.
 * Includes: Damage (DT/DR), Movement (Step/Dash), and Hard Landing logic.
 * 
 * УНИФИЦИРОВАННАЯ СИСТЕМА РЕЗИСТОВ:
 * - Используется ТОЛЬКО DamageResistanceHandler для всех расчетов
 * Powered DT/DR supplements normal slot armor attributes. First Aid remains
 * responsible for its own body-part armor, health, healing and death handling.
 */
//? if forge {
@Mod.EventBusSubscriber(modid = MainRegistry.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)//?}
public final class PowerArmorHandlers {

    private static final String STEP_BASE = "hbm_power_step_base";
    private static final String STEP_APPLIED = "hbm_power_step_applied";

    private PowerArmorHandlers() {}

    /**
     * Регистрация общих (multiloader) обработчиков.
     * Forge-only события остаются в forge-ветке (через EventBusSubscriber).
     */
    public static void register() {
        // Аналог TickEvent.PlayerTickEvent(START): кулдаун дэша и step height в начале тика.
        TickEvent.PLAYER_PRE.register(PowerArmorHandlers::onPlayerTickPre);
        // Hard landing: трекинг fallDistance после travel(), когда значение актуально.
        TickEvent.PLAYER_POST.register(PowerArmorHandlers::onPlayerTickPost);
    }

    // ========== DAMAGE HANDLING ==========
    
    /**
     * Cancel DNT-shielded hits and projectile deflections before damage distribution.
     */
    //? if forge {
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!event.getEntity().level().isClientSide && event.getAmount() > 0 && event.getAmount() <= FabulousHatItem.THRESHOLD
                && FabulousHatItem.reduces(event.getEntity(), event.getSource())) {
            var wearer = event.getEntity();
            wearer.level().playSound(null, wearer.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS,
                    1F, 1F + wearer.getRandom().nextFloat() * .5F);
            event.setCanceled(true);
            return;
        }
        if (!event.getEntity().level().isClientSide && event.getAmount() > 0 && event.getAmount() <= MiningHelmetItem.THRESHOLD
                && MiningHelmetItem.reduces(event.getEntity(), event.getSource())) {
            event.setCanceled(true);
            return;
        }
        if (!(event.getEntity() instanceof Player player)) return;
        if (player.level().isClientSide) return;
        if (player.getAbilities().instabuild || player.isSpectator()) return;
        PlayerPersistentData.get(player).remove("hbm_power_armor_damage"); // migrate stale saves

        if (ExpeditionArmor.isTrenchmaster(player) && !ExpeditionArmor.cannotDodge(event.getSource())
                && player.getRandom().nextInt(3) == 0) {
            if (player instanceof ServerPlayer sp)
                sp.playNotifySound(SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, .5F, 1F);
            event.setCanceled(true);
            return;
        }

        if (EuphemiumArmorItem.blocksHit(player, event.getSource())) {
            event.setCanceled(true);
            return;
        }
        if (DNTArmor.hasPoweredDntSet(player) && !DNTArmor.bypassesSuit(event.getSource())
                && !DNTArmor.isBlast(event.getSource())) {
            if (player instanceof ServerPlayer sp && event.getAmount() > 0)
                sp.playNotifySound(SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, .5F, 1F + player.getRandom().nextFloat() * .5F);
            event.setCanceled(true);
            return;
        }
        
        // ========== ARROW DEFLECTION CHECK ==========
        if (DamageResistanceHandler.shouldDeflectProjectile(player, event.getSource())) {
            spendImpactEnergy(player, event.getAmount());
            event.setCanceled(true);
            Entity projectile = event.getSource().getDirectEntity();
            if (projectile instanceof Projectile proj) {
                Vec3 velocity = proj.getDeltaMovement();
                proj.setDeltaMovement(velocity.scale(-0.5));
                proj.hurtMarked = true;
            }
            return;
        }
        
    }
    //?}

    /**
     * LOW, before First Aid's LOWEST distribution; honor earlier modifications.
     */
    //? if forge {
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLivingHurt(LivingHurtEvent event) {
        var living = event.getEntity();
        if (living.level().isClientSide || !Float.isFinite(event.getAmount()) || event.getAmount() <= 0) return;
        if (living instanceof Player player && (player.getAbilities().instabuild || player.isSpectator())) return;
        if (living instanceof Player player) {
            if (com.hbm_m.armormod.item.QueenOfSpadesItem.tryBlock(player, event.getSource())) {
                // Cancel before shields, limb distribution, and death/totem paths have anything to spend.
                event.setAmount(0);
                event.setCanceled(true);
                return;
            }
            event.setAmount(com.hbm_m.armormod.item.LifeExtenderItem.absorb(player, event.getSource(), event.getAmount()));
            if (event.getAmount() <= 0) return;
        }
        if (event.getSource().is(com.hbm_m.damagesource.ModDamageTypes.BROADCAST)) {
            event.setAmount(com.hbm_m.armormod.item.WeatherCharmItem.broadcasterDamage(living, event.getAmount()));
            if (event.getAmount() <= 0) return;
        }
        com.hbm_m.armormod.item.ReactiveArmorModItem.onHit(living, event.getSource());
        if (com.hbm_m.armormod.item.ReactiveDefenseItem.defend(living, event.getSource())
                || com.hbm_m.armormod.item.MedicalArmorModItem.preventsHitAndHeals(living, event.getSource())
                || com.hbm_m.armormod.item.ArmorPolishItem.negatesHit(living, event.getSource())) {
            event.setAmount(0F);
            return;
        }
        if (event.getSource().is(net.minecraft.world.damagesource.DamageTypes.FALL))
            event.setAmount(com.hbm_m.armormod.item.ArmorPadItem.cushionFall(living, event.getAmount()));
        if (ExpeditionArmor.wearsFullSet(living) && event.getSource().is(com.hbm_m.damagesource.ModDamageTypes.RADIATION)) return;
        if (living instanceof Player player && ExpeditionArmor.isTrenchmaster(player)
                && event.getSource().is(DamageTypeTags.IS_EXPLOSION)
                && !ExpeditionArmor.cannotDodge(event.getSource())
                && (event.getSource().getEntity() == player || event.getSource().getDirectEntity() == player)) {
            event.setAmount(0F);
            return;
        }
        float amount = com.hbm_m.armormod.item.ArmorInsertItem.applyImpact(living, event.getSource(), event.getAmount());
        if (FabulousHatItem.reduces(living, event.getSource())) amount = Math.max(0, amount - FabulousHatItem.THRESHOLD);
        event.setAmount(amount);
        if (MiningHelmetItem.reduces(living, event.getSource())) {
            event.setAmount(Math.max(0, amount - MiningHelmetItem.THRESHOLD));
            return;
        }

        // Passive armor protects against its own source categories,
        // such as burning, even when vanilla's ordinary armor points don't.
        if (DamageResistanceHandler.hasPassiveResistance(living, event.getSource())) {
            float reduced = calculateResistance(living, event.getSource(), amount);
            event.setAmount(Math.max(0, Math.min(amount, reduced)));
            return;
        }
        
        // Transform this hit's current amount, before First Aid's LOWEST limb
        // distribution. Never cache damage across events or write limb health.
        if (!(living instanceof Player player) || !ModArmorFSB.hasFSBArmor(player)) return;
        if (DNTArmor.hasPoweredDntSet(player)) {
            if (DNTArmor.bypassesSuit(event.getSource())) return;
            float leakage = DNTArmor.isBlast(event.getSource()) ? amount * DNTArmor.EXPLOSION_FRACTION : 0F;
            DNTArmor.payForBlast(player, leakage);
            event.setAmount(leakage);
            return;
        }
        // Ordinary armor cannot stop on-fire or HBM beam damage. Only these
        // explicit powered shields accept those hits; other bypasses stay intact.
        var chest = player.getItemBySlot(EquipmentSlot.CHEST).getItem();
        if (event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)
                && !((chest instanceof RemnantArmor || chest instanceof ClassicPowerArmor)
                            && event.getSource().is(DamageTypeTags.IS_FIRE))
                && !(chest instanceof RemnantArmor && DamageResistanceHandler.isHbmEnergyDamage(event.getSource()))) return;
        float calculated = calculateResistance(player, event.getSource(), amount);
        spendImpactEnergy(player, amount);
        event.setAmount(Math.max(0, Math.min(amount, calculated)));
    }
    //?}

    private static float calculateResistance(LivingEntity wearer, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (source instanceof RemnantMelee.StrikeSource strike)
            return DamageResistanceHandler.calculateDamage(wearer, source, amount, strike.pierceThreshold(), strike.pierceResistance());
        return DamageResistanceHandler.calculateDamage(wearer, source, amount, 0, 0);
    }

    private static void spendImpactEnergy(Player player, float amount) {
        if (!Float.isFinite(amount) || amount <= 0) return;
        for (ItemStack stack : player.getArmorSlots()) {
            if (stack.getItem() instanceof ModArmorFSBPowered armor) {
                double cost = Math.ceil(amount / 4D) * Math.max(0, armor.consumption);
                armor.dischargeBattery(stack, (long) Math.min(Long.MAX_VALUE, cost));
            } else if (stack.getItem() instanceof FluidFueledArmor) {
                double wear = Math.max(1, Math.floor(amount / 4D));
                FluidFueledArmor.spendFuel(stack, (int) Math.min(FluidFueledArmor.CAPACITY, wear * FluidFueledArmor.IMPACT_COST));
            }
        }
    }

    // ========== MOVEMENT HANDLING ==========

    private static void onPlayerTickPre(Player player) {
        DNTArmor.updateSprint(player);
        RemnantArmor.updateSprint(player);
        if (player.level().isClientSide()) return;
        EnvironmentSuitArmor.updateLifeSupport(player);
        com.hbm_m.armormod.item.DigammaInjectorItem.tickPlayer(player);
        com.hbm_m.armormod.item.LifeExtenderItem.tickPlayer(player);
        ExpeditionArmor.tickStep(player);

        CompoundTag tag = PlayerPersistentData.get(player);
        if (player instanceof ServerPlayer serverPlayer) SuitDash.tick(serverPlayer);

        if (!ModPowerArmorItem.hasFSBArmor(player)) {
            if (tag.contains(STEP_APPLIED)) {
                if (Float.compare(player.maxUpStep(), tag.getFloat(STEP_APPLIED)) == 0)
                    player.setMaxUpStep(tag.getFloat(STEP_BASE));
                tag.remove(STEP_BASE);
                tag.remove(STEP_APPLIED);
            }
            return;
        }

        var chestplate = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chestplate.getItem() instanceof ModPowerArmorItem armorItem)) return;

        var specs = armorItem.getSpecs();
        float stepHeight = specs.stepHeight;
        if (stepHeight > 0) {
            if (!tag.contains(STEP_APPLIED) || Float.compare(player.maxUpStep(), tag.getFloat(STEP_APPLIED)) != 0)
                tag.putFloat(STEP_BASE, player.maxUpStep());
            float applied = Math.max(tag.getFloat(STEP_BASE), stepHeight);
            player.setMaxUpStep(applied);
            tag.putFloat(STEP_APPLIED, applied);
        } else if (tag.contains(STEP_APPLIED)) {
            if (Float.compare(player.maxUpStep(), tag.getFloat(STEP_APPLIED)) == 0)
                player.setMaxUpStep(tag.getFloat(STEP_BASE));
            tag.remove(STEP_BASE);
            tag.remove(STEP_APPLIED);
        }
    }

    private static void onPlayerTickPost(Player player) {
        if (player.level().isClientSide()) return;

        if (player instanceof ServerPlayer sp) {
            com.hbm_m.armormod.item.ArmorPadItem.tickWalking(sp);
            com.hbm_m.armormod.item.GasSensorItem.tickWarning(sp);
            com.hbm_m.armormod.item.NightVisionModItem.tickUpkeep(sp);
            com.hbm_m.armormod.item.BackTeslaItem.tick(sp);
            RemnantMelee.tick(sp);
            LunarJetpackFlight.tick(sp);
            DntRocketFlight.tick(sp);
            PortableJetpackFlight.tick(sp);
            WingFlight.tick(sp);
            handleHardLanding(sp);
        }
    }

    /** Kept as a forward-dash entry point for existing callers. */
    public static void performDash(Player player) {
        if (player instanceof ServerPlayer serverPlayer) SuitDash.tryDash(serverPlayer, 1, 0);
    }

    // ========== HARD LANDING ==========
    
    private static final float MACE_MIN_FALL = 2.5F;
    private static final float MACE_HEAVY_FALL = 8.0F;
    private static final float HBM_AOE_MIN_FALL = 10.0F;
    private static final double HBM_RADIUS = 3.0D;
    private static final String TAG_WAS_IN_AIR = "hbm_was_in_air";
    private static final String TAG_MAX_FALL = "hbm_max_fall";
    private static final String TAG_SMASHING_SOFT = "hbm_smashing_soft";
    private static final String TAG_SMASH_FALLDIST = "hbm_smash_falldist";
    
    private static final TagKey<net.minecraft.world.level.block.Block> HBM_HARDLANDING_BREAKABLE =
            //? if fabric && < 1.21.1 {
            /*TagKey.create(Registries.BLOCK, new ResourceLocation(MainRegistry.MOD_ID, "hardlanding_breakable"));
            *///?} else {
                        TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MainRegistry.MOD_ID, "hardlanding_breakable"));
            //?}


    private static void handleHardLanding(ServerPlayer player) {
        if (player.isSpectator()) return;
        if (!ModArmorFSB.hasFSBArmor(player)) return;
        
        ItemStack chestStack = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chestStack.getItem() instanceof ModArmorFSB armorItem) || !armorItem.hardLanding) return;
        
        CompoundTag tag = PlayerPersistentData.get(player);
        boolean onGround = player.onGround();
        boolean wasInAir = tag.getBoolean(TAG_WAS_IN_AIR);
        boolean smashingSoft = tag.getBoolean(TAG_SMASHING_SOFT);
        
        // Любая растекающаяся жидкость отменяет эффект (в т.ч. модовая)
        if (player.isInWaterOrBubble() || player.isInLava() || !player.level().getFluidState(player.blockPosition()).isEmpty()) {
            tag.putBoolean(TAG_WAS_IN_AIR, false);
            tag.putFloat(TAG_MAX_FALL, 0.0F);
            tag.putBoolean(TAG_SMASHING_SOFT, false);
            tag.putFloat(TAG_SMASH_FALLDIST, 0.0F);
            return;
        }
        
        // Карабканье (лестница/лиана/и т.д.) сбрасывает высоту и отменяет эффект
        if (player.onClimbable()) {
            tag.putBoolean(TAG_WAS_IN_AIR, false);
            tag.putFloat(TAG_MAX_FALL, 0.0F);
            tag.putBoolean(TAG_SMASHING_SOFT, false);
            tag.putFloat(TAG_SMASH_FALLDIST, 0.0F);
            return;
        }
        
        ServerLevel level = player.serverLevel();
        
        // === РЕЖИМ "ПРОВАЛИВАНИЯ": каждый тик ломаем мягкие блоки под собой, пока не упрёмся в твёрдый ===
        if (smashingSoft) {
            boolean broke = breakSoftBlocksUnderPlayer(level, player);
            if (broke) return; // пока ломаем - ни звука, ни AOE
            
            // Если уже нечего ломать, но игрок ещё не стоит на земле - ждём следующего тика
            if (!player.onGround()) return;
            
            // Уперлись в твёрдый блок: финализируем звук/частицы/AOE один раз
            float fallDist = tag.getFloat(TAG_SMASH_FALLDIST);
            tag.putBoolean(TAG_SMASHING_SOFT, false);
            tag.putFloat(TAG_SMASH_FALLDIST, 0.0F);
            
            if (fallDist <= MACE_MIN_FALL) return;
            if (player.isFallFlying()) return;
            
            // Блок под игроком для частиц (должен быть твёрдым)
            BlockPos belowPos = player.blockPosition().below();
            BlockState belowState = level.getBlockState(belowPos);
            if (belowState.isAir() || !belowState.getFluidState().isEmpty()) return;
            
            var sound = fallDist > MACE_HEAVY_FALL
                    ? ModSounds.MACE_SMASH_GROUND_HEAVY.get()
                    : ModSounds.MACE_SMASH_GROUND.get();
            level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
            
            Vec3 centerPos = belowPos.getCenter();
            int count = (int) Mth.clamp(50.0F * fallDist, 0.0F, 200.0F);
            for (int i = 0; i < 5; i++) {
                double offsetX = (level.random.nextDouble() - 0.5) * 2.5;
                double offsetY = level.random.nextDouble() * 0.5;
                double offsetZ = (level.random.nextDouble() - 0.5) * 2.5;
                level.sendParticles(
                        new BlockParticleOption(ParticleTypes.BLOCK, belowState),
                        centerPos.x + offsetX,
                        centerPos.y + offsetY + 0.5,
                        centerPos.z + offsetZ,
                        count / 5,
                        0.5F, 0.8F, 0.5F, 0.3F
                );
            }
            
            if (fallDist < HBM_AOE_MIN_FALL) return;
            applyHardLandingAOE(level, player);
            return;
        }
        
        // === Обычный трекинг падения ===
        if (!onGround) {
            float prevMax = tag.getFloat(TAG_MAX_FALL);
            float cur = player.fallDistance;
            if (cur > prevMax) tag.putFloat(TAG_MAX_FALL, cur);
            tag.putBoolean(TAG_WAS_IN_AIR, true);
            return;
        }
        
        // На земле, но не падали => просто идём по листве/траве и т.п., ничего не ломаем
        if (!wasInAir) return;
        
        // Приземлились после падения
        float fallDist = tag.getFloat(TAG_MAX_FALL);
        tag.putBoolean(TAG_WAS_IN_AIR, false);
        tag.putFloat(TAG_MAX_FALL, 0.0F);

        if (fallDist <= MACE_MIN_FALL) return;
        if (player.isFallFlying()) return;

        // Старт "проваливания" только если именно упали НА мягкий блок (а не просто зашли на него пешком)
        BlockPos belowPos = player.blockPosition().below();
        BlockState belowState = level.getBlockState(belowPos);

        if (isSoftBreakableForHardLanding(level, belowPos, belowState)) {
            tag.putBoolean(TAG_SMASHING_SOFT, true);
            tag.putFloat(TAG_SMASH_FALLDIST, fallDist);
            // Сразу ломаем первый слой (звук/АОЕ не играем, пока не дойдём до твёрдого)
            breakSoftBlocksUnderPlayer(level, player);
            return;
        }

        // Обычная "жёсткая посадка" на твёрдый блок
        if (belowState.isAir() || !belowState.getFluidState().isEmpty()) return;

        PlayerPersistentData.get(player).putBoolean("hbm_hard_landing_occured", true);
        
        var sound = fallDist > MACE_HEAVY_FALL
                ? ModSounds.MACE_SMASH_GROUND_HEAVY.get()
                : ModSounds.MACE_SMASH_GROUND.get();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
        
        Vec3 centerPos = belowPos.getCenter();
        int count = (int) Mth.clamp(50.0F * fallDist, 0.0F, 200.0F);
        for (int i = 0; i < 5; i++) {
            double offsetX = (level.random.nextDouble() - 0.5) * 2.5;
            double offsetY = level.random.nextDouble() * 0.5;
            double offsetZ = (level.random.nextDouble() - 0.5) * 2.5;
            level.sendParticles(
                    new BlockParticleOption(ParticleTypes.BLOCK, belowState),
                    centerPos.x + offsetX,
                    centerPos.y + offsetY + 0.5,
                    centerPos.z + offsetZ,
                    count / 5,
                    0.5F, 0.8F, 0.5F, 0.3F
            );
        }
        
        if (fallDist < HBM_AOE_MIN_FALL) return;
        applyHardLandingAOE(level, player);
        PlayerPersistentData.get(player).putBoolean("hbm_hard_landing_occured", true);
    }

    /**
     * Hard Landing: полная защита от урона падения (перк сета с hasHardLanding).
     * LivingFallEvent срабатывает после travel(), до causeFallDamage().
     */
    //? if forge {
    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (player.level().isClientSide) return;
        if (player.isSpectator()) return;
        if (EuphemiumArmorItem.wearsSet(player) || BismuthArmor.wearsSet(player) || WingFlight.hasWings(player)) {
            event.setDamageMultiplier(0);
            event.setCanceled(true);
            return;
        }
        if (player.isFallFlying()) return;
        if (!ModArmorFSB.hasFSBArmor(player)) return;

        ItemStack chestStack = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chestStack.getItem() instanceof DNTArmor && event.getDistance() > 3) {
            event.setDamageMultiplier(0);
            event.setCanceled(true);
            return;
        }
        float reduction = chestStack.getItem() instanceof SteamSuitArmor ? 1F
                : chestStack.getItem() instanceof ModPowerArmorItem armorItem
                        ? Math.max(0, Math.min(1, armorItem.getSpecs().drFall)) : 0F;
        if (reduction <= 0 || event.getDistance() <= 3) return;
        spendImpactEnergy(player, Math.max(0, event.getDistance() - 3) * event.getDamageMultiplier());
        event.setDamageMultiplier(event.getDamageMultiplier() * (1 - reduction));
        if (reduction == 1) event.setCanceled(true);
    }
    //?}

    private static void applyHardLandingAOE(ServerLevel level, Player player) {
        AABB box = player.getBoundingBox().inflate(HBM_RADIUS, 0.0D, HBM_RADIUS);
        List<Entity> entities = level.getEntities(player, box);
        
        for (Entity e : entities) {
            if (e == player || e instanceof ItemEntity || !(e instanceof LivingEntity le)) continue;
            
            Vec3 delta = e.position().subtract(player.position());
            double d = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
            if (d >= HBM_RADIUS || d <= 1.0E-6) continue;
            
            double intensity = (HBM_RADIUS - d);
            double nx = delta.x / d;
            double nz = delta.z / d;
            
            e.setDeltaMovement(
                    e.getDeltaMovement().x + nx * intensity * 2.0,
                    e.getDeltaMovement().y + 0.1D * intensity,
                    e.getDeltaMovement().z + nz * intensity * 2.0
            );
            e.hurtMarked = true;
            
            float damage = (float) (intensity * 10.0);
            le.hurt(com.hbm_m.damagesource.ModDamageSources.hardlandingSmash(player), damage);
        }
    }

    private static boolean isSoftBreakableForHardLanding(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir()) return false;
        if (!state.getFluidState().isEmpty()) return false;
        
        // Базовые ванильные теги
        if (state.is(BlockTags.LEAVES)) return true;
        if (state.is(BlockTags.FLOWERS)) return true;
        if (state.is(BlockTags.SAPLINGS)) return true;
        if (state.is(BlockTags.REPLACEABLE)) return true;
        
        // Ваш datapack-тег (сюда добавляете cake, flower_pot, lily_pad, и т.д.)
        if (state.is(HBM_HARDLANDING_BREAKABLE)) return true;
        
        return false;
    }

    private static boolean breakSoftBlocksUnderPlayer(ServerLevel level, ServerPlayer player) {
        AABB bb = player.getBoundingBox();
        final double eps = 1.0E-6;
        int minX = Mth.floor(bb.minX + eps);
        int maxX = Mth.floor(bb.maxX - eps);
        int minZ = Mth.floor(bb.minZ + eps);
        int maxZ = Mth.floor(bb.maxZ - eps);
        
        // ВАЖНО: целимся в блок прямо под ногами, а не "minY-1"
        BlockPos baseBelow = player.blockPosition().below();
        int y0 = baseBelow.getY(); // блок под игроком (листва/трава/и т.п.)
        int y1 = y0 - 1; // ещё слой ниже (чтобы не застревал в густой растительности)
        
        boolean brokeAny = false;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                BlockPos p0 = new BlockPos(x, y0, z);
                BlockState s0 = level.getBlockState(p0);
                if (isSoftBreakableForHardLanding(level, p0, s0)) {
                    level.destroyBlock(p0, true);
                    brokeAny = true;
                }
                
                BlockPos p1 = new BlockPos(x, y1, z);
                BlockState s1 = level.getBlockState(p1);
                if (isSoftBreakableForHardLanding(level, p1, s1)) {
                    level.destroyBlock(p1, true);
                    brokeAny = true;
                }
            }
        }
        
        if (brokeAny) {
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x, Math.min(v.y, -0.55D), v.z);
            player.hurtMarked = true;
        }
        
        return brokeAny;
    }
}
