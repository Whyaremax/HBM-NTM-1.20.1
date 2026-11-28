package com.hbm_m.armormod.item;

import com.hbm_m.inventory.fluid.ModFluids;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/** The legacy modular frame pays for thrust through the same server budget as fixed jetpacks. */
public final class ModularJetpackItem extends PortableJetpackItem {
    private static final String MODULES = "JetpackModules";

    public enum Group {
        TANK("tank"), EXTENSION("extension"), THRUSTER("thruster"), CONTROL("control");
        private final String id;
        Group(String id) { this.id = id; }
    }

    public enum Part {
        TANK_COALGAS("tank_coalgas", Group.TANK, () -> ModFluids.COALGAS.getSource(), "coalgas", 1_000),
        TANK_KEROSENE("tank_kerosene", Group.TANK, () -> ModFluids.KEROSENE.getSource(), "kerosene", 2_000),
        TANK_JETFUEL("tank_jetfuel", Group.TANK, () -> ModFluids.KEROSENE_REFORM.getSource(), "kerosene_reform", 4_000),
        EXTENSION_TANKS("extension_tanks", Group.EXTENSION, null, "", 6_000),
        THRUSTERS("thrusters", Group.THRUSTER, null, "", 0),
        THRUSTER_LARGE("thruster_large", Group.THRUSTER, null, "", 0),
        STABILIZER("stabilizer", Group.CONTROL, null, "", 0),
        WINGS("wings", Group.CONTROL, null, "", 0);

        public final String id;
        public final Group group;
        private final @Nullable Supplier<Fluid> fluid;
        private final String fuelName;
        private final int capacity;
        Part(String id, Group group, @Nullable Supplier<Fluid> fluid, String fuelName, int capacity) {
            this.id = id; this.group = group; this.fluid = fluid; this.fuelName = fuelName; this.capacity = capacity;
        }
        public String registryPath() { return "jetpack_part_" + id; }
        public Component label() { return Component.translatable("item.hbm_m." + registryPath()); }
    }

    private static final Part[] PARTS = Part.values();

    public ModularJetpackItem() { super(Profile.MODULAR); }

    public static @Nullable Part part(ItemStack stack, Group group) {
        CompoundTag tag = stack.getTag();
        if (tag == null) return null;
        String id = tag.getCompound(MODULES).getString(group.id);
        for (Part part : PARTS) if (part.group == group && part.id.equals(id)) return part;
        return null;
    }

    public static boolean canInstall(ItemStack pack, Part part) {
        return pack.getCount() == 1 && pack.getItem() instanceof ModularJetpackItem && part(pack, part.group) != part
                && (part != Part.EXTENSION_TANKS || part(pack, Group.TANK) != null);
    }

    /** A new main tank purges the previous fuel, never converts or refunds it. */
    static @Nullable Part install(ItemStack pack, Part part) {
        Part previous = part(pack, part.group);
        CompoundTag tag = pack.getOrCreateTag();
        CompoundTag modules = tag.getCompound(MODULES);
        modules.putString(part.group.id, part.id);
        tag.put(MODULES, modules);
        if (part.group == Group.TANK) tag.remove(FUEL);
        return previous;
    }

    @Override public int capacity(ItemStack pack) {
        Part tank = part(pack, Group.TANK);
        return tank == null ? 0 : tank.capacity + (part(pack, Group.EXTENSION) == null ? 0 : Part.EXTENSION_TANKS.capacity);
    }

    @Override protected Fluid fuelFluid(ItemStack pack) {
        Part tank = part(pack, Group.TANK);
        return tank == null || tank.fluid == null ? Fluids.EMPTY : tank.fluid.get();
    }

    @Override protected String fuelName(ItemStack pack) {
        Part tank = part(pack, Group.TANK);
        return tank == null ? "" : tank.fuelName;
    }

    public record Loadout(@Nullable Part tank, @Nullable Part thruster, @Nullable Part control, boolean extension) {
        public double thrust() { return thruster == Part.THRUSTER_LARGE ? .3D : .1D; }
        public int burnUnits() { return thruster == Part.THRUSTER_LARGE ? 30 : 10; }
        public boolean canThrust() { return tank != null && thruster != null; }
    }

    public static Loadout loadout(ItemStack pack) {
        return new Loadout(part(pack, Group.TANK), part(pack, Group.THRUSTER), part(pack, Group.CONTROL),
                part(pack, Group.EXTENSION) != null);
    }

    @Override protected Component fuelLine(ItemStack pack) {
        return capacity(pack) > 0 ? super.fuelLine(pack) : Component.translatable("tooltip.hbm_m.jetpack.modular.no_tank");
    }

    @Override protected List<Component> detailLines(ItemStack pack) {
        List<Component> lines = new ArrayList<>();
        for (var group : Group.values()) {
            var installed = part(pack, group);
            if (installed != null) lines.add(Component.translatable("tooltip.hbm_m.jetpack.modular.fitted", installed.label()));
        }
        if (part(pack, Group.THRUSTER) == null) lines.add(Component.translatable("tooltip.hbm_m.jetpack.modular.no_thruster"));
        return List.copyOf(lines);
    }
}
