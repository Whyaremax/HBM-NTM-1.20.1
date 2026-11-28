package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.dfc.DarkFusionBlock.Role;
import com.hbm_m.blockentity.machines.dfc.DarkFusionBlockEntity;
import com.hbm_m.blockentity.machines.dfc.DarkFusionBlockEntity.Status;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.client.render.implementations.DarkFusionRenderer;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.GUIDarkFusion;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidBarrelItem;
import com.hbm_m.main.MainRegistry;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import org.lwjgl.glfw.GLFW;

/** Disposable integrated-world exercise of the real DFC screens and active models. */
public final class DarkFusionClientSmoke {
    private enum Stage {
        SETUP, CORE_INSTALL, LENS, STABILIZER_SETTING, INJECTOR_FILL,
        EMITTER_OFF, EMITTER_SETTING, EMITTER_ON, RECEIVER,
        CORE_START, CORE_RUNNING, WORLD, RECEIVER_RUNNING, CORE_STOP, JEI, RESTORE, DONE
    }

    private static final Map<Role, BlockPos> POSITIONS = new EnumMap<>(Role.class);
    private static final Map<Role, BlockState> BEFORE = new EnumMap<>(Role.class);
    private static final Role[] OPTICS = {Role.EMITTER, Role.RECEIVER, Role.INJECTOR, Role.STABILIZER};
    private static final Set<String> CAPTURES = ConcurrentHashMap.newKeySet();
    private static String scheduledCapture;
    private static boolean captureRequested;
    private static final ItemStack[] PREVIOUS_HOTBAR = new ItemStack[9];
    private static final Map<EquipmentSlot, ItemStack> PREVIOUS_ARMOR = new EnumMap<>(EquipmentSlot.class);
    private static Stage stage = Stage.SETUP;
    private static int ticks;
    private static int waitUntil;
    private static boolean clicked;
    private static boolean interactionSent;
    private static boolean previousInvulnerable;
    private static boolean previousGravity;
    private static boolean previousHideGui;
    private static long previousDayTime;
    private static ItemStack previousOffhand;
    private static Vec3 previousPos;
    private static float previousYaw;
    private static float previousPitch;
    private static int previousSelection;
    private static volatile boolean serverReady;
    private static volatile boolean restored;
    private static volatile boolean sustaining;
    private static volatile ServerLevel fixtureLevel;
    private static long exported;

    private DarkFusionClientSmoke() {}

