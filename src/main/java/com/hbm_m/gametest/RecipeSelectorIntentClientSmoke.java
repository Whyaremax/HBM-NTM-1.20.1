package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineAdvancedAssemblerBlockEntity;
import com.hbm_m.blockentity.machines.MachineChemicalFactoryBlockEntity;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.GUIMachineAdvancedAssembler;
import com.hbm_m.inventory.gui.GUIMachineChemicalFactory;
import com.hbm_m.inventory.gui.GUIMachineChemicalPlant;
import com.hbm_m.inventory.gui.GUIScreenRecipeSelector;
import com.hbm_m.main.MainRegistry;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Real menu/packet regression: stale displayed snapshots are never authoritative writes. */
public final class RecipeSelectorIntentClientSmoke {
    private static final int TIMEOUT_CLIENT_TICKS = 2400;
    private static final String[] KINDS = {"chemical", "advanced_assembler", "factory"};
    private static final BlockPos[] POSITIONS = new BlockPos[3];
    private static final ResourceLocation[] RECIPES = new ResourceLocation[3];
    private static final ResourceLocation[] STALE = new ResourceLocation[3];
    private static final ResourceLocation CHEMICAL = chemicalId("bomb_crude_oil_fractionation");
    private static final ResourceLocation OTHER_CHEMICAL = chemicalId("bomb_light_oil_reforming");
    private static final ResourceLocation OTHER_LANE = chemicalId("chem_polymer");
    private static volatile int phase, kind;
    private static int ticks, after, mode, action, noopAcks, editAcks, lastPhase = -1;
    private static volatile long unchangedSince = Long.MIN_VALUE;
    private static volatile String diagnostic = "not observed";
    private static volatile String serverTravelDiagnostic = "not observed";
    private static volatile ServerLevel level;
    private static final AtomicBoolean prepared = new AtomicBoolean(), probing = new AtomicBoolean();
    private static final AtomicBoolean confirmed = new AtomicBoolean(), restored = new AtomicBoolean();
    private static final AtomicInteger frames = new AtomicInteger(), saved = new AtomicInteger();
    private static final AtomicReference<Throwable> failure = new AtomicReference<>();
    private static Screen parent;
    private static GUIScreenRecipeSelector selector;
    private static Vec3 previousPosition;
    private static float previousYaw, previousPitch, previousHealth, previousAbsorption, previousSaturation;
    private static float previousDose, previousRadEnv, previousRadBuf;
    private static int previousFood, previousFire;
    private static boolean previousGravity, previousInvulnerable;
    private static int previousSelected;
    private static ItemStack previousHotbar = ItemStack.EMPTY;
    private static List<MobEffectInstance> previousEffects;
    private static final java.util.function.Consumer<net.minecraftforge.client.event.ScreenEvent.Render.Post> SCREEN = event -> {
        if (event.getScreen() instanceof GUIScreenRecipeSelector || matchesParent(event.getScreen())) frames.incrementAndGet();
    };

    private RecipeSelectorIntentClientSmoke() {}

