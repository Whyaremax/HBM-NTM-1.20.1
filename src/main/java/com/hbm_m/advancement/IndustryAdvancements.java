package com.hbm_m.advancement;

import com.google.gson.JsonObject;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnPartBlock;
import com.hbm_m.blockentity.ExternalMachineBlockEntity;
import com.hbm_m.blockentity.machines.MachineZirnoxBlockEntity;
import com.hbm_m.blockentity.machines.ResearchReactorBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.blockentity.machines.pwr.PWRPartBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKRodBlockEntity;
import com.hbm_m.blockentity.machines.watz.WatzComponentBlockEntity;
import com.hbm_m.handler.rbmk.RBMKDials;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

@Mod.EventBusSubscriber(modid = RefStrings.MODID)
public final class IndustryAdvancements {
    private static final ActivityTrigger OIL_FOUND = new ActivityTrigger("oil_found");
    private static final ActivityTrigger ENRICHMENT_CYCLE = new ActivityTrigger("enrichment_cycle");
    private static final ActivityTrigger WEAPON_GRADE_ENRICHMENT = new ActivityTrigger("weapon_grade_enrichment");
    private static final ActivityTrigger EXTERNAL_CONNECTION_USED = new ActivityTrigger("external_connection_used");
    private static final ActivityTrigger FISSION_REACTOR_BUILT = new ActivityTrigger("fission_reactor_built");

    private IndustryAdvancements() {}

