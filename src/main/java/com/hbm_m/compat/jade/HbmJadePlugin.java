package com.hbm_m.compat.jade;

import com.hbm_m.block.UniversalMachinePartBlock;
import com.hbm_m.block.machines.WatzComponentBlock;
import com.hbm_m.block.machines.fusion.FusionComponentBlock;
import com.hbm_m.block.machines.icf.IcfLaserPartBlock;
import com.hbm_m.block.machines.icf.IcfVesselComponentBlock;
import com.hbm_m.block.machines.pwr.PWRPartBlock;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.blockentity.machines.icf.IcfLaserPartBlockEntity;
import com.hbm_m.blockentity.machines.pwr.PWRPartBlockEntity;
import com.hbm_m.blockentity.machines.watz.WatzComponentBlockEntity;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.multiblock.MachineInspection;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.Identifiers;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.theme.IThemeHelper;

/** The accessor stays on the hit block so Jade validates reach against the physical part. */
@WailaPlugin
public final class HbmJadePlugin implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(Provider.INSTANCE, UniversalMachinePartBlockEntity.class);
        registration.registerBlockDataProvider(Provider.INSTANCE, IcfLaserPartBlockEntity.class);
        registration.registerBlockDataProvider(Provider.INSTANCE, PWRPartBlockEntity.class);
        registration.registerBlockDataProvider(Provider.INSTANCE, WatzComponentBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Provider.INSTANCE, UniversalMachinePartBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, FusionComponentBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, IcfVesselComponentBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, IcfLaserPartBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, PWRPartBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, WatzComponentBlock.class);
        if (Boolean.getBoolean("hbm_m.multiblockInspectionSmoke")) {
            registration.addTooltipCollectedCallback((tooltip, accessor) -> {
                if (accessor instanceof BlockAccessor block) {
                    com.hbm_m.gametest.MultiblockInspectionClientSmoke.jadeReadout(
                            block.getPosition(), tooltip.getMessage(), block.getServerData().contains(Provider.DATA));
                }
            });
        }
    }

    enum Provider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        private static final ResourceLocation ID = RefStrings.resourceLocation("multiblock_details");
        private static final String DATA = "hbm_m:multiblock";

        @Override public ResourceLocation getUid() { return ID; }
        @Override public int getDefaultPriority() { return 1100; }

        @Override
        public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            BlockEntity target = MachineInspection.target(accessor.getLevel(), accessor.getPosition());
            if (target != null) tag.put(DATA, describe(target, accessor.showDetails()));
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag description;
            if (accessor.isServerConnected()) {
                if (!accessor.getServerData().contains(DATA, Tag.TAG_COMPOUND)) return;
                description = accessor.getServerData().getCompound(DATA);
            } else {
                BlockEntity target = MachineInspection.target(accessor.getLevel(), accessor.getPosition());
                if (target == null) return;
                description = describe(target, accessor.showDetails());
            }
            if (!tooltip.get(Identifiers.CORE_OBJECT_NAME).isEmpty()) {
                Component title = Component.Serializer.fromJson(description.getString("name"));
                if (title != null) {
                    tooltip.remove(Identifiers.CORE_OBJECT_NAME);
                    tooltip.add(0, IThemeHelper.get().title(title), Identifiers.CORE_OBJECT_NAME);
                }
            }
            append(tooltip, description, "telemetry");
            if (config.get(Identifiers.UNIVERSAL_ENERGY_STORAGE) && description.contains("energy")) {
                tooltip.remove(Identifiers.UNIVERSAL_ENERGY_STORAGE);
                append(tooltip, description, "energy");
            }
            if (config.get(Identifiers.UNIVERSAL_FLUID_STORAGE) && description.contains("fluids")) {
                tooltip.remove(Identifiers.UNIVERSAL_FLUID_STORAGE);
                append(tooltip, description, "fluids");
            }
            if (config.get(Identifiers.UNIVERSAL_ITEM_STORAGE) && accessor.showDetails() && description.contains("items")) {
                tooltip.remove(Identifiers.UNIVERSAL_ITEM_STORAGE);
                append(tooltip, description, "items");
            }
        }

        private static CompoundTag describe(BlockEntity target, boolean details) {
            var description = new CompoundTag();
            description.putString("name", Component.Serializer.toJson(target.getBlockState().getBlock().getName()));
            write(description, "telemetry", MachineInspection.telemetry(target));
            var energy = MachineInspection.energy(target);
            if (energy != null) write(description, "energy", List.of(energy));
            write(description, "fluids", MachineInspection.fluids(target));
            if (details) write(description, "items", MachineInspection.items(target));
            return description;
        }

        private static void write(CompoundTag tag, String key, List<Component> lines) {
            if (lines.isEmpty()) return;
            var values = new ListTag();
            for (var line : lines) values.add(StringTag.valueOf(Component.Serializer.toJson(line)));
            tag.put(key, values);
        }

        private static void append(ITooltip tooltip, CompoundTag description, String key) {
            var values = description.getList(key, Tag.TAG_STRING);
            for (int i = 0; i < values.size(); i++) {
                var line = Component.Serializer.fromJson(values.getString(i));
                if (line != null) tooltip.add(line);
            }
        }
    }
}
