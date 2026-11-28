package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.fusion.FusionTorusAssembly;
import com.hbm_m.blockentity.machines.fusion.FusionComponentBlockEntity;
import com.hbm_m.blockentity.machines.fusion.MachineFusionTorusBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.multiblock.MachineInspection;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;

/** A real client points at vessel walls while the logical server changes their ownership. */
public final class MultiblockInspectionClientSmoke {
    private static final long TORUS_ENERGY = 130819;
    private static final int TORUS_COOLANT = 492;
    private static final int PWR_COOLANT = 727;
    private static int phase;
    private static int ticks;
    private static int phaseStarted;
    private static BlockPos core, torusWall, pwr, pwrWall;
    private static String nativeText = "", jadeText = "";
    private static boolean jadeServerData;

    private MultiblockInspectionClientSmoke() {}

    public static boolean verify(Minecraft client) {
        if (++ticks > 550) throw new AssertionError("Inspection phase " + phase + " stalled at " + hitPosition(client)
                + " player=" + client.player.position() + " torusWall=" + torusWall + " pwrWall=" + pwrWall
                + " native=" + nativeText + " jade=" + jadeText + " jadeServerData=" + jadeServerData);
        var server = client.getSingleplayerServer();
        var uuid = client.player.getUUID();
        boolean jadeLoaded = ModList.get().isLoaded("jade");
        if (phase == 0) {
            client.setScreen(null);
            client.options.hideGui = false;
            core = new BlockPos(6, 270, -8);
            torusWall = core.offset(0, 2, -7);
            pwr = core.east(24);
            pwrWall = pwr.east();
            phase = 1;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var level = player.serverLevel();
                player.setGameMode(GameType.SURVIVAL);
                player.setNoGravity(false);
                for (var cell : FusionTorusAssembly.layout()) {
                    if (cell.kind() != FusionTorusAssembly.Kind.CORE) {
                        level.setBlockAndUpdate(core.offset(cell.offset()), FusionTorusAssembly.component(cell.kind()).defaultBlockState());
                    }
                }
                aim(player, torusWall);
            });
        } else if (phase == 1 && lookingAtTorusWall(client) && ticks > 25) {
            var target = MachineInspection.target(client.level, torusWall);
            if (target != null || !nativeText.isEmpty() || jadeServerData) {
                throw new AssertionError("An unformed Torus wall showed reactor content at " + torusWall
                        + " state=" + client.level.getBlockState(torusWall) + " target=" + target
                        + " native=" + nativeText + " jade=" + jadeText + " jadeServerData=" + jadeServerData);
            }
            phase = 2;
            server.execute(() -> {
                var level = server.getPlayerList().getPlayer(uuid).serverLevel();
                level.setBlockAndUpdate(core, ModBlocks.STRUCT_TORUS_CORE.get().defaultBlockState());
                if (!FusionTorusAssembly.assemble(level, core)) throw new AssertionError("Torus fixture failed assembly");
                var reactor = (MachineFusionTorusBlockEntity) level.getBlockEntity(core);
                reactor.setEnergyStored(TORUS_ENERGY);
                reactor.getCoolantTanks()[1].fillNativeMb(ModFluids.PERFLUOROMETHYL.getSource(), 0, TORUS_COOLANT);
                var state = reactor.getBlockState();
                level.sendBlockUpdated(core, state, state, 2);
            });
        } else if (phase == 2 && nativeText.contains(Long.toString(TORUS_ENERGY))
                && nativeText.contains(Integer.toString(TORUS_COOLANT))
                && (!jadeLoaded || jadeServerData && jadeText.contains(Long.toString(TORUS_ENERGY))
                && jadeText.contains(Integer.toString(TORUS_COOLANT)) && jadeText.contains("Fusion Reactor Vessel"))) {
            if (!lookingAtTorusWall(client) || client.player.blockPosition().distSqr(core) <= 64) {
                throw new AssertionError("Torus readout was not collected at a distant shell block");
            }
            MainRegistry.LOGGER.info("HBM_INSPECTION_TORUS_PASS native={} jade={}", nativeText.replace('\n', '|'), jadeText.replace('\n', '|'));
            phase = 3;
            clearReadouts();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var level = player.serverLevel();
                var reactor = PWRGameTests.buildVessel(level, pwr, Direction.NORTH);
                aim(player, pwrWall);
                if (!reactor.assemble()) throw new AssertionError("PWR fixture failed assembly: " + reactor.getAssemblyError());
                reactor.getTanks()[0].fillNativeMb(ModFluids.COOLANT.getSource(), 0, PWR_COOLANT);
                reactor.inventoryChanged();
            });
        } else if (phase == 3 && nativeText.contains(Integer.toString(PWR_COOLANT))
                && (!jadeLoaded || jadeServerData && jadeText.contains(Integer.toString(PWR_COOLANT)))) {
            if (!lookingAt(client, pwrWall)) throw new AssertionError("PWR reading missed casing");
            MainRegistry.LOGGER.info("HBM_INSPECTION_PWR_PASS native={} jade={}", nativeText.replace('\n', '|'), jadeText.replace('\n', '|'));
            phase = 4;
            phaseStarted = ticks;
            server.execute(() -> server.getPlayerList().getPlayer(uuid).serverLevel().removeBlock(pwr.west(), false));
        } else if (phase == 4 && ticks - phaseStarted > 30 && lookingAt(client, pwrWall)
                && MachineInspection.target(client.level, pwrWall) == null && (!jadeLoaded || !jadeServerData)) {
            MainRegistry.LOGGER.info("HBM_MULTIBLOCK_INSPECTION_PASS jade={} staleOwnershipCleared=true", jadeLoaded);
            return true;
        }
        return false;
    }

    public static void nativeReadout(BlockPos hit, BlockPos owner, List<Component> lines) {
        if (phase == 2 && !hit.equals(core) && owner.equals(core)
                || phase == 3 && hit.equals(pwrWall) && owner.equals(pwr)) {
            nativeText = String.join("\n", lines.stream().map(Component::getString).toList());
        }
    }

    public static void jadeReadout(BlockPos hit, String text, boolean serverData) {
        if (phase <= 2 && isTorusWall(hit) || hit.equals(pwrWall)) {
            jadeText = text;
            jadeServerData = serverData;
        }
    }

    private static void clearReadouts() {
        nativeText = "";
        jadeText = "";
        jadeServerData = false;
    }

    private static void aim(ServerPlayer player, BlockPos wall) {
        BlockPos floor = wall.offset(0, -2, -3);
        player.serverLevel().setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        player.setDeltaMovement(Vec3.ZERO);
        player.teleportTo(player.serverLevel(), floor.getX() + .5, floor.getY() + 1,
                floor.getZ() + .5, 0, 0);
    }

    private static boolean lookingAt(Minecraft client, BlockPos position) {
        return position.equals(hitPosition(client));
    }

    private static boolean lookingAtTorusWall(Minecraft client) {
        var hit = hitPosition(client);
        return hit != null && isTorusWall(hit) && client.level.getBlockEntity(hit) instanceof FusionComponentBlockEntity;
    }

    private static boolean isTorusWall(BlockPos position) {
        return core != null && !position.equals(core) && position.distManhattan(core) <= 18 && position.getY() >= core.getY();
    }

    private static BlockPos hitPosition(Minecraft client) {
        return client.hitResult instanceof BlockHitResult hit && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                ? hit.getBlockPos() : null;
    }
}
