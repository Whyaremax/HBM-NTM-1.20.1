package com.hbm_m.advancement;

import com.hbm_m.block.machines.fusion.FusionComponentBlock;
import com.hbm_m.block.machines.fusion.MachineFusionTorusBlock;
import com.hbm_m.block.machines.fusion.MachineIterBlock;
import com.hbm_m.block.machines.dfc.DarkFusionBlock;
import com.hbm_m.blockentity.bomb.DataDrivenBombBlockEntity;
import com.hbm_m.block.machines.icf.IcfVesselComponentBlock;
import com.hbm_m.block.machines.icf.MachineIcfBlock;
import com.hbm_m.blockentity.machines.LaunchPadBaseBlockEntity;
import com.hbm_m.blockentity.machines.MachineCentrifugeBlockEntity;
import com.hbm_m.blockentity.machines.MachineGasCentrifugeBlockEntity;
import com.hbm_m.blockentity.machines.MachineSilexBlockEntity;
import com.hbm_m.blockentity.machines.MachineWatzPowerplantBlockEntity;
import com.hbm_m.blockentity.machines.MachineZirnoxBlockEntity;
import com.hbm_m.blockentity.machines.ParticleAcceleratorBlockEntity;
import com.hbm_m.blockentity.machines.SoyuzLauncherBlockEntity;
import com.hbm_m.blockentity.machines.dfc.DarkFusionBlockEntity;
import com.hbm_m.blockentity.machines.fusion.FusionComponentBlockEntity;
import com.hbm_m.blockentity.machines.fusion.MachineFusionTorusBlockEntity;
import com.hbm_m.blockentity.machines.fusion.MachineIterBlockEntity;
import com.hbm_m.blockentity.machines.icf.MachineIcfBlockEntity;
import com.hbm_m.blockentity.machines.icf.IcfComponentBlockEntity;
import com.hbm_m.blockentity.machines.pwr.PWRControllerBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKBoilerBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKHeaterBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKRodBlockEntity;
import com.hbm_m.bomb.BombEffectProfile;
import com.hbm_m.entity.missile.MissileBaseEntity;
import com.hbm_m.lib.RefStrings;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

@Mod.EventBusSubscriber(modid = RefStrings.MODID)
public final class Milestones {
    private static final String OWNER = "hbm_m:milestone_operator";
    private static final String CRITERION = "completed";