    public static boolean verify(Minecraft client) {
        require(++ticks < 1_200, "DFC client smoke timed out at " + stage + " with " + client.screen);
        switch (stage) {
            case SETUP -> {
                prepare(client);
                advance(Stage.CORE_INSTALL);
            }
            case CORE_INSTALL -> {
                var screen = open(client, Role.CORE);
                if (screen == null) break;
                require(screen.getMenu().slots.size() == 39 && screen.getMenu().status() == Status.OFFLINE,
                        "Core did not open in a synced idle state");
                for (int slot = 0; slot < 3; slot++) clickSlot(client, 30 + slot, ClickType.QUICK_MOVE);
                visit(client, Role.STABILIZER, Stage.LENS);
            }
            case LENS -> {
                var screen = open(client, Role.STABILIZER);
                if (screen == null) break;
                require(screen.getMenu().slots.size() == 37
                        && screen.getMenu().capacity() == DarkFusionBlockEntity.STABILIZER_STARTUP
                        && screen.getMenu().stored() == DarkFusionBlockEntity.STABILIZER_STARTUP,
                        "Stabilizer lost its long energy reading");
                clickSlot(client, 31, ClickType.QUICK_MOVE);
                setBeam(screen, 75, 96);
                advance(Stage.STABILIZER_SETTING);
            }
            case STABILIZER_SETTING -> {
                if (client.screen instanceof GUIDarkFusion screen && screen.getMenu().setting() == 96) {
                    require(screen.getMenu().getSlot(0).getItem().is(ModItems.AMS_LENS.get()), "Lens placement did not sync");
                    if (!capture(client, "stabilizer")) break;
                    visit(client, Role.INJECTOR, Stage.INJECTOR_FILL);
                }
            }
            case INJECTOR_FILL -> {
                var screen = open(client, Role.INJECTOR);
                if (screen == null) break;
                require(screen.getMenu().slots.size() == 40, "Injector container IO slots are missing");
                if (!clicked) {
                    // open() returns only after the menu is live. Place each filled barrel in its own input.
                    placeFromHotbar(client, 4, 0);
                    placeFromHotbar(client, 5, 2);
                    clicked = true;
                }
                if (screen.getMenu().getSlot(1).hasItem() && screen.getMenu().getSlot(3).hasItem()) {
                    require(emptyBarrel(screen.getMenu().getSlot(1).getItem())
                            && emptyBarrel(screen.getMenu().getSlot(3).getItem()),
                            "Fuel containers did not return through the two injector outputs");
                    if (!capture(client, "injector")) break;
                    visit(client, Role.EMITTER, Stage.EMITTER_OFF);
                }
            }
            case EMITTER_OFF -> {
                var screen = open(client, Role.EMITTER);
                if (screen == null) break;
                require(screen.getMenu().slots.size() == 36 && screen.getMenu().armed()
                        && screen.getMenu().stored() == DarkFusionBlockEntity.EMITTER_STARTUP
                        && screen.getMenu().tank(0).getFluid() == ModFluids.CRYOGEL.getSource(),
                        "Emitter's startup buffer or coolant is missing");
                panelClick(screen, 142, 61);
                advance(Stage.EMITTER_SETTING);
            }
            case EMITTER_SETTING -> {
                if (client.screen instanceof GUIDarkFusion screen && !screen.getMenu().armed() && ticks >= waitUntil) {
                    setBeam(screen, 60, 99);
                    advance(Stage.EMITTER_ON);
                }
            }
            case EMITTER_ON -> {
                if (client.screen instanceof GUIDarkFusion screen && ticks >= waitUntil) {
                    if (!clicked && screen.getMenu().setting() == 99) {
                        setBeam(screen, 60, 100);
                        panelClick(screen, 142, 61);
                        clicked = true;
                    }
                    if (clicked && screen.getMenu().setting() == 100 && screen.getMenu().armed()) {
                        if (!capture(client, "emitter")) break;
                        visit(client, Role.RECEIVER, Stage.RECEIVER);
                    }
                }
            }
            case RECEIVER -> {
                var screen = open(client, Role.RECEIVER);
                if (screen == null) break;
                require(screen.getMenu().slots.size() == 36
                        && screen.getMenu().tank(0).getFluid() == ModFluids.CRYOGEL.getSource()
                        && screen.getMenu().tank(0).getAmount() == 64_000,
                        "Receiver Cryogel meter mismatch. Actual " + screen.getMenu().tank(0).getAmount()
                                + " mB / " + screen.getMenu().tankCapacity(0)
                                + ", menu slots " + screen.getMenu().slots.size());
                visit(client, Role.CORE, Stage.CORE_START);
            }
            case CORE_START -> {
                var screen = open(client, Role.CORE);
                if (screen == null) break;
                require(screen.getMenu().getSlot(0).getItem().is(ModItems.AMS_CATALYST_COPPER.get())
                        && screen.getMenu().getSlot(1).getItem().is(ModItems.AMS_CORE_SING.get())
                        && screen.getMenu().getSlot(2).getItem().is(ModItems.AMS_CATALYST_IRON.get())
                        && screen.getMenu().tank(0).getFluid() == ModFluids.DEUTERIUM.getSource()
                        && screen.getMenu().tank(1).getFluid() == ModFluids.TRITIUM.getSource(),
                        "Core catalysts, core insert, or injected fuel failed ordinary menu use");
                DarkFusionRenderer.resetSmoke();
                onServer(client, player -> {
                    fill(Role.INJECTOR, ModFluids.DEUTERIUM.getSource(), 96_000);
                    fill(Role.INJECTOR, ModFluids.TRITIUM.getSource(), 96_000);
                    sustaining = true;
                });
                panelClick(screen, 143, 93);
                advance(Stage.CORE_RUNNING);
            }
            case CORE_RUNNING -> {
                if (client.screen instanceof GUIDarkFusion screen && ticks >= waitUntil
                        && screen.getMenu().status() == Status.RUNNING) {
                    require(screen.getMenu().armed()
                            && screen.getMenu().heat() > 0 && screen.getMenu().field() > screen.getMenu().heat()
                            && screen.getMenu().output() == DarkFusionBlockEntity.OUTPUT_PER_TICK,
                            "Core panel did not sync the exact 64-bit gross output and containment readings");
                    if (!capture(client, "core")) break;
                    var core = POSITIONS.get(Role.CORE);
                    move(client, core.offset(9, 7, 12), Vec3.atCenterOf(core));
                    advance(Stage.WORLD);
                }
            }
            case WORLD -> {
                if (serverReady && ticks >= waitUntil && DarkFusionRenderer.observedActive(Role.CORE)
                        && DarkFusionRenderer.observedActive(Role.EMITTER)
                        && DarkFusionRenderer.observedActive(Role.INJECTOR)
                        && DarkFusionRenderer.observedActive(Role.STABILIZER)) {
                    if (!capture(client, "world")) break;
                    visit(client, Role.RECEIVER, Stage.RECEIVER_RUNNING);
                }
            }
            case RECEIVER_RUNNING -> {
                var screen = open(client, Role.RECEIVER);
                if (screen == null || screen.getMenu().output() != DarkFusionBlockEntity.OUTPUT_PER_TICK) break;
                require(screen.getMenu().capacity() >= DarkFusionBlockEntity.OUTPUT_PER_TICK
                        && screen.getMenu().tank(0).getAmount() < 64_000, "Receiver buffer and cryogel consumption did not sync");
                if (!capture(client, "receiver")) break;
                visit(client, Role.CORE, Stage.CORE_STOP);
            }
            case CORE_STOP -> {
                var screen = open(client, Role.CORE);
                if (screen == null) break;
                if (!clicked) {
                    panelClick(screen, 143, 93);
                    clicked = true;
                }
                if (!screen.getMenu().armed() && screen.getMenu().output() == 0) {
                    sustaining = false;
                    close(client);
                    advance(Stage.JEI);
                }
            }
            case JEI -> {
                if (net.minecraftforge.fml.ModList.get().isLoaded("jei")
                        && !com.hbm_m.compat.jei.HbmJeiPlugin.verifyDarkFusionClientSmoke()) break;
                advance(Stage.RESTORE);
                restore(client);
            }
            case RESTORE -> {
                if (!restored || CAPTURES.size() != 6) break;
                MinecraftForge.EVENT_BUS.unregister(SupplyListener.class);
                MainRegistry.LOGGER.info("HBM_DARK_FUSION_CLIENT_PASS survival=true panels=5 originalDirectionalMeshes=true "
                        + "realSlotAndButtonClicks=true activeBeams=true outputFEt={} observedExport={} jei={}",
                        DarkFusionBlockEntity.OUTPUT_PER_TICK, exported, net.minecraftforge.fml.ModList.get().isLoaded("jei"));
                stage = Stage.DONE;
                return true;
            }
            case DONE -> { return true; }
        }
        return false;
    }

