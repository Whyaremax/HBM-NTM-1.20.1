package com.hbm_m.gametest;

import com.google.gson.JsonParser;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.HeaterElectricBlock;
import com.hbm_m.blockentity.machines.HeaterElectricBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.client.effect.HeaterElectricClientEffects;
import com.hbm_m.client.model.HeaterElectricAssetChecks;
import com.hbm_m.client.overlay.HeaterElectricLookOverlay;
import com.hbm_m.client.render.implementations.HeaterElectricRenderer;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.sound.HeaterElectricSoundInstance;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

/** Genuine Survival placement/settings, finite paid heat, actual HUD/audio, no invented heater GUI. */
public final class ElectricHeaterClientSmoke {
    private static volatile int phase;
    private static int ticks, previousPhase = -1, target = 1, selected, after;
    private static BlockPos core;
    private static volatile ServerLevel level;
    private static final AtomicBoolean prepared = new AtomicBoolean(), confirmed = new AtomicBoolean(), probing = new AtomicBoolean(), restored = new AtomicBoolean();
    private static final AtomicReference<Throwable> failure = new AtomicReference<>();
    private static final AtomicInteger saved = new AtomicInteger();
    private static volatile String diagnostic = "not prepared";
    private static volatile long since = Long.MIN_VALUE;
    private static Vec3 previous;
    private static float yaw, pitch, health, absorption, saturation, dose, radEnv, radBuf;
    private static int food, fire;
    private static boolean gravity, invulnerable;
    private static List<MobEffectInstance> effects;
    private static final ItemStack[] inventory = new ItemStack[36];
    private static ItemStack offhand;
    private static HeaterElectricSoundInstance removedLoop;
    private static int legacyRenderBaseline;
    private static com.hbm_m.recipe.AnvilRecipe jeiRecipe;
    private static int jeiTicks, jeiFrames;
    private static boolean jeiCapturing, jeiDone;
    private static final AtomicBoolean jeiSaved = new AtomicBoolean();
    private static String jeiCanvas;
    private ElectricHeaterClientSmoke() {}

