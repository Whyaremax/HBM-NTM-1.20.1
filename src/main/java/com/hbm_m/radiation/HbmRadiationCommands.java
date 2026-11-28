package com.hbm_m.radiation;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.explosion.service.ExplosionJob;
import com.hbm_m.explosion.service.ExplosionService;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.UUID;

/** Permission-level-2 recovery and persistent explosion-job commands. */
public final class HbmRadiationCommands {
    private HbmRadiationCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("hbm")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("radiation")
                        .then(playerBranch())
                        .then(areaBranch())
                        .then(chunkBranch())
                        .then(jobBranch())));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> playerBranch() {
        return Commands.literal("player")
                .then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.literal("get")
                                .executes(context -> {
                                    ServerPlayer player = EntityArgument.getPlayer(context, "target");
                                    float dose = PlayerHandler.getPlayerRads(player);
                                    context.getSource().sendSuccess(() -> Component.literal(
                                            player.getName().getString() + " has " + dose + " RAD"), false);
                                    return Math.round(dose);
                                }))
                        .then(Commands.literal("set")
                                .then(Commands.argument("dose", FloatArgumentType.floatArg(0F))
                                        .executes(context -> {
                                            ServerPlayer player = EntityArgument.getPlayer(context, "target");
                                            float dose = FloatArgumentType.getFloat(context, "dose");
                                            PlayerHandler.setPlayerRads(player, dose);
                                            context.getSource().sendSuccess(() -> Component.literal(
                                                    "Set " + player.getName().getString() + " to " + dose + " RAD"), true);
                                            return 1;
                                        })))
                        .then(Commands.literal("clear")
                                .executes(context -> {
                                    ServerPlayer player = EntityArgument.getPlayer(context, "target");
                                    PlayerHandler.setPlayerRads(player, 0F);
                                    context.getSource().sendSuccess(() -> Component.literal(
                                            "Cleared radiation for " + player.getName().getString()), true);
                                    return 1;
                                })));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> areaBranch() {
        return Commands.literal("area")
                .then(Commands.literal("get")
                        .then(Commands.argument("radius", IntegerArgumentType.integer(0))
                                .executes(context -> inspectArea(context.getSource(),
                                        IntegerArgumentType.getInteger(context, "radius")))))
                .then(Commands.literal("clear")
                        .then(Commands.argument("radius", IntegerArgumentType.integer(0))
                                .executes(context -> clearArea(context.getSource(),
                                        IntegerArgumentType.getInteger(context, "radius")))));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> chunkBranch() {
        return Commands.literal("chunk")
                .then(Commands.literal("clear")
                        .executes(context -> clearChunks(context.getSource(), 0))
                        .then(Commands.argument("radius", IntegerArgumentType.integer(0))
                                .executes(context -> clearChunks(context.getSource(),
                                        IntegerArgumentType.getInteger(context, "radius")))));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> jobBranch() {
        return Commands.literal("jobs")
                .then(Commands.literal("list")
                        .executes(context -> {
                            ExplosionService service = ExplosionService.get(context.getSource().getServer());
                            var ids = new java.util.HashSet<UUID>();
                            for (ExplosionJob job : service.jobs()) {
                                ids.add(job.id());
                                double percent = job.totalCandidates() == 0 ? 100D
                                        : 100D * job.cursor() / job.totalCandidates();
                                context.getSource().sendSuccess(() -> Component.literal(String.format(
                                        java.util.Locale.ROOT, "%s %s %s radius=%d progress=%.2f%%",
                                        job.id(), job.payloadId(), job.dimensionId(), job.radius(), percent)), false);
                            }
                            for (ServerLevel level : context.getSource().getServer().getAllLevels()) {
                                var pending = com.hbm_m.blockentity.machines.pwr.PWRMeltdownSavedData.getIfPresent(level);
                                if (pending != null) for (var job : pending.pendingViews()) {
                                    ids.add(job.id());
                                    context.getSource().sendSuccess(() -> Component.literal(String.format(java.util.Locale.ROOT,
                                            "%s hbm_m:reactor/pwr_meltdown %s pending-products=%d/%d required-chunks=%d center=%s",
                                            job.id(), level.dimension().location(), job.processedPositions(), job.totalPositions(), job.requiredChunkCount(), job.center().toShortString())), false);
                                }
                                var watz = com.hbm_m.blockentity.machines.watz.WatzIncidentSavedData.getIfPresent(level);
                                if (watz != null) for (var job : watz.pendingViews()) {
                                    ids.add(job.id());
                                    context.getSource().sendSuccess(() -> Component.literal(String.format(java.util.Locale.ROOT,
                                            "%s hbm_m:reactor/watz_overflow %s cause=%s pending-products=%d/%d required-chunks=%d center=%s",
                                            job.id(), level.dimension().location(), job.cause(), job.processedPositions(), job.totalPositions(), job.requiredChunkCount(), job.center().toShortString())), false);
                                }
                            }
                            context.getSource().sendSuccess(() -> Component.literal("Active HBM explosion/pending-reactor jobs: " + ids.size()), false);
                            return ids.size();
                        }))
                .then(Commands.literal("cancel")
                        .then(Commands.argument("job", StringArgumentType.word())
                                .executes(context -> {
                                    String raw = StringArgumentType.getString(context, "job");
                                    UUID id;
                                    try {
                                        id = UUID.fromString(raw);
                                    } catch (IllegalArgumentException exception) {
                                        context.getSource().sendFailure(Component.literal("Invalid explosion job UUID: " + raw));
                                        return 0;
                                    }
                                    boolean cancelled = ExplosionService.get(context.getSource().getServer()).cancel(id);
                                    for (ServerLevel level : context.getSource().getServer().getAllLevels()) {
                                        var pending = com.hbm_m.blockentity.machines.pwr.PWRMeltdownSavedData.getIfPresent(level);
                                        if (pending != null) cancelled |= pending.cancel(id);
                                        var watz = com.hbm_m.blockentity.machines.watz.WatzIncidentSavedData.getIfPresent(level);
                                        if (watz != null) cancelled |= watz.cancel(id);
                                    }
                                    if (cancelled) {
                                        context.getSource().sendSuccess(() -> Component.literal("Cancelled explosion job " + id), true);
                                        return 1;
                                    }
                                    context.getSource().sendFailure(Component.literal("Explosion job not found: " + id));
                                    return 0;
                                })));
    }

    private static int inspectArea(CommandSourceStack source, int requestedRadius) {
        int radius = clampRadius(source, requestedRadius);
        ServerLevel level = source.getLevel();
        int centerX = (int) Math.floor(source.getPosition().x);
        int centerZ = (int) Math.floor(source.getPosition().z);
        ChunkStats stats = visitBlockRadius(level, centerX, centerZ, radius, false);
        int players = countPlayers(level, centerX, centerZ, radius);
        source.sendSuccess(() -> Component.literal(String.format(java.util.Locale.ROOT,
                "Scanned %d chunks (%d contaminated, max %.2f RAD); %d players in radius %d",
                stats.visited, stats.contaminated, stats.maxRadiation, players, radius)), false);
        return stats.contaminated;
    }

    private static int clearArea(CommandSourceStack source, int requestedRadius) {
        int radius = clampRadius(source, requestedRadius);
        ServerLevel level = source.getLevel();
        int centerX = (int) Math.floor(source.getPosition().x);
        int centerZ = (int) Math.floor(source.getPosition().z);
        ChunkStats stats = visitBlockRadius(level, centerX, centerZ, radius, true);
        int players = countPlayers(level, centerX, centerZ, radius);
        source.sendSuccess(() -> Component.literal("Cleared " + stats.contaminated + " contaminated chunks out of "
                + stats.visited + " scanned; " + players + " players were in radius " + radius), true);
        return stats.contaminated;
    }

    private static int clearChunks(CommandSourceStack source, int requestedChunkRadius) {
        int maxChunks = Math.max(0, ModClothConfig.get().radiationCommandMaxRadius / 16);
        int radius = Math.min(requestedChunkRadius, maxChunks);
        if (radius != requestedChunkRadius) {
            source.sendSuccess(() -> Component.literal("Chunk radius clamped to server maximum " + radius), false);
        }
        ServerLevel level = source.getLevel();
        ChunkPos center = new ChunkPos((int) Math.floor(source.getPosition().x) >> 4,
                (int) Math.floor(source.getPosition().z) >> 4);
        int visited = 0;
        int contaminated = 0;
        for (int x = center.x - radius; x <= center.x + radius; x++) {
            for (int z = center.z - radius; z <= center.z + radius; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                float value = ChunkRadiationManager.getRadiation(level, (x << 4) + 8, 64, (z << 4) + 8);
                visited++;
                if (value > 0F) contaminated++;
                ChunkRadiationManager.setRadiation(level, (x << 4) + 8, 64, (z << 4) + 8, 0F);
            }
        }
        int finalVisited = visited;
        int finalContaminated = contaminated;
        source.sendSuccess(() -> Component.literal("Cleared " + finalContaminated + " contaminated chunks out of "
                + finalVisited + " scanned"), true);
        return contaminated;
    }

    private static int clampRadius(CommandSourceStack source, int requested) {
        int maximum = ModClothConfig.get().radiationCommandMaxRadius;
        int radius = Math.min(requested, maximum);
        if (radius != requested) {
            source.sendSuccess(() -> Component.literal("Radius clamped to server maximum " + radius), false);
        }
        return radius;
    }

    private static ChunkStats visitBlockRadius(ServerLevel level, int centerX, int centerZ,
                                               int radius, boolean clear) {
        int minChunkX = (centerX - radius) >> 4;
        int maxChunkX = (centerX + radius) >> 4;
        int minChunkZ = (centerZ - radius) >> 4;
        int maxChunkZ = (centerZ + radius) >> 4;
        long radiusSquared = (long) radius * radius;
        int visited = 0;
        int contaminated = 0;
        float max = 0F;
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                int sampleX = (chunkX << 4) + 8;
                int sampleZ = (chunkZ << 4) + 8;
                long dx = sampleX - centerX;
                long dz = sampleZ - centerZ;
                if (radius > 0 && dx * dx + dz * dz > radiusSquared + 128L) continue;
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) continue;
                float value = ChunkRadiationManager.getRadiation(level, sampleX, 64, sampleZ);
                visited++;
                if (value > 0F) {
                    contaminated++;
                    max = Math.max(max, value);
                }
                if (clear) ChunkRadiationManager.setRadiation(level, sampleX, 64, sampleZ, 0F);
            }
        }
        return new ChunkStats(visited, contaminated, max);
    }

    private static int countPlayers(ServerLevel level, int centerX, int centerZ, int radius) {
        long radiusSquared = (long) radius * radius;
        return (int) level.players().stream().filter(player -> {
            double dx = player.getX() - centerX;
            double dz = player.getZ() - centerZ;
            return dx * dx + dz * dz <= radiusSquared;
        }).count();
    }

    private record ChunkStats(int visited, int contaminated, float maxRadiation) {}
}