    public static boolean verify(Minecraft client) {
        if (phase == 99) return true;
        if (failure.get() != null) throw new AssertionError("Selector intent server observation failed", failure.get());
        require(++ticks <= TIMEOUT_CLIENT_TICKS, "Selector intent timeout phase=" + phase + " kind=" + kind
                + " mode=" + mode + " action=" + action + " state=" + diagnostic);
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.level == null) return false;
        if (lastPhase != phase) {
            lastPhase = phase;
            MainRegistry.LOGGER.info("HBM_SELECTOR_INTENT_PHASE phase={} kind={} mode={} action={} tick={}", phase, kind, mode, action, ticks);
        }
        var uuid = client.player.getUUID();
        if (phase == 0) {
            previousPosition = client.player.position(); previousYaw = client.player.getYRot(); previousPitch = client.player.getXRot();
            var base = client.player.blockPosition().offset(-192, 8, 192);
            POSITIONS[0] = base; POSITIONS[1] = base.east(24); POSITIONS[2] = base.east(48);
            MinecraftForge.EVENT_BUS.addListener(SCREEN);
            advance(1);
            server.execute(() -> guarded(() -> prepare(server.getPlayerList().getPlayer(uuid), base)));
        } else if (phase == 1 && prepared.get()) {
            client.player.setNoGravity(true); client.player.setDeltaMovement(Vec3.ZERO);
            selectEmptyHand(client);
            observe(client, () -> {
                var plant = (MachineChemicalPlantBlockEntity) machine(level);
                diagnostic = "initial paid checkpoint progress=" + plant.getProgress() + " energy=" + plant.getEnergyStored();
                if (plant.getEnergyStored() != 0 || plant.getProgress() != 10) return false;
                verifyUnchanged();
                return true;
            });
            if (confirmed.get()) { advance(2); travel(client); }
        } else if (phase == 2) {
            client.player.setNoGravity(true); client.player.setDeltaMovement(Vec3.ZERO); selectEmptyHand(client);
            diagnostic = "travel client=" + travelState(client.level, client.player) + " screen=" + client.screen
                    + " menu=" + client.player.containerMenu.getClass().getSimpleName() + "; server=" + serverTravelDiagnostic;
            observe(client, () -> { var player=server.getPlayerList().getPlayer(uuid); serverTravelDiagnostic=travelState(level,player)+",menu="+player.containerMenu.getClass().getSimpleName(); return travelReady(level, player); });
            if (confirmed.get() && travelReady(client.level, client.player)) {
                frames.set(0); advance(20);
                var clicked = POSITIONS[kind].south(kind == 2 ? 2 : 1);
                var result = client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(clicked).add(0, 0, .5), Direction.SOUTH, clicked, false));
                require(result.consumesAction(), "Real selector menu use rejected: " + result + "; " + diagnostic);
                MainRegistry.LOGGER.info("HBM_SELECTOR_REAL_MENU_USE kind={} actualOwnedProxy=true emptyHand=true synchronizedTravel=true result={}", KINDS[kind], result);
            }
        } else if (phase == 20 && matchesParent(client.screen) && frames.get() >= 2
                && RECIPES[kind].equals(selection(client.level))) {
            parent = client.screen; mode = 0;
            showSelector(client, null); advance(3); after = ticks + 8;
        } else if (phase == 3 && client.screen == selector && frames.get() >= 2 && ticks >= after) {
            var search = search(selector); search.setValue("bomb"); selector.mouseScrolled(0, 0, -1); selector.mouseScrolled(0, 0, 1); search.setValue("");
            if (mode == 0) Screenshot.grab(client.gameDirectory, "hbm-selector-intent-" + KINDS[kind] + ".png",
                    client.getMainRenderTarget(), message -> saved.incrementAndGet());
            selector.onClose(); selector.onClose();
            require(selector.getSubmittedChangeCount() == 0, "Untouched stale snapshot submitted a C2S selection");
            unchangedSince = Long.MIN_VALUE; advance(4);
        } else if (phase == 4 && matchesParent(client.screen)) {
            observe(client, () -> {
                verifyUnchanged();
                if (unchangedSince == Long.MIN_VALUE) unchangedSince = level.getGameTime();
                return level.getGameTime() - unchangedSince >= 12;
            });
            if (confirmed.get()) {
                noopAcks++;
                MainRegistry.LOGGER.info("HBM_SELECTOR_NO_EDIT_PASS kind={} stale={} sent=0 naturalObservationEpochs=12 paidWorkPreserved=true", KINDS[kind], mode == 0 ? "null" : STALE[kind]);
                if (++mode < 2) { showSelector(client, STALE[kind]); advance(3); after = ticks + 8; }
                else { action = 0; showSelector(client, RECIPES[kind]); advance(5); after = ticks + 8; }
            }
        } else if (phase == 5 && client.screen == selector && frames.get() >= 2 && ticks >= after) {
            if (action < 2) clickRecipe(selector, RECIPES[kind]);
            else require(selector.mouseClicked(selector.getGuiLeft() + 159, selector.getGuiTop() + 79, 0), "Selected-icon clear was not clickable");
            if (action == 0) require(selector.keyPressed(256, 0, 0), "ESC did not commit an actual user edit");
            else selector.onClose();
            selector.onClose();
            require(selector.getSubmittedChangeCount() == 1, "An explicit user edit was lost or submitted more than once");
            advance(6);
        } else if (phase == 6 && matchesParent(client.screen)) {
            var expected = action == 1 ? RECIPES[kind] : null;
            observe(client, () -> {
                verifyOtherLane();
                diagnostic = "edit kind=" + KINDS[kind] + " action=" + action + " expected=" + expected + " actual=" + selection(level);
                if (!Objects.equals(selection(level), expected)) return false;
                if (kind == 0) {
                    var plant = (MachineChemicalPlantBlockEntity) machine(level);
                    require(plant.isRecoveryPaused() == (expected == null) && plant.getProgress() == 0
                            && plant.getEnergyStored() == 0 && plant.getInputTanks()[0].getFluidAmountMb() == 1000,
                            "Intentional clear/reselect changed paid material or recovered cancelled work");
                }
                return true;
            });
            if (confirmed.get() && Objects.equals(selection(client.level), expected)) {
                editAcks++;
                MainRegistry.LOGGER.info("HBM_SELECTOR_EDIT_ACK kind={} action={} sent=1 recipe={} actualServerAndClientAck=true", KINDS[kind], action, expected);
                if (++action < 3) { showSelector(client, action == 1 ? null : RECIPES[kind]); advance(5); after = ticks + 8; }
                else if (++kind < 3) { frames.set(0); advance(2); travel(client); }
                else {
                    client.player.closeContainer(); client.setScreen(null); advance(7);
                    MinecraftForge.EVENT_BUS.unregister(SCREEN);
                    server.execute(() -> guarded(() -> restore(server.getPlayerList().getPlayer(uuid))));
                }
            }
        } else if (phase == 7 && restored.get() && saved.get() == 3 && client.player.position().distanceTo(previousPosition) < .1) {
            require(noopAcks == 6 && editAcks == 9, "Selector regression did not visit all three contexts and edit routes");
            client.player.setNoGravity(previousGravity); client.player.setDeltaMovement(Vec3.ZERO);
            client.player.getInventory().selected = previousSelected;
            phase = 99;
            MainRegistry.LOGGER.info("HBM_SELECTOR_INTENT_CLIENT_PASS actualMenus3=true renderedStaleNullAndOtherSnapshots=true noBEStateFaking=true untouchedSubmissions0=true explicitSubmissions9=true repeatedCloseNoReplay=true finite25000HEEarnedProgress10=true noEditPreservesPaidWork=true realToggleAndIconClear=true factoryOtherLaneUnaffected=true actualClientAndServerAcks=true screenshots3=true playerRestored=true");
            return true;
        }
        return false;
    }

    private static void prepare(ServerPlayer player, BlockPos base) {
        level = player.serverLevel(); player.closeContainer();
        previousGravity = player.isNoGravity(); previousInvulnerable = player.isInvulnerable();
        previousSelected = player.getInventory().selected; previousHotbar = player.getInventory().getItem(8).copy();
        player.getInventory().setItem(8, ItemStack.EMPTY); player.getInventory().selected = 8;
        previousHealth = player.getHealth(); previousAbsorption = player.getAbsorptionAmount(); previousFood = player.getFoodData().getFoodLevel(); previousSaturation = player.getFoodData().getSaturationLevel(); previousFire = player.getRemainingFireTicks();
        previousDose = com.hbm_m.radiation.PlayerHandler.getPlayerRads(player); previousRadEnv = com.hbm_m.extprop.HbmLivingProps.getRadEnv(player); previousRadBuf = com.hbm_m.extprop.HbmLivingProps.getRadBuf(player);
        previousEffects = player.getActiveEffects().stream().map(MobEffectInstance::new).toList(); player.setNoGravity(true); player.setInvulnerable(true);
        var volume = new AABB(base.offset(-8, -1, -8), base.offset(57, 10, 9));
        level.getEntities((net.minecraft.world.entity.Entity) null, volume, entity -> !(entity instanceof net.minecraft.world.entity.player.Player) && volume.contains(entity.position())).forEach(net.minecraft.world.entity.Entity::discard);
        for (int x = -8; x <= 56; x++) for (int z = -8; z <= 8; z++) for (int y = -1; y <= 8; y++)
            level.setBlockAndUpdate(base.offset(x, y, z), (y == -1 ? Blocks.SEA_LANTERN : Blocks.AIR).defaultBlockState());
        Block[] blocks = {ModBlocks.CHEMICAL_PLANT.get(), ModBlocks.ADVANCED_ASSEMBLY_MACHINE.get(), ModBlocks.CHEMICAL_FACTORY.get()};
        for (int i = 0; i < 3; i++) level.setBlockAndUpdate(POSITIONS[i], blocks[i].defaultBlockState());
        var plant = (MachineChemicalPlantBlockEntity) level.getBlockEntity(POSITIONS[0]);
        require(plant.trySetSelectedRecipe(CHEMICAL), "Initial chemical recipe not selectable");
        require(plant.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).orElseThrow(AssertionError::new)
                .fill(new FluidStack(ModFluids.CRUDE_OIL.getSource(), 1000), IFluidHandler.FluidAction.EXECUTE) == 1000, "Real chemical input rejected its finite feed");
        require(plant.getCapability(ForgeCapabilities.ENERGY, Direction.NORTH).orElseThrow(AssertionError::new).receiveEnergy(25000, false) == 25000,
                "Real chemical receiver rejected the finite 25kHE invoice");
        var assembler = (MachineAdvancedAssemblerBlockEntity) level.getBlockEntity(POSITIONS[1]);
        var candidates = assembler.getAvailableRecipes().stream().map(recipe -> recipe.getId()).sorted().limit(2).toList();
        require(candidates.size() == 2, "Advanced assembler lacks two real ordinary recipes");
        RECIPES[0] = CHEMICAL; STALE[0] = OTHER_CHEMICAL; RECIPES[1] = candidates.get(0); STALE[1] = candidates.get(1); RECIPES[2] = CHEMICAL; STALE[2] = OTHER_CHEMICAL;
        assembler.setSelectedRecipe(RECIPES[1]);
        var factory = (MachineChemicalFactoryBlockEntity) level.getBlockEntity(POSITIONS[2]);
        require(factory.setSelectedRecipe(0, CHEMICAL) && factory.setSelectedRecipe(1, OTHER_LANE), "Initial factory lane selections rejected");
        var initial = POSITIONS[0].south(4);
        player.teleportTo(level, initial.getX() + .5, initial.getY(), initial.getZ() + .5, 180, 0);
        prepared.set(true);
    }

    private static void travel(Minecraft client) {
        frames.set(0); var server = client.getSingleplayerServer(); var uuid = client.player.getUUID(); final int context = kind;
        client.player.closeContainer(); client.setScreen(null);
        server.execute(() -> guarded(() -> {
            var player = server.getPlayerList().getPlayer(uuid); player.closeContainer();
            var target = POSITIONS[context].south(4); player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(level, target.getX() + .5, target.getY(), target.getZ() + .5, 180, 0);
        }));
    }

    private static boolean travelReady(Level world, Player player) {
        return player != null && player.level() == world && player.isNoGravity() && player.getInventory().selected == 8
                && player.getMainHandItem().isEmpty() && player.position().distanceTo(Vec3.atBottomCenterOf(POSITIONS[kind].south(4))) < .1
                && RECIPES[kind].equals(selection(world)) && ownedParts(world) >= 0;
    }

    /** Observe all ownership packets, not just a predicted controller block. */
    private static int ownedParts(Level world) {
        var pos = POSITIONS[kind]; if (!world.hasChunkAt(pos) || machine(world) == null) return -1;
        var state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof IMultiblockController controller)) return -1;
        var facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING); var helper = controller.getStructureHelper(); int owned = 0;
        for (var local : helper.getStructureMap().keySet()) {
            if (local.equals(BlockPos.ZERO)) continue;
            var at = helper.getRotatedPos(pos, local, facing);
            if (!world.hasChunkAt(at) || !(world.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part)
                    || !pos.equals(part.getControllerPos()) || part.getPartRole() != controller.getPartRole(local)) return -1;
            owned++;
        }
        return owned;
    }

    private static String travelState(Level world, Player player) {
        return "pos=" + player.position() + ",gravity=" + player.isNoGravity() + ",slot=" + player.getInventory().selected
                + ",hand=" + player.getMainHandItem() + ",chunk=" + world.hasChunkAt(POSITIONS[kind])
                + ",be=" + machine(world) + ",recipe=" + selection(world) + ",ownedParts=" + ownedParts(world);
    }

    private static void selectEmptyHand(Minecraft client) {
        if (client.player.getInventory().selected != 8) {
            client.player.getInventory().selected = 8;
            client.player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(8));
        }
    }

    private static void showSelector(Minecraft client, ResourceLocation snapshot) {
        frames.set(0);
        selector = new GUIScreenRecipeSelector(POSITIONS[kind], snapshot, parent, kind == 2 ? 0 : -1);
        client.setScreen(selector);
    }

    private static EditBox search(GUIScreenRecipeSelector screen) {
        return screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow(AssertionError::new);
    }

    private static void clickRecipe(GUIScreenRecipeSelector screen, ResourceLocation recipe) {
        String path = recipe.getPath(), query = path.length() <= 32 ? path : path.substring(path.length() - 32);
        search(screen).setValue(query);
        for (int i = 0; i < screen.getVisibleRecipeCount(); i++) if (recipe.equals(screen.getVisibleRecipeId(i))) {
            require(screen.mouseClicked(screen.getGuiLeft() + 15 + 18 * (i % 8), screen.getGuiTop() + 25 + 18 * (i / 8), 0), "Actual recipe entry rejected its click");
            return;
        }
        throw new AssertionError("Real selected recipe is absent from searched visible entries: " + recipe);
    }

    private static void verifyUnchanged() {
        require(RECIPES[kind].equals(selection(level)), "Untouched stale selector replaced the authoritative recipe");
        verifyOtherLane();
        if (kind == 0) {
            var plant = (MachineChemicalPlantBlockEntity) machine(level);
            require(plant.getProgress() == 10 && plant.getEnergyStored() == 0 && !plant.isRecoveryPaused()
                    && plant.getInputTanks()[0].getStoredFluid() == ModFluids.CRUDE_OIL.getSource() && plant.getInputTanks()[0].getFluidAmountMb() == 1000
                    && java.util.Arrays.stream(plant.getOutputTanks()).allMatch(tank -> tank.isEmpty()), "Untouched close cancelled or duplicated naturally paid chemical work");
        }
    }

    private static void verifyOtherLane() {
        var factory = (MachineChemicalFactoryBlockEntity) level.getBlockEntity(POSITIONS[2]);
        require(OTHER_LANE.equals(factory.getSelectedRecipeId(1)) && factory.getModule(1).getProgressInt() == 0, "Selector modified an unrelated factory lane");
    }

    private static BlockEntity machine(Level world) { return world.getBlockEntity(POSITIONS[kind]); }
    private static ResourceLocation selection(Level world) {
        return switch (kind) {
            case 0 -> machine(world) instanceof MachineChemicalPlantBlockEntity plant ? plant.getSelectedRecipeId() : null;
            case 1 -> machine(world) instanceof MachineAdvancedAssemblerBlockEntity assembler ? assembler.getSelectedRecipeId() : null;
            case 2 -> machine(world) instanceof MachineChemicalFactoryBlockEntity factory ? factory.getSelectedRecipeId(0) : null;
            default -> throw new AssertionError("Invalid selector context");
        };
    }

    private static boolean matchesParent(Screen screen) {
        return switch (kind) {
            case 0 -> screen instanceof GUIMachineChemicalPlant;
            case 1 -> screen instanceof GUIMachineAdvancedAssembler;
            case 2 -> screen instanceof GUIMachineChemicalFactory;
            default -> false;
        };
    }

    private static void observe(Minecraft client, BooleanSupplier check) {
        if (confirmed.get() || !probing.compareAndSet(false, true)) return;
        int expectedPhase = phase, expectedKind = kind;
        client.getSingleplayerServer().execute(() -> {
            try { if (phase == expectedPhase && kind == expectedKind && !confirmed.get() && check.getAsBoolean()) confirmed.set(true); }
            catch (Throwable error) { failure.compareAndSet(null, error); }
            finally { probing.set(false); }
        });
    }

    private static void advance(int next) { phase = next; confirmed.set(false); }
    private static void guarded(Runnable operation) { try { operation.run(); } catch (Throwable error) { failure.compareAndSet(null, error); } }
    private static ResourceLocation chemicalId(String path) { return ResourceLocation.fromNamespaceAndPath("hbm_m", "chemplant/" + path); }
    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }

    private static void restore(ServerPlayer player) {
        player.closeContainer(); player.setNoGravity(previousGravity); player.setInvulnerable(previousInvulnerable); player.setDeltaMovement(Vec3.ZERO);
        player.getInventory().setItem(8, previousHotbar); player.getInventory().selected = previousSelected;
        player.removeAllEffects(); for (var effect : previousEffects) player.addEffect(new MobEffectInstance(effect));
        player.setHealth(previousHealth); player.setAbsorptionAmount(previousAbsorption); player.getFoodData().setFoodLevel(previousFood); player.getFoodData().setSaturation(previousSaturation); player.setRemainingFireTicks(previousFire);
        com.hbm_m.extprop.HbmLivingProps.setRadEnv(player, previousRadEnv); com.hbm_m.extprop.HbmLivingProps.setRadBuf(player, previousRadBuf); com.hbm_m.radiation.PlayerHandler.setPlayerRads(player, previousDose);
        player.teleportTo(level, previousPosition.x, previousPosition.y, previousPosition.z, previousYaw, previousPitch); restored.set(true);
    }
}