    public static boolean verify(Minecraft client) {
        if (phase == 99) return true;
        if (failure.get() != null) throw new AssertionError("Electric heater server proof failed", failure.get());
        require(++ticks <= 1800, "Electric heater timeout phase=" + phase + " target=" + target + " state=" + diagnostic);
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.level == null) return false;
        var id = client.player.getUUID();
        if (phase != previousPhase) { previousPhase = phase; MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_CLIENT_PHASE phase={} target={} tick={}", phase, target, ticks); }
        var screenType = client.screen == null ? "none" : client.screen.getClass().getName();
        if ((phase >= 2 && phase <= 10 || phase >= 13 && phase <= 15) && client.screen != null) throw new AssertionError(
                "Electric heater interaction opened a GUI: screen=" + screenType + " menu=" + client.player.containerMenu.getClass().getName());
        if (phase >= 2 && phase <= 10 || phase >= 13 && phase <= 15) require(client.player.containerMenu == client.player.inventoryMenu,
                "Electric heater interaction opened a GUI: screen=" + screenType + " menu=" + client.player.containerMenu.getClass().getName());
        if (phase == 0) {
            // World entry/teleport can display vanilla ReceivingLevelScreen before any heater exists.
            // Do not dismiss it or mistake it for a machine interaction result.
            if (client.screen != null) { diagnostic = "initial world readiness screen=" + screenType; return false; }
            require(client.gameMode.getPlayerMode() == GameType.SURVIVAL, "Heater placement witness is not Survival");
            previous = client.player.position(); yaw = client.player.getYRot(); pitch = client.player.getXRot(); selected = client.player.getInventory().selected;
            core = new BlockPos(client.player.getBlockX() + 192, Math.min(170, client.player.getBlockY() + 8), client.player.getBlockZ() + 192);
            HeaterElectricAssetChecks.verify(client); canonicalText(client); advance(1);
            server.execute(() -> guarded(() -> prepare(server.getPlayerList().getPlayer(id))));
        } else if (phase == 1 && prepared.get()) {
            if (client.screen != null || !client.level.hasChunkAt(core) || !client.level.hasChunkAt(core.north(4))) {
                diagnostic = "travel readiness screen=" + screenType + " coreChunk=" + client.level.hasChunkAt(core)
                        + " playerChunk=" + client.level.hasChunkAt(core.north(4)) + " pose=" + client.player.position();
                return false;
            }
            client.player.setNoGravity(true); client.player.setDeltaMovement(Vec3.ZERO); select(client, 0);
            observe(client, () -> placement(level, server.getPlayerList().getPlayer(id)));
            if (confirmed.get() && placement(client.level, client.player)) { use(client, core.north(2).below(), Direction.UP); advance(2); }
        } else if (phase == 2) {
            select(client, 1);
            observe(client, () -> ready(level, server.getPlayerList().getPlayer(id)) && heater().getSetting() == 0
                    && heater().getPower() == 0 && !heater().isActive() && server.getPlayerList().getPlayer(id).getInventory().getItem(0).isEmpty());
            if (confirmed.get() && ready(client.level, client.player)) {
                require(client.player.getInventory().getItem(0).isEmpty(), "Placement did not consume the Survival item");
                MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_PLACEMENT_PASS actualSurvivalItem=true source12Cells=true facadeOffset2=true exact11OwnedParts=true powerProxyOnly=true");
                use(client, core.north(2), Direction.NORTH); advance(3);
            }
        } else if (phase == 3) {
            observe(client, () -> heater().getSetting() == 1 && heater().getConsumption() == 200 && heater().getHeatGen() == 100 && !heater().isActive());
            if (confirmed.get() && be(client) != null && be(client).getSetting() == 1) {
                MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_SETTING_ACK actualScrewdriverUse=true setting=1 consumption=200 generation=100 noGui=true");
                advance(4); server.execute(() -> guarded(() -> {
                    var connection = heater().getPowerConnection();
                    var endpoint = level.getBlockEntity(connection.position()).getCapability(ForgeCapabilities.ENERGY, connection.side()).orElseThrow(AssertionError::new);
                    require(endpoint.receiveEnergy(4000, false) == 4000, "Actual source power proxy rejected finite4000FE");
                }));
            }
        } else if (phase == 4) {
            var be = be(client); var sound = HeaterElectricClientEffects.soundAt(core);
            if (be != null && be.isActive() && HeaterElectricClientEffects.isSoundActive(core)
                    && core.equals(HeaterElectricRenderer.smokeCore) && core.equals(HeaterElectricLookOverlay.smokeCore)
                    && HeaterElectricLookOverlay.smokeFrames >= 2) {
                require(sound != null && sound.isLooping() && sound.getPitch() == 1 && sound.getAttenuation() == net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE
                        && sound.getLocation().equals(com.hbm_m.sound.ModSounds.ELECTRIC_HUM_LOOP.getId())
                        && HeaterElectricSoundInstance.MAX_VOLUME == .25F && HeaterElectricSoundInstance.RANGE == 7.5F && HeaterElectricSoundInstance.GRACE == 20,
                        "Source .25/range7.5/pitch1/grace20 electrical hum changed");
                require(HeaterElectricLookOverlay.smokeLines.stream().anyMatch(text -> text.contains("200 HE/t"))
                        && HeaterElectricLookOverlay.smokeLines.stream().anyMatch(text -> text.contains("100 TU/t")), "Actual source rates missing from rendered HUD");
                capture(client, "hbm-electric-heater-active-hud.png"); advance(5);
            }
        } else if (phase == 5) {
            observe(client, () -> {
                var be = heater();
                if (be.getPower() != 0 || be.isActive()) return false;
                require(be.getReceivedHE() == 4000 && be.getConsumedHE() == 4000 && be.getGeneratedTU() == 2000
                        && be.getHeatStored() + be.getLostTU() == 2000 && be.getPulledTU() == 0 && be.getExportedTU() == 0,
                        "Natural finite20 paid epochs violate the4000HE→2000TU heat/loss invoice");
                if (since == Long.MIN_VALUE) since = level.getGameTime();
                return level.getGameTime() - since >= 5;
            });
            if (confirmed.get() && be(client) != null && !be(client).isActive() && !HeaterElectricClientEffects.isSoundActive(core)) {
                capture(client, "hbm-electric-heater-idle-hud.png");
                MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_INVOICE_PASS finite4000FE=true actualFacadeIntake=true natural20PaidEpochs=true consumed4000HE=true generated2000TU=true retainedPlusDecay2000=true noWorkInjection=true exhaustedSoundStops=true");
                target = 2; use(client, core.north(2), Direction.NORTH); advance(6);
            }
        } else if (phase == 6) {
            observe(client, () -> heater().getSetting() == target && heater().getConsumption() == HeaterElectricBlockEntity.consumptionFor(target)
                    && heater().getHeatGen() == target * 100 && !heater().isActive() && heater().getPower() == 0);
            if (confirmed.get() && be(client) != null && be(client).getSetting() == target) {
                MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_SETTING_ACK actualScrewdriverUse=true setting={} consumption={} generation={} noGui=true", target, be(client).getConsumption(), be(client).getHeatGen());
                if (target == 0) { after = ticks + 8; advance(7); }
                else { target = target == 10 ? 0 : target + 1; use(client, core.north(2), Direction.NORTH); advance(6); }
            }
        } else if (phase == 7 && ticks >= after && be(client) != null && be(client).getSetting() == 0 && !HeaterElectricClientEffects.isSoundActive(core)) {
            capture(client, "hbm-electric-heater-off-hud.png"); use(client, core.north(2), Direction.NORTH); advance(8);
        } else if (phase == 8) {
            observe(client, () -> heater().getSetting() == 1);
            if (confirmed.get() && be(client) != null && be(client).getSetting() == 1) {
                advance(9); server.execute(() -> guarded(() -> {
                    var connection = heater().getPowerConnection();
                    require(level.getBlockEntity(connection.position()).getCapability(ForgeCapabilities.ENERGY, connection.side()).orElseThrow(AssertionError::new)
                            .receiveEnergy(4000, false) == 4000, "Second explicit finite source budget rejected");
                }));
            }
        } else if (phase == 9 && be(client) != null && be(client).isActive() && HeaterElectricClientEffects.isSoundActive(core)) {
            removedLoop = HeaterElectricClientEffects.soundAt(core); advance(10);
            server.execute(() -> guarded(() -> require(level.destroyBlock(core, true, server.getPlayerList().getPlayer(id)), "Normal controller destruction failed")));
        } else if (phase == 10) {
            observe(client, () -> removed(level));
            if (confirmed.get() && removed(client.level) && !HeaterElectricClientEffects.isSoundActive(core)
                    && !client.getSoundManager().isActive(removedLoop)) {
                MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_EFFECTS_PASS activeOnlyOriginalHum=true source20TickGrace=true exhaustionStops=true controllerRemovalStops=true noOrphanProxies=true actualSourceHud=true");
                legacyRenderBaseline = HeaterElectricRenderer.smokeFrames; advance(12);
                server.execute(() -> guarded(() -> {
                    // Explicit NON-EARNED zero-balance old plain-block fixture. The neighboring obstruction
                    // prevents normal onPlace formation; no positive heat, energy, work or output is injected.
                    level.setBlockAndUpdate(core.north(2), Blocks.STONE.defaultBlockState());
                    level.setBlockAndUpdate(core, ModBlocks.ELECTRIC_HEATER.get().defaultBlockState().setValue(HeaterElectricBlock.FACING, Direction.NORTH));
                    require(legacy(level), "Plain blocked heater did not enter safe zero-balance legacy mode");
                    var player = server.getPlayerList().getPlayer(id); var at = core.south(3); var target = Vec3.atCenterOf(core);
                    double dx = target.x - at.getX() - .5, dz = target.z - at.getZ() - .5, dy = target.y - at.getY() - player.getEyeHeight();
                    player.setDeltaMovement(Vec3.ZERO); player.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5,
                            (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx*dx+dz*dz))));
                }));
            }
        } else if (phase == 12) {
            select(client, 8); client.player.setNoGravity(true); client.player.setDeltaMovement(Vec3.ZERO);
            diagnostic = "legacy screen=" + screenType + " clientBe=" + be(client) + " zeroLegacy=" + legacy(client.level)
                    + " recoveryPreview=" + HeaterElectricRenderer.smokeRecovery + " renderFrames=" + HeaterElectricRenderer.smokeFrames
                    + " pose=" + client.player.position() + " hud=" + HeaterElectricLookOverlay.smokeLines;
            observe(client, () -> legacy(level) && legacyReady(level, server.getPlayerList().getPlayer(id)));
            if (client.screen == null && confirmed.get() && legacy(client.level) && legacyReady(client.level, client.player)
                    && HeaterElectricRenderer.smokeRecovery && HeaterElectricRenderer.smokeFrames >= legacyRenderBaseline + 2
                    && HeaterElectricLookOverlay.smokeLines.contains(Component.translatable("gui.hbm_m.electric_heater.recovery").getString())) {
                capture(client, "hbm-electric-heater-legacy-hud.png");
                since = Long.MIN_VALUE; sneakUse(client); advance(13);
            }
        } else if (phase == 13) {
            observe(client, () -> {
                require(legacy(level), "Blocked recovery erased neighboring stone, formed through it or created resources");
                if (since == Long.MIN_VALUE) since = level.getGameTime();
                return level.getGameTime() - since >= 12;
            });
            if (confirmed.get() && legacy(client.level)) {
                MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_LEGACY_BLOCKED_PASS explicitNonEarnedZeroFixture=true actualEmptyHandSneakUse=true neighborStoneUntouched=true noExpansion=true noPositiveWork=true compactOriginalPreview=true recoveryHud=true");
                advance(14); server.execute(() -> guarded(() -> level.setBlockAndUpdate(core.north(2), Blocks.AIR.defaultBlockState())));
            }
        } else if (phase == 14) {
            observe(client, () -> zeroBalances(heater()) && heater().isLegacyRecoveryMode() && level.getBlockState(core.north(2)).isAir()
                    && legacyReady(level, server.getPlayerList().getPlayer(id)));
            if (confirmed.get() && be(client) != null && be(client).isLegacyRecoveryMode() && client.level.getBlockState(core.north(2)).isAir()
                    && legacyReady(client.level, client.player)) { sneakUse(client); legacyRenderBaseline = HeaterElectricRenderer.smokeFrames; advance(15); }
        } else if (phase == 15) {
            observe(client, () -> heater().isFacilityReady() && !heater().isLegacyRecoveryMode() && zeroBalances(heater()));
            if (confirmed.get() && be(client) != null && be(client).isFacilityReady() && !be(client).isLegacyRecoveryMode()
                    && !HeaterElectricRenderer.smokeRecovery && HeaterElectricRenderer.smokeFrames >= legacyRenderBaseline + 2
                    && !HeaterElectricClientEffects.isSoundActive(core)) {
                MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_LEGACY_CLIENT_PASS blockedStonePreserved=true actualEmptyHandSneakRebuild=true actual12CellsRestored=true normalSourceMeshRestored=true zeroEnergyHeatAndWork=true noInventedGui=true");
                advance(16); server.execute(() -> guarded(() -> require(level.destroyBlock(core, false), "Rebuilt zero fixture cleanup failed")));
            }
        } else if (phase == 16 && (!Boolean.getBoolean("hbm_m.expectJei") || anvilJei())) {
            advance(11); server.execute(() -> guarded(() -> restore(server.getPlayerList().getPlayer(id))));
        } else if (phase == 11 && restored.get() && saved.get() == (Boolean.getBoolean("hbm_m.expectJei") ? 5 : 4) && client.player.position().distanceTo(previous) < 2) {
            client.player.getInventory().selected = selected; client.player.setNoGravity(gravity); client.player.setDeltaMovement(Vec3.ZERO);
            phase = 99; MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_CLIENT_PASS realSurvival12CellOffset2=true actualScrewdriver0Through10=true originalStaticModelAnd16pxIcon=true naturalFiniteEnergyInvoice=true actualBoundedEnRuHud=true activeOnlySourceHumAndRemoval=true safeOneCellLegacyPreviewAndActualRebuild=true actualSelectedSourceAnvilJei={} noInventedGui=true playerRestored=true", jeiDone); return true;
        }
        return false;
    }

    private static void prepare(ServerPlayer player) {
        level = player.serverLevel(); player.closeContainer();
        gravity = player.isNoGravity(); invulnerable = player.isInvulnerable(); health = player.getHealth(); absorption = player.getAbsorptionAmount();
        food = player.getFoodData().getFoodLevel(); saturation = player.getFoodData().getSaturationLevel(); fire = player.getRemainingFireTicks();
        dose = com.hbm_m.radiation.PlayerHandler.getPlayerRads(player); radEnv = com.hbm_m.extprop.HbmLivingProps.getRadEnv(player); radBuf = com.hbm_m.extprop.HbmLivingProps.getRadBuf(player);
        effects = player.getActiveEffects().stream().map(MobEffectInstance::new).toList(); offhand = player.getOffhandItem().copy();
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY); player.setNoGravity(true); player.setInvulnerable(true);
        for (int i = 0; i < 36; i++) { inventory[i] = player.getInventory().getItem(i).copy(); player.getInventory().setItem(i, ItemStack.EMPTY); }
        player.getInventory().setItem(0, new ItemStack(ModBlocks.ELECTRIC_HEATER.get())); player.getInventory().setItem(1, new ItemStack(ModItems.SCREWDRIVER.get()));
        var volume = new AABB(core.offset(-5, -1, -6), core.offset(6, 5, 5));
        level.getEntities((net.minecraft.world.entity.Entity) null, volume, entity -> !(entity instanceof Player) && volume.contains(entity.position())).forEach(net.minecraft.world.entity.Entity::discard);
        for (int x = -5; x <= 5; x++) for (int z = -6; z <= 4; z++) for (int y = -1; y <= 4; y++)
            level.setBlockAndUpdate(core.offset(x, y, z), (y == -1 ? Blocks.SEA_LANTERN : Blocks.AIR).defaultBlockState());
        var at = core.north(4); var target = Vec3.atCenterOf(core.north(2));
        double dx = target.x - at.getX() - .5, dz = target.z - at.getZ() - .5, dy = target.y - at.getY() - player.getEyeHeight();
        player.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        player.setDeltaMovement(Vec3.ZERO); prepared.set(true);
    }

    private static boolean placement(Level world, Player player) {
        if (!player.getMainHandItem().is(ModBlocks.ELECTRIC_HEATER.get().asItem())) return false;
        var at = core.north(2).below(); var hit = new BlockHitResult(Vec3.atCenterOf(at).add(0, .5, 0), Direction.UP, at, false);
        var context = ((BlockItem) player.getMainHandItem().getItem()).updatePlacementContext(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, player.getMainHandItem(), hit));
        var state = context == null ? null : ModBlocks.ELECTRIC_HEATER.get().getStateForPlacement(context);
        boolean valid = context != null && core.equals(context.getClickedPos()) && state != null && state.getValue(HeaterElectricBlock.FACING) == Direction.NORTH
                && state.canSurvive(world, core) && world.isUnobstructed(state, core, net.minecraft.world.phys.shapes.CollisionContext.of(player))
                && player.isNoGravity() && player.position().distanceTo(Vec3.atBottomCenterOf(core.north(4))) < .1;
        diagnostic = "placement side=" + world.isClientSide + " valid=" + valid + " pose=" + player.position() + " state=" + state; return valid;
    }

    private static boolean ready(Level world, Player player) {
        if (!(world.getBlockEntity(core) instanceof HeaterElectricBlockEntity be)) return false;
        var block = (HeaterElectricBlock) ModBlocks.ELECTRIC_HEATER.get(); int owned = 0;
        for (var local : block.getStructureHelper().getStructureMap().keySet()) {
            var at = block.getStructureHelper().getRotatedPos(core, local, Direction.NORTH);
            if (world.hasChunkAt(at) && world.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part
                    && core.equals(part.getControllerPos()) && part.getPartRole() == block.getPartRole(local)) owned++;
        }
        boolean valid = owned == 11 && be.isFacilityReady() && be.canPlayerAccess(player) && player.getInventory().selected == 1
                && player.getMainHandItem().is(ModItems.SCREWDRIVER.get()) && player.isNoGravity()
                && player.position().distanceTo(Vec3.atBottomCenterOf(core.north(4))) < .1;
        if (valid && !world.isClientSide) {
            require(!be.getCapability(ForgeCapabilities.ENERGY).isPresent(), "Heater core exposes a non-source power connection");
            var connection = be.getPowerConnection();
            require(connection.position().equals(core.north(2)) && connection.side() == Direction.NORTH,
                    "Original front power proxy moved");
            for (var local : block.getStructureHelper().getStructureMap().keySet()) {
                var at = block.getStructureHelper().getRotatedPos(core, local, Direction.NORTH);
                for (var side : Direction.values()) require(world.getBlockEntity(at).getCapability(ForgeCapabilities.ENERGY, side).isPresent()
                        == (at.equals(connection.position()) && side == connection.side()), "Unexpected heater power face " + at + "/" + side);
            }
        }
        diagnostic = "ready side=" + world.isClientSide + " valid=" + valid + " owned=" + owned + " formed=" + be.isFacilityReady()
                + " selected=" + player.getInventory().selected + " pose=" + player.position();
        return valid;
    }

    private static boolean removed(Level world) {
        if (world.getBlockEntity(core) instanceof HeaterElectricBlockEntity) return false;
        for (int x = -1; x <= 1; x++) for (int z = -2; z <= 1; z++) if (world.getBlockEntity(core.offset(x, 0, z)) instanceof UniversalMachinePartBlockEntity part && core.equals(part.getControllerPos())) return false;
        return true;
    }
    private static boolean zeroBalances(HeaterElectricBlockEntity be) {
        return be.getSetting() == 0 && !be.isActive() && be.getPower() == 0 && be.getHeatStored() == 0 && be.getReceivedHE() == 0
                && be.getConsumedHE() == 0 && be.getGeneratedTU() == 0 && be.getPulledTU() == 0 && be.getExportedTU() == 0;
    }
    private static boolean legacy(Level world) {
        if (!(world.getBlockEntity(core) instanceof HeaterElectricBlockEntity be) || !be.isLegacyRecoveryMode() || be.isFacilityReady()
                || !zeroBalances(be) || !world.getBlockState(core.north(2)).is(Blocks.STONE)) return false;
        var shape = be.getBlockState().getShape(world, core).bounds();
        if (shape.minX != 0 || shape.minY != 0 || shape.minZ != 0 || shape.maxX != 1 || shape.maxY != 1 || shape.maxZ != 1) return false;
        for (int x = -1; x <= 1; x++) for (int z = -2; z <= 1; z++) if (world.getBlockEntity(core.offset(x, 0, z)) instanceof UniversalMachinePartBlockEntity part && core.equals(part.getControllerPos())) return false;
        return true;
    }
    private static boolean legacyReady(Level world, Player player) {
        return world.getBlockEntity(core) instanceof HeaterElectricBlockEntity be && be.canPlayerAccess(player)
                && player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty() && player.getInventory().selected == 8
                && player.isNoGravity() && player.position().distanceTo(Vec3.atBottomCenterOf(core.south(3))) < .1;
    }
    private static void canonicalText(Minecraft client) {
        int width = client.getWindow().getGuiScaledWidth() - (client.getWindow().getGuiScaledWidth() / 2 + 8) - 4;
        for (var locale : List.of("en_us", "ru_ru")) try (var input = client.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m", "lang/" + locale + ".json")).orElseThrow().openAsReader()) {
            var text = JsonParser.parseReader(input).getAsJsonObject(); int maximum = 0;
            var keys = List.of("gui.hbm_m.electric_heater.heat", "gui.hbm_m.electric_heater.consumption", "gui.hbm_m.electric_heater.generation", "gui.hbm_m.electric_heater.setting");
            for (var key : keys) require(text.has(key), "Missing canonical heater HUD key " + key);
            require(text.has("block.hbm_m.electric_heater") && text.has("subtitles.hbm_m.electric_hum"), "Heater name/subtitle is untranslated");
            require(client.font.width(text.get("block.hbm_m.electric_heater").getAsString()) <= width, "Canonical heater HUD title escapes viewport");
            int warningLines = 0;
            for (var key : List.of("gui.hbm_m.electric_heater.recovery", "gui.hbm_m.electric_heater.unknown_state")) {
                require(text.has(key), "Missing canonical recovery warning " + key);
                var wrapped = client.font.split(Component.literal(text.get(key).getAsString()), width);
                for (var line : wrapped) require(client.font.width(line) <= width, "Canonical recovery warning escapes viewport");
                warningLines = Math.max(warningLines, wrapped.size());
            }
            for (int setting = 0; setting <= 10; setting++) {
                int lines = warningLines; Object[] values = {"9,223,372,036,854,775,807", HeaterElectricBlockEntity.consumptionFor(setting), setting * 100, setting};
                for (int i = 0; i < keys.size(); i++) {
                    var value = Component.literal((i == 1 ? "→ " : i == 2 ? "← " : "") + String.format(Locale.ROOT, text.get(keys.get(i)).getAsString(), values[i]));
                    for (var line : client.font.split(value, width)) { require(client.font.width(line) <= width, "Canonical heater metric escapes right edge"); lines++; }
                }
                maximum = Math.max(maximum, client.getWindow().getGuiScaledHeight() / 2 + (lines - 1) * 10 + client.font.lineHeight);
            }
            require(maximum < client.getWindow().getGuiScaledHeight() - 2, "Canonical heater metrics escape lower edge");
            MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_TEXT_PASS locale={} settings0Through10=true longHeatWrapped=true actualFont=true bottom={}", locale, maximum);
        } catch (java.io.IOException error) { throw new AssertionError(error); }
    }
    private static HeaterElectricBlockEntity heater() { return (HeaterElectricBlockEntity) level.getBlockEntity(core); }
    private static HeaterElectricBlockEntity be(Minecraft client) { return client.level.getBlockEntity(core) instanceof HeaterElectricBlockEntity be ? be : null; }
    private static void select(Minecraft client, int slot) { client.player.getInventory().selected = slot; client.player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(slot)); }
    private static void use(Minecraft client, BlockPos at, Direction face) {
        require(client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at).add(Vec3.atLowerCornerOf(face.getNormal()).scale(.5)), face, at, false)).consumesAction(), "Genuine heater use rejected at " + at);
    }
    private static void sneakUse(Minecraft client) {
        require(client.player.getMainHandItem().isEmpty() && client.player.getOffhandItem().isEmpty(), "Recovery requires both actual hands empty");
        boolean previousInput = client.player.input.shiftKeyDown, previousKey = client.options.keyShift.isDown();
        client.options.keyShift.setDown(true); client.player.input.shiftKeyDown = true; client.player.setShiftKeyDown(true);
        client.player.connection.send(new net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket(client.player, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.PRESS_SHIFT_KEY));
        try { require(client.player.isShiftKeyDown(), "Recovery use did not observe genuine local shift input"); use(client, core, Direction.SOUTH); }
        finally {
            client.player.input.shiftKeyDown = previousInput; client.options.keyShift.setDown(previousKey); client.player.setShiftKeyDown(previousInput);
            client.player.connection.send(new net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket(client.player, previousInput
                    ? net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.PRESS_SHIFT_KEY : net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.RELEASE_SHIFT_KEY));
        }
    }
    /** Called by the existing Anvil category only after its original overlay actually renders. */
    public static void renderedAnvil(com.hbm_m.recipe.AnvilRecipe recipe,
            mezz.jei.api.gui.ingredient.IRecipeSlotsView slots, net.minecraft.client.gui.GuiGraphics graphics) {
        if (!Boolean.getBoolean("hbm_m.clientSmoke") || phase != 16 || jeiRecipe == null || !recipe.getId().equals(jeiRecipe.getId())) return;
        var inputs = slots.getSlotViews(mezz.jei.api.recipe.RecipeIngredientRole.INPUT);
        var outputs = slots.getSlotViews(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT);
        var catalysts = slots.getSlotViews(mezz.jei.api.recipe.RecipeIngredientRole.CATALYST);
        var requirements = recipe.getInventoryRequirements();
        require(recipe.getRequiredTier() == com.hbm_m.block.machines.anvils.AnvilTier.OIL
                        && recipe.getOverlay() == com.hbm_m.recipe.AnvilRecipe.OverlayType.CONSTRUCTION
                        && !recipe.requiresBlueprint() && requirements.size() == 5 && inputs.size() == 5
                        && outputs.size() == 1 && catalysts.size() == 1 && slots.getSlotViews().size() == 7,
                "Actual heater Anvil JEI draw lost its original tier3 five-input construction bill");
        int[] counts = {4, 8, 8, 8, 1};
        String[] tags = {"ingots/plastic", "ingots/copper", "plates/steel"};
        for (int i = 0; i < inputs.size(); i++) {
            var alternatives = inputs.get(i).getItemStacks().toList(); var requirement = requirements.get(i);
            require(requirement.count() == counts[i] && !alternatives.isEmpty() && inputs.get(i).getAllIngredients().count() == alternatives.size(),
                    "Heater Anvil JEI input has empty/fake/count-mismatched ingredients: " + i);
            for (var stack : alternatives) {
                require(!stack.isEmpty() && !stack.is(Items.BARRIER) && stack.getCount() == counts[i] && requirement.matches(stack),
                        "Actual Anvil display contains a barrier or wrong heater bill alternative: " + i + "/" + stack);
                if (i < 3) require(stack.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                        ResourceLocation.fromNamespaceAndPath("forge", tags[i]))), "Source tagged heater material lost interchangeability");
                else require(stack.is(i == 3 ? ModItems.COIL_TUNGSTEN.get() : ModItems.INTEGRATED_CIRCUIT.get()), "Exact original heater component changed");
            }
            var expected = requirement.displayStacks();
            require(alternatives.size() == expected.size() && expected.stream().allMatch(want -> alternatives.stream()
                    .anyMatch(actual -> ItemStack.isSameItemSameTags(want, actual) && want.getCount() == actual.getCount())),
                    "Actual Anvil JEI draw omitted an accepted material alternative: " + i);
            require(inputs.get(i).getDisplayedItemStack().filter(stack -> !stack.isEmpty() && stack.getCount() == requirement.count()).isPresent(),
                    "Actual selected heater ingredient failed to display its source count");
        }
        var result = outputs.get(0).getItemStacks().toList();
        require(result.size() == 1 && result.get(0).is(ModBlocks.ELECTRIC_HEATER.get().asItem()) && result.get(0).getCount() == 1
                        && recipe.getOutputs().size() == 1 && recipe.getOutputs().get(0).chance() == 1,
                "Heater Anvil JEI output count/chance changed");
        var anvils = catalysts.get(0).getItemStacks().toList();
        require(!anvils.isEmpty() && anvils.stream().allMatch(stack -> !stack.isEmpty() && stack.getCount() == 1
                        && net.minecraft.world.level.block.Block.byItem(stack.getItem()) instanceof com.hbm_m.block.machines.anvils.AnvilBlock block
                        && block.getTier() == com.hbm_m.block.machines.anvils.AnvilTier.OIL), "Actual Anvil JEI catalyst is not original tier3/Oil");
        var client = Minecraft.getInstance(); var matrix = graphics.pose().last().pose();
        var first = new org.joml.Vector4f(0, 0, 0, 1).mul(matrix);
        var last = new org.joml.Vector4f(com.hbm_m.compat.jei.JeiAnvilTextures.RECIPE_WIDTH, com.hbm_m.compat.jei.JeiAnvilTextures.RECIPE_HEIGHT, 0, 1).mul(matrix);
        require(Float.isFinite(first.x()) && Float.isFinite(first.y()) && first.x() >= 0 && first.y() >= 0 && last.x() > first.x()
                        && last.y() > first.y() && last.x() <= client.getWindow().getGuiScaledWidth() && last.y() <= client.getWindow().getGuiScaledHeight(),
                "Actual heater Anvil JEI canvas escapes viewport");
        jeiCanvas = first.x() + "," + first.y() + ".." + last.x() + "," + last.y(); jeiFrames++;
    }

    /** Uses the live existing Anvil category/RecipesGui, not a detached recipe-layout mock. */
    public static boolean verifyAnvilJei(mezz.jei.api.runtime.IJeiRuntime runtime) {
        if (jeiDone) return true;
        if (runtime == null) return false;
        var client = Minecraft.getInstance();
        if (jeiRecipe == null) {
            var id = ResourceLocation.fromNamespaceAndPath("hbm_m", "anvil/oil/electric_heater");
            jeiRecipe = runtime.getRecipeManager().createRecipeLookup(com.hbm_m.compat.jei.AnvilJeiCategory.RECIPE_TYPE).get()
                    .filter(recipe -> recipe.getId().equals(id)).findFirst().orElseThrow(() -> new AssertionError("Source heater Anvil recipe is absent from live JEI"));
            var category = runtime.getRecipeManager().getRecipeCategory(com.hbm_m.compat.jei.AnvilJeiCategory.RECIPE_TYPE);
            require(category.getTitle().getString().equals(Component.translatable("container.hbm_m.anvil_block").getString()),
                    "Shared Anvil category incorrectly advertises a single lower tier");
            runtime.getRecipesGui().showRecipes(category, List.of(jeiRecipe), List.of());
        }
        org.lwjgl.glfw.GLFW.glfwSetCursorPos(client.getWindow().getWindow(), 4 + (jeiTicks & 1), 4);
        if (jeiCapturing) {
            if (!jeiSaved.get()) return false;
            client.setScreen(null); jeiDone = true;
            MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_ANVIL_JEI_PASS actualSelectedRecipe=true originalTier3OilCatalyst=true countedBill4Plastic8Copper8Steel8TungstenCoils1Circuit=true tagAlternativesActuallyDrawn=true originalConstructionOverlay=true output1=true actualCanvas={} frames={} screenshot=true", jeiCanvas, jeiFrames);
            return true;
        }
        if (++jeiTicks >= 12 && jeiFrames >= 2) {
            anvilWindow(client); jeiCapturing = true;
            Screenshot.grab(client.gameDirectory, "hbm-electric-heater-anvil-jei.png", client.getMainRenderTarget(), message -> { saved.incrementAndGet(); jeiSaved.set(true); });
        }
        return false;
    }
    private static void anvilWindow(Minecraft client) {
        try {
            require(client.screen != null && client.screen.getClass().getName().equals("mezz.jei.gui.recipes.RecipesGui"), "Actual selected Anvil RecipesGui is absent");
            var field = client.screen.getClass().getDeclaredField("area"); field.setAccessible(true);
            var area = field.get(client.screen); var type = area.getClass();
            int x = (Integer) type.getMethod("getX").invoke(area), y = (Integer) type.getMethod("getY").invoke(area);
            int width = (Integer) type.getMethod("getWidth").invoke(area), height = (Integer) type.getMethod("getHeight").invoke(area);
            require(x >= 0 && y >= 0 && width > 0 && height > 0 && x + width <= client.getWindow().getGuiScaledWidth()
                            && y + height <= client.getWindow().getGuiScaledHeight(), "Whole heater Anvil JEI window escapes viewport");
            MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_ANVIL_VIEWPORT_PASS selected={} bounds={}x{}+{},{} actualDrawCanvas={} frames={}", jeiRecipe.getId(), width, height, x, y, jeiCanvas, jeiFrames);
        } catch (ReflectiveOperationException error) { throw new AssertionError(error); }
    }
    private static boolean anvilJei() {
        try { return (Boolean) Class.forName("com.hbm_m.compat.jei.HbmJeiPlugin").getMethod("verifyElectricHeaterClientSmoke").invoke(null); }
        catch (ReflectiveOperationException error) { throw new AssertionError("Electric heater actual Anvil JEI proof failed", error); }
    }
    private static void capture(Minecraft client, String file) { org.lwjgl.glfw.GLFW.glfwSetCursorPos(client.getWindow().getWindow(), 4, 4); Screenshot.grab(client.gameDirectory, file, client.getMainRenderTarget(), message -> saved.incrementAndGet()); }
    private static void advance(int next) { phase = next; confirmed.set(false); }
    private static void observe(Minecraft client, BooleanSupplier check) {
        if (confirmed.get() || !probing.compareAndSet(false, true)) return; int expected = phase;
        client.getSingleplayerServer().execute(() -> { try { if (phase == expected && !confirmed.get() && check.getAsBoolean()) confirmed.set(true); } catch (Throwable error) { failure.compareAndSet(null, error); } finally { probing.set(false); } });
    }
    private static void guarded(Runnable task) { try { task.run(); } catch (Throwable error) { failure.compareAndSet(null, error); } }
    private static void restore(ServerPlayer player) {
        player.closeContainer(); for (int i = 0; i < 36; i++) player.getInventory().setItem(i, inventory[i]); player.setItemInHand(InteractionHand.OFF_HAND, offhand);
        player.getInventory().selected = selected; player.removeAllEffects(); for (var effect : effects) player.addEffect(new MobEffectInstance(effect));
        player.setHealth(health); player.setAbsorptionAmount(absorption); player.getFoodData().setFoodLevel(food); player.getFoodData().setSaturation(saturation); player.setRemainingFireTicks(fire);
        com.hbm_m.radiation.PlayerHandler.setPlayerRads(player, dose); com.hbm_m.extprop.HbmLivingProps.setRadEnv(player, radEnv); com.hbm_m.extprop.HbmLivingProps.setRadBuf(player, radBuf);
        player.setNoGravity(gravity); player.setInvulnerable(invulnerable); player.setDeltaMovement(Vec3.ZERO); player.teleportTo(level, previous.x, previous.y, previous.z, yaw, pitch); restored.set(true);
    }
    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