    public static void register() {
        CriteriaTriggers.register(OIL_FOUND);
        CriteriaTriggers.register(ENRICHMENT_CYCLE);
        CriteriaTriggers.register(WEAPON_GRADE_ENRICHMENT);
        CriteriaTriggers.register(EXTERNAL_CONNECTION_USED);
        CriteriaTriggers.register(FISSION_REACTOR_BUILT);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMachinePlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getLevel() instanceof ServerLevel level)) return;
        if (event instanceof BlockEvent.EntityMultiPlaceEvent multi) {
            for (var snapshot : multi.getReplacedBlockSnapshots()) recordPlacement(level, player, snapshot.getPos());
        } else {
            recordPlacement(level, player, event.getPos());
        }
    }

    private static void recordPlacement(ServerLevel level, ServerPlayer player, BlockPos pos) {
        var placed = level.getBlockEntity(pos);
        if (placed == null) return;
        if (placed instanceof ExternalMachineBlockEntity) {
            if (machineOwner(level, placed) != placed) return;
            Milestones.rememberOperatorIfAbsent(placed, player);
            if (placed instanceof MachineZirnoxBlockEntity || placed instanceof ResearchReactorBlockEntity
                    || placed instanceof RBMKRodBlockEntity) {
                // Forge's placement transaction can still be applying the reactor's parts.
                var server = level.getServer();
                server.tell(new TickTask(server.getTickCount(), () -> {
                    if (player.isRemoved() || !level.hasChunkAt(pos) || level.getBlockEntity(pos) != placed) return;
                    if (placed instanceof MachineZirnoxBlockEntity zirnox && zirnox.isFacilityReady()
                            || placed instanceof ResearchReactorBlockEntity && researchReactorFormed(level, pos)
                            || placed instanceof RBMKRodBlockEntity && rbmkColumnFormed(level, pos)) reactorBuilt(player, placed);
                }));
            }
        } else if (ExternalMachineBlockEntity.isExternal(placed)) {
            for (Direction direction : Direction.values()) {
                BlockPos adjacent = pos.relative(direction);
                if (level.hasChunkAt(adjacent) && level.getBlockEntity(adjacent) instanceof ExternalMachineBlockEntity) {
                    Milestones.rememberOperator(placed, player);
                    break;
                }
            }
        }
    }

    private static boolean researchReactorFormed(ServerLevel level, BlockPos pos) {
        for (int offset = 1; offset <= 2; offset++) {
            if (!(level.getBlockEntity(pos.above(offset)) instanceof UniversalMachinePartBlockEntity part)
                    || !pos.equals(part.getControllerPos())) return false;
        }
        return true;
    }

    private static boolean rbmkColumnFormed(ServerLevel level, BlockPos pos) {
        for (int offset = 1; offset <= RBMKDials.getColumnHeight(level); offset++) {
            var state = level.getBlockState(pos.above(offset));
            if (!state.is(ModBlocks.RBMK_COLUMN_PART.get()) || state.getValue(RBMKColumnPartBlock.OFFSET) != offset) return false;
        }
        return true;
    }

    public static void reactorBuilt(Player player, @Nullable BlockEntity reactor) {
        if (player instanceof ServerPlayer serverPlayer && reactor instanceof ExternalMachineBlockEntity) {
            Milestones.rememberOperatorIfAbsent(reactor, player);
            FISSION_REACTOR_BUILT.fire(serverPlayer);
        }
    }

    public static void externalTransfer(BlockEntity port, BlockEntity external) {
        if (!(port.getLevel() instanceof ServerLevel level)) return;
        var operator = Milestones.operator(external);
        if (operator == null) operator = Milestones.operator(machineOwner(level, port));
        var player = Milestones.onlineOperator(level, operator);
        if (player != null) EXTERNAL_CONNECTION_USED.fire(player);
    }

    private static BlockEntity machineOwner(ServerLevel level, BlockEntity port) {
        BlockPos controller = null;
        if (port instanceof UniversalMachinePartBlockEntity part) controller = part.getControllerPos();
        else if (port instanceof PWRPartBlockEntity part) controller = part.getControllerPos();
        else if (port instanceof WatzComponentBlockEntity part) controller = part.getControllerPos();
        else if (port instanceof RBMKColumnPartBlock.Part) controller = port.getBlockPos().below(port.getBlockState().getValue(RBMKColumnPartBlock.OFFSET));
        if (controller != null && level.hasChunkAt(controller)) {
            var owner = level.getBlockEntity(controller);
            if (owner != null) return owner;
        }
        return port;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onOilMined(BlockEvent.BreakEvent event) {
        if (event.getState().is(ModBlocks.ORE_OIL.get())) oilFound(event.getPlayer());
    }

    public static void oilFound(Player player) {
        if (player instanceof ServerPlayer serverPlayer) OIL_FOUND.fire(serverPlayer);
    }

    public static void enrichmentCycle(BlockEntity machine) {
        ENRICHMENT_CYCLE.fire(machine);
    }

    public static void enrichmentProduced(BlockEntity machine, ItemStack product) {
        if (product.is(ModItems.NUGGET_U233.get()) || product.is(ModItems.NUGGET_U235.get())
                || product.is(ModItems.NUGGET_PU239.get()) || product.is(ModItems.NUGGET_PU241.get())
                || product.is(ModItems.INGOT_HES.get()) || product.is(ModItems.NUGGET_HES.get())) {
            WEAPON_GRADE_ENRICHMENT.fire(machine);
        }
    }

    private static final class ActivityTrigger extends SimpleCriterionTrigger<AbstractCriterionTriggerInstance> {
        private final ResourceLocation id;

        ActivityTrigger(String name) {
            id = RefStrings.resourceLocation(name);
        }

        @Override public ResourceLocation getId() { return id; }

        @Override protected AbstractCriterionTriggerInstance createInstance(JsonObject json,
                ContextAwarePredicate player, DeserializationContext context) {
            return new AbstractCriterionTriggerInstance(id, player) {};
        }

        void fire(BlockEntity machine) {
            if (machine.getLevel() instanceof ServerLevel level) {
                var operator = Milestones.onlineOperator(level, Milestones.operator(machine));
                if (operator != null) fire(operator);
            }
        }

        void fire(ServerPlayer player) {
            if (Milestones.eligibleOperator(player) != null) trigger(player, ignored -> true);
        }
    }
}
