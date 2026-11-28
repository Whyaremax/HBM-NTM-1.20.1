package com.hbm_m.satellite;

import com.hbm_m.item.ISatChip;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.UUID;

/** Permission-level-2 inspection and recovery commands for persistent orbit state. */
public final class HbmSatelliteCommands {
    private HbmSatelliteCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("hbm")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("satellite")
                        .then(listBranch())
                        .then(removeBranch("remove"))
                        .then(orbitBranch())));

        // Preserve the legacy command surface for administrators and scripts.
        dispatcher.register(Commands.literal("ntmsatellites")
                .requires(source -> source.hasPermission(2))
                .then(listBranch())
                .then(removeBranch("descend"))
                .then(orbitBranch()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> listBranch() {
        return Commands.literal("list").executes(context -> list(context.getSource()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> removeBranch(String name) {
        return Commands.literal(name)
                .then(Commands.argument("frequency", IntegerArgumentType.integer(
                                SatelliteManager.MIN_FREQUENCY, SatelliteManager.MAX_FREQUENCY))
                        .executes(context -> remove(context.getSource(),
                                IntegerArgumentType.getInteger(context, "frequency"))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> orbitBranch() {
        return Commands.literal("orbit").executes(context -> orbit(context.getSource()));
    }

    private static int list(CommandSourceStack source) {
        Map<Integer, Satellite> satellites = SatelliteManager.get(source.getServer()).satellites();
        source.sendSuccess(() -> Component.literal(
                "Active HBM satellites: " + satellites.size()), false);
        satellites.forEach((frequency, satellite) -> source.sendSuccess(() -> Component.literal(
                frequency + " - " + satellite.getRegistryId()), false));
        return satellites.size();
    }

    private static int remove(CommandSourceStack source, int frequency) {
        if (!SatelliteManager.get(source.getServer()).remove(frequency)) {
            source.sendFailure(Component.literal("No satellite on frequency " + frequency));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(
                "Removed satellite on frequency " + frequency), true);
        return 1;
    }

    private static int orbit(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof ISatChip) || !SatelliteManager.isLaunchPayload(held.getItem())) {
            source.sendFailure(Component.literal("Hold a valid HBM satellite payload"));
            return 0;
        }
        String typeId = Satellite.type(held.getItem())
                .map(type -> type.id().toString())
                .orElseGet(() -> BuiltInRegistries.ITEM.getKey(held.getItem()).toString());
        int frequency = ISatChip.getFreqS(held);
        SatelliteManager.OrbitResult result = SatelliteManager.get(source.getServer()).orbit(
                source.getLevel(), frequency, held.getItem(), UUID.randomUUID(),
                player.getX(), player.getY(), player.getZ());
        if (result != SatelliteManager.OrbitResult.SUCCESS) {
            source.sendFailure(Component.literal(
                    "Satellite could not enter orbit: " + result.name().toLowerCase(java.util.Locale.ROOT)));
            return 0;
        }
        if (!player.getAbilities().instabuild) held.shrink(1);
        source.sendSuccess(() -> Component.literal(
                "Orbited " + typeId + " on frequency " + frequency), true);
        return 1;
    }
}