    private static void prepare(Minecraft client) {
        require(client.gameMode.getPlayerMode() == GameType.SURVIVAL, "DFC fixture requires a Survival world");
        verifyAssets(client);
        MinecraftForge.EVENT_BUS.register(SupplyListener.class);
        onServer(client, player -> {
            fixtureLevel = player.serverLevel();
            BlockPos core = player.blockPosition().offset(48, 0, 48)
                    .atY(fixtureLevel.getMaxBuildHeight() - 32);
            POSITIONS.put(Role.CORE, core);
            POSITIONS.put(Role.EMITTER, core.west(4));
            POSITIONS.put(Role.RECEIVER, core.east(4));
            POSITIONS.put(Role.INJECTOR, core.south(4));
            POSITIONS.put(Role.STABILIZER, core.north(4));

            previousPos = player.position();
            previousYaw = player.getYRot();
            previousPitch = player.getXRot();
            previousGravity = player.isNoGravity();
            previousInvulnerable = player.isInvulnerable();
            previousOffhand = player.getOffhandItem().copy();
            previousSelection = player.getInventory().selected;
            previousDayTime = fixtureLevel.getDayTime();
            fixtureLevel.setDayTime(6000);
            equipHazmat(player);
            player.setNoGravity(true);
            player.setInvulnerable(true);
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            for (int i = 0; i < PREVIOUS_HOTBAR.length; i++) {
                PREVIOUS_HOTBAR[i] = player.getInventory().getItem(i).copy();
                player.getInventory().setItem(i, ItemStack.EMPTY);
            }
            player.getInventory().selected = 8;
            player.getInventory().setItem(0, new ItemStack(ModItems.AMS_CATALYST_COPPER.get()));
            player.getInventory().setItem(1, new ItemStack(ModItems.AMS_CORE_SING.get()));
            player.getInventory().setItem(2, new ItemStack(ModItems.AMS_CATALYST_IRON.get()));
            player.getInventory().setItem(3, new ItemStack(ModItems.AMS_LENS.get()));
            player.getInventory().setItem(4, fuelBarrel(ModFluids.DEUTERIUM.getSource()));
            player.getInventory().setItem(5, fuelBarrel(ModFluids.TRITIUM.getSource()));

            setFloor(true);
            place(Role.CORE, Direction.NORTH);
            place(Role.EMITTER, Direction.EAST);
            place(Role.RECEIVER, Direction.WEST);
            place(Role.INJECTOR, Direction.NORTH);
            place(Role.STABILIZER, Direction.SOUTH);
            charge(Role.EMITTER, DarkFusionBlockEntity.EMITTER_STARTUP);
            charge(Role.STABILIZER, DarkFusionBlockEntity.STABILIZER_STARTUP);
            require(fill(Role.EMITTER, ModFluids.CRYOGEL.getSource(), 64_000) == 64_000
                    && fill(Role.RECEIVER, ModFluids.CRYOGEL.getSource(), 64_000) == 64_000,
                    "DFC fixture optical ports rejected their cryogel");
            teleport(player, approach(Role.CORE), Vec3.atCenterOf(core));
            serverReady = true;
        });
        client.player.getInventory().selected = 8;
        client.player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(8));
    }

    private static void verifyAssets(Minecraft client) {
        var manager = client.getModelManager();
        for (Role role : Role.values()) {
            Block block = block(role);
            var id = BuiltInRegistries.BLOCK.getKey(block);
            var item = manager.getModel(new ModelResourceLocation(id, "inventory"));
            require(item != manager.getMissingModel(), "Missing DFC item model " + id);
            if (role == Role.CORE) continue;
            for (Direction direction : Direction.values()) {
                var state = block.defaultBlockState().setValue(BlockStateProperties.FACING, direction);
                var model = client.getBlockRenderer().getBlockModel(state);
                require(model != manager.getMissingModel(), "Missing DFC world model for " + role + " " + direction);
                var quads = model.getQuads(state, null, RandomSource.create(23), ModelData.EMPTY, null);
                double front = Double.NEGATIVE_INFINITY;
                for (var quad : quads) {
                    require(!quad.getSprite().contents().name().equals(MissingTextureAtlasSprite.getLocation()),
                            "Unresolved DFC mesh sprite " + id);
                    int[] vertices = quad.getVertices();
                    int stride = vertices.length / 4;
                    for (int i = 0; i < 4; i++) {
                        int offset = stride * i;
                        var point = new Vec3(Float.intBitsToFloat(vertices[offset]) - .5,
                                Float.intBitsToFloat(vertices[offset + 1]) - .5,
                                Float.intBitsToFloat(vertices[offset + 2]) - .5);
                        front = Math.max(front, point.dot(Vec3.atLowerCornerOf(direction.getNormal())));
                    }
                }
                require(quads.size() > 50 && front > .64,
                        "Legacy DFC front aperture did not bake facing " + direction + " for " + role + "; tip=" + front);
            }
        }
    }

    private static GUIDarkFusion open(Minecraft client, Role role) {
        if (client.screen instanceof GUIDarkFusion screen && screen.getMenu().role() == role) {
            if (!screen.getMenu().synced() || ticks < waitUntil) return null;
            require(screen.fitsViewport(), "DFC panel is clipped for " + role);
            return screen;
        }
        if (interactionSent || !serverReady || ticks < waitUntil) return null;
        BlockPos pos = POSITIONS.get(role);
        if (client.player.distanceToSqr(Vec3.atCenterOf(pos)) > 28 || client.level.getBlockEntity(pos) == null) return null;
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(.5, 0, 0), Direction.EAST, pos, false);
        require(client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit).consumesAction(),
                "Survival right-click did not open DFC " + role);
        interactionSent = true;
        waitUntil = ticks + 6;
        return null;
    }

    private static void visit(Minecraft client, Role role, Stage next) {
        move(client, approach(role), Vec3.atCenterOf(POSITIONS.get(role)));
        advance(next);
    }

    private static BlockPos approach(Role role) {
        return POSITIONS.get(role).offset(2, 0, 2);
    }

    private static void move(Minecraft client, BlockPos position, Vec3 look) {
        close(client);
        serverReady = false;
        onServer(client, player -> {
            teleport(player, position, look);
            serverReady = true;
        });
    }

    private static void teleport(ServerPlayer player, BlockPos position, Vec3 look) {
        player.closeContainer();
        Vec3 target = Vec3.atBottomCenterOf(position);
        Vec3 angle = look.subtract(target.add(0, player.getEyeHeight(), 0));
        float yaw = (float) Math.toDegrees(Math.atan2(-angle.x, angle.z));
        float pitch = (float) Math.toDegrees(-Math.atan2(angle.y, angle.horizontalDistance()));
        player.teleportTo(player.serverLevel(), target.x, target.y, target.z, yaw, pitch);
    }

    private static void close(Minecraft client) {
        if (client.screen instanceof GUIDarkFusion) client.player.closeContainer();
        client.setScreen(null);
    }

    private static void advance(Stage next) {
        stage = next;
        clicked = false;
        interactionSent = false;
        waitUntil = ticks + 8;
    }

    private static void panelClick(GUIDarkFusion screen, int x, int y) {
        require(screen.mouseClicked(screen.panelLeft() + x, screen.panelTop() + y, 0),
                "DFC panel click missed widget at " + x + "," + y);
    }

    private static void setBeam(GUIDarkFusion screen, int x, int percent) {
        panelClick(screen, x, 59);
        screen.keyPressed(GLFW.GLFW_KEY_END, 0, 0);
        for (int i = 0; i < 3; i++) screen.keyPressed(GLFW.GLFW_KEY_BACKSPACE, 0, 0);
        for (char digit : Integer.toString(percent).toCharArray()) screen.charTyped(digit, 0);
        screen.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0);
    }

    private static ItemStack fuelBarrel(net.minecraft.world.level.material.Fluid fluid) {
        ItemStack barrel = new ItemStack(ModItems.FLUID_BARREL.get());
        require(barrel.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new)
                .fill(new FluidStack(fluid, 1_000), FluidAction.EXECUTE) == 1_000, "Test barrel rejected DFC fuel");
        return barrel;
    }

    private static boolean emptyBarrel(ItemStack stack) {
        return stack.is(ModItems.FLUID_BARREL.get()) && FluidBarrelItem.getFluid(stack).isEmpty();
    }

    private static void placeFromHotbar(Minecraft client, int hotbar, int slot) {
        clickSlot(client, client.player.containerMenu.slots.size() - 9 + hotbar, ClickType.PICKUP);
        clickSlot(client, slot, ClickType.PICKUP);
    }

    private static void clickSlot(Minecraft client, int slot, ClickType type) {
        client.gameMode.handleInventoryMouseClick(client.player.containerMenu.containerId, slot, 0, type, client.player);
    }

    private static boolean capture(Minecraft client, String view) {
        if (CAPTURES.contains(view)) {
            if (view.equals("world")) client.options.hideGui = previousHideGui;
            return true;
        }
        if (!view.equals(scheduledCapture)) {
            if (view.equals("world")) {
                previousHideGui = client.options.hideGui;
                client.options.hideGui = true;
            }
            GLFW.glfwSetCursorPos(client.getWindow().getWindow(), 4, 4);
            scheduledCapture = view;
            captureRequested = false;
            waitUntil = ticks + 3;
        } else if (ticks >= waitUntil && !captureRequested) {
            Screenshot.grab(client.gameDirectory, "hbm-dfc-" + view + ".png",
                    client.getMainRenderTarget(), message -> CAPTURES.add(view));
            captureRequested = true;
        }
        return false;
    }

    private static Block block(Role role) {
        return switch (role) {
            case CORE -> ModBlocks.DFC_CORE.get();
            case EMITTER -> ModBlocks.DFC_EMITTER.get();
            case INJECTOR -> ModBlocks.DFC_INJECTOR.get();
            case RECEIVER -> ModBlocks.DFC_RECEIVER.get();
            case STABILIZER -> ModBlocks.DFC_STABILIZER.get();
        };
    }

    private static DarkFusionBlockEntity machine(Role role) {
        return (DarkFusionBlockEntity) fixtureLevel.getBlockEntity(POSITIONS.get(role));
    }

    private static void setFloor(boolean create) {
        BlockPos core = POSITIONS.get(Role.CORE);
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                BlockPos pos = core.offset(x, -1, z);
                if (create) require(fixtureLevel.getBlockState(pos).isAir(), "DFC fixture floor collided with an existing block at " + pos);
                Block block = create ? (x == 0 || z == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_STONE) : Blocks.AIR;
                fixtureLevel.setBlockAndUpdate(pos, block.defaultBlockState());
            }
        }
    }

    private static void place(Role role, Direction facing) {
        BlockPos pos = POSITIONS.get(role);
        BEFORE.put(role, fixtureLevel.getBlockState(pos));
        require(BEFORE.get(role).isAir(), "DFC client fixture collided with an existing block at " + pos);
        fixtureLevel.setBlockAndUpdate(pos, block(role).defaultBlockState().setValue(BlockStateProperties.FACING, facing));
    }

    private static long charge(Role role, long amount) {
        return machine(role).getCapability(ModCapabilities.HBM_ENERGY_RECEIVER, Direction.DOWN)
                .orElseThrow(AssertionError::new).receiveEnergy(amount, false);
    }

    private static int fill(Role role, net.minecraft.world.level.material.Fluid fluid, int amount) {
        return machine(role).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.DOWN).orElseThrow(AssertionError::new)
                .fill(new FluidStack(fluid, amount), FluidAction.EXECUTE);
    }

    private static void onServer(Minecraft client, java.util.function.Consumer<ServerPlayer> action) {
        var server = client.getSingleplayerServer();
        var id = client.player.getUUID();
        server.execute(() -> action.accept(server.getPlayerList().getPlayer(id)));
    }

    private static void equipHazmat(ServerPlayer player) {
        var suit = Map.of(
                EquipmentSlot.HEAD, ModItems.HAZMAT_HELMET.get(),
                EquipmentSlot.CHEST, ModItems.HAZMAT_CHESTPLATE.get(),
                EquipmentSlot.LEGS, ModItems.HAZMAT_LEGGINGS.get(),
                EquipmentSlot.FEET, ModItems.HAZMAT_BOOTS.get());
        suit.forEach((slot, item) -> {
            PREVIOUS_ARMOR.put(slot, player.getItemBySlot(slot).copy());
            player.setItemSlot(slot, new ItemStack(item));
        });
    }

    private static void restore(Minecraft client) {
        onServer(client, player -> {
            for (Role role : Role.values()) {
                BlockPos pos = POSITIONS.get(role);
                var machine = machine(role);
                for (int i = 0; i < machine.getInventory().getSlots(); i++) machine.getInventory().setStackInSlot(i, ItemStack.EMPTY);
                fixtureLevel.setBlockAndUpdate(pos, BEFORE.get(role));
            }
            setFloor(false);
            fixtureLevel.setDayTime(previousDayTime);
            PREVIOUS_ARMOR.forEach(player::setItemSlot);
            for (int i = 0; i < PREVIOUS_HOTBAR.length; i++) player.getInventory().setItem(i, PREVIOUS_HOTBAR[i]);
            player.setItemInHand(InteractionHand.OFF_HAND, previousOffhand);
            player.setInvulnerable(previousInvulnerable);
            player.setNoGravity(previousGravity);
            player.getInventory().selected = previousSelection;
            player.teleportTo(fixtureLevel, previousPos.x, previousPos.y, previousPos.z, previousYaw, previousPitch);
            restored = true;
        });
        client.player.getInventory().selected = previousSelection;
    }

    public static final class SupplyListener {
        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void tickServer(TickEvent.ServerTickEvent event) {
            if (event.phase != TickEvent.Phase.END || !sustaining || fixtureLevel == null
                    || event.getServer() != fixtureLevel.getServer()) return;
            charge(Role.EMITTER, DarkFusionBlockEntity.EMITTER_SUSTAIN);
            charge(Role.STABILIZER, DarkFusionBlockEntity.STABILIZER_SUSTAIN);
            fill(Role.INJECTOR, ModFluids.DEUTERIUM.getSource(), 20);
            fill(Role.INJECTOR, ModFluids.TRITIUM.getSource(), 20);
            exported += machine(Role.RECEIVER).getCapability(ModCapabilities.HBM_ENERGY_PROVIDER, Direction.DOWN)
                    .orElseThrow(AssertionError::new).extractEnergy(DarkFusionBlockEntity.OUTPUT_PER_TICK, false);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