    private Milestones() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var machine = event.getLevel().getBlockEntity(event.getPos());
        if (machine instanceof SoyuzLauncherBlockEntity || machine instanceof LaunchPadBaseBlockEntity
                || machine instanceof MachineFusionTorusBlockEntity || machine instanceof MachineIterBlockEntity
                || machine instanceof MachineIcfBlockEntity || machine instanceof PWRControllerBlockEntity
                || machine instanceof DarkFusionBlockEntity dfc && dfc.role() == DarkFusionBlock.Role.CORE
                || machine instanceof RBMKBoilerBlockEntity || machine instanceof RBMKHeaterBlockEntity
                || machine instanceof RBMKRodBlockEntity
                || machine instanceof MachineGasCentrifugeBlockEntity || machine instanceof MachineCentrifugeBlockEntity
                || machine instanceof MachineSilexBlockEntity || machine instanceof ParticleAcceleratorBlockEntity
                || machine instanceof MachineZirnoxBlockEntity || machine instanceof MachineWatzPowerplantBlockEntity
                || machine instanceof DataDrivenBombBlockEntity) {
            rememberOperator(machine, player);
        }
        if (machine instanceof MachineIterBlockEntity && eligibleOperator(player) != null) awardPlayer(player, "iter_built");
    }

    public static void rememberOperator(BlockEntity machine, @Nullable Player player) {
        UUID operator = eligibleOperator(player);
        if (operator != null) {
            machine.getPersistentData().putUUID(OWNER, operator);
            machine.setChanged();
        }
    }

    static @Nullable UUID eligibleOperator(@Nullable Player player) {
        return player instanceof ServerPlayer serverPlayer && !serverPlayer.isSpectator()
                && !(serverPlayer instanceof net.minecraftforge.common.util.FakePlayer) ? serverPlayer.getUUID() : null;
    }

    public static void rememberMissileOperator(MissileBaseEntity missile, BlockEntity launchPad, @Nullable Player player) {
        UUID operator = eligibleOperator(player);
        if (operator == null) operator = operator(launchPad);
        if (operator != null) missile.getPersistentData().putUUID(OWNER, operator);
    }

    public static void rememberOperatorIfAbsent(BlockEntity machine, Player player) {
        if (operator(machine) == null) rememberOperator(machine, player);
    }

    public static @Nullable UUID operator(BlockEntity machine) {
        return operator(machine.getPersistentData());
    }

    private static @Nullable UUID operator(CompoundTag data) {
        return data.hasUUID(OWNER) ? data.getUUID(OWNER) : null;
    }

    public static void award(BlockEntity machine, String name) {
        if (machine.getLevel() instanceof ServerLevel level) award(level, operator(machine), name);
    }

    public static void award(ServerLevel level, @Nullable UUID operator, String name) {
        var player = onlineOperator(level, operator);
        if (player != null) awardPlayer(player, name);
    }

    static @Nullable ServerPlayer onlineOperator(ServerLevel level, @Nullable UUID operator) {
        if (operator == null) return null;
        var player = level.getServer().getPlayerList().getPlayer(operator);
        if (player == null && level.getPlayerByUUID(operator) instanceof ServerPlayer local) player = local;
        return player;
    }

    private static void awardPlayer(ServerPlayer player, String name) {
        var advancement = player.serverLevel().getServer().getAdvancements().getAdvancement(RefStrings.resourceLocation("milestones/" + name));
        if (advancement != null) player.getAdvancements().award(advancement, CRITERION);
    }

    public static void bombDetonated(ServerLevel level, @Nullable UUID operator, ResourceLocation definition,
                                     BombEffectProfile profile) {
        if (profile == BombEffectProfile.FLEIJA || profile == BombEffectProfile.SOLINIUM) {
            award(level, operator, "folkvangr_field");
        }
        if (!RefStrings.MODID.equals(definition.getNamespace())) return;
        switch (definition.getPath()) {
            case "gadget", "little_boy", "fat_man", "tsar_bomba", "ivy_mike", "n2_mine",
                    "prototype", "fleija", "solinium", "balefire_bomb", "custom_nuke" ->
                    award(level, operator, definition.getPath());
            default -> { }
        }
    }

    public static void missileCreatedFolkvangrField(ServerLevel level, MissileBaseEntity missile) {
        award(level, operator(missile.getPersistentData()), "folkvangr_field");
    }

    /** Capture the reactor and its operator before a blast detaches its parts. */
    public static @Nullable BlockEntity fusionBlastTarget(Level level, BlockPos pos, BlockState state) {
        if (!(level instanceof ServerLevel)) return null;
        var block = state.getBlock();
        if (block instanceof MachineIcfBlock || block instanceof IcfVesselComponentBlock && state.getValue(IcfVesselComponentBlock.ASSEMBLED)) {
            var entity = level.getBlockEntity(pos);
            var vessel = entity instanceof MachineIcfBlockEntity core ? core
                    : entity instanceof IcfComponentBlockEntity part ? part.reactor() : null;
            return vessel != null && vessel.isFacilityReady() ? vessel : null;
        }
        if (block instanceof MachineFusionTorusBlock || block instanceof FusionComponentBlock && state.getValue(FusionComponentBlock.ASSEMBLED)) {
            var entity = level.getBlockEntity(pos);
            var reactor = entity instanceof MachineFusionTorusBlockEntity core ? core
                    : entity instanceof FusionComponentBlockEntity part ? part.reactor() : null;
            return reactor != null && reactor.isFacilityReady() ? reactor : null;
        }
        if (block instanceof MachineIterBlock && level.getBlockEntity(pos) instanceof MachineIterBlockEntity iter) return iter;
        if (block instanceof DarkFusionBlock && level.getBlockEntity(pos) instanceof DarkFusionBlockEntity part) {
            var reactor = part.connectedCore();
            return reactor != null && reactor.isFacilityReady() ? reactor : null;
        }
        return null;
    }

    public static void fusionBlownUpByExplosion(@Nullable BlockEntity reactor, Explosion explosion) {
        if (reactor == null) return;
        var operator = explosion.getIndirectSourceEntity() instanceof ServerPlayer player ? eligibleOperator(player) : null;
        fusionBlownUp(reactor, operator);
    }

    public static void fusionBlownUp(@Nullable BlockEntity reactor, @Nullable UUID explosiveOperator) {
        if (reactor != null && reactor.getLevel() instanceof ServerLevel level
                && (reactor.isRemoved() || reactor instanceof DarkFusionBlockEntity dfc && !dfc.isFacilityReady())) {
            // Retain the published advancement ID so earned progress survives the expanded scope.
            award(level, explosiveOperator == null ? operator(reactor) : explosiveOperator, "icf_blast");
        }
    }
}
