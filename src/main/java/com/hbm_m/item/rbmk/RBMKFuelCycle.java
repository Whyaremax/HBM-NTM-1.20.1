package com.hbm_m.item.rbmk;

import com.hbm_m.item.ModItems;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Provenance separates new original-composition rods from the published mixed legacy port recipes. */
public final class RBMKFuelCycle {
    public static final String VERSION_KEY = "hbm_m:rbmk_fuel_cycle", KIND_KEY = "hbm_m:rbmk_fuel_kind";
    public enum Kind {
        MEU("rbmk_fuel_leu235", "billet_uranium_fuel", "rbmk_pellet_leu235"),
        HEU235("rbmk_fuel_heu235", "billet_u235", "rbmk_pellet_heu235"),
        LEP("rbmk_fuel_lep", "billet_plutonium_fuel", "rbmk_pellet_lep"),
        HEP239("rbmk_fuel_hep239", "billet_pu239", "rbmk_pellet_hep239"),
        MOX("rbmk_fuel_mox", "billet_mox_fuel", "rbmk_pellet_mox"),
        HEP241("rbmk_fuel_hep241", "billet_pu241", "rbmk_pellet_hep241"),
        MEP("rbmk_fuel_mep", "billet_pu_mix", "rbmk_pellet_mep"),
        BALEFIRE("rbmk_fuel_balefire", "egg_balefire_shard", "rbmk_pellet_balefire"),
        DRX("rbmk_fuel_drx", "", "rbmk_pellet_drx");
        public final String rod, billet, legacyPellet;
        Kind(String rod, String billet, String legacyPellet) { this.rod = rod; this.billet = billet; this.legacyPellet = legacyPellet; }
        public String id() { return name().toLowerCase(Locale.ROOT); }
        /** Only the five already playable port fuels had a mixed raw-pellet assembly to preserve. */
        public boolean supportsLegacyAssembly() { return ordinal() <= MOX.ordinal(); }
        public boolean supportsXenon() { return this != BALEFIRE; }
        public boolean upgradesFromRod() { return this == DRX; }
    }
    public static final class SpentPellet extends Item {
        public final Kind kind; public final int stage; public final boolean xenon;
        private SpentPellet(Kind kind, int stage, boolean xenon) { super(new Properties()); this.kind = kind; this.stage = stage; this.xenon = xenon; }
        public String originalTexture() { return kind == Kind.MEU ? "rbmk_pellet_meu" : kind.legacyPellet; }
        @Override public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level level,
                java.util.List<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
            lines.add(net.minecraft.network.chat.Component.translatable("tooltip.hbm_m.rbmk_recycling_stage", kind.name(), stage));
            if (xenon) lines.add(net.minecraft.network.chat.Component.translatable("tooltip.hbm_m.rbmk_recycling_xenon"));
            lines.add(net.minecraft.network.chat.Component.translatable("tooltip.hbm_m.typed_waste_silex"));
        }
    }
    private RBMKFuelCycle() {}
    public static Item item(String id) { return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("hbm_m", id)); }
    public static String pelletPath(Kind kind, int stage, boolean xenon) {
        if (stage < 0 || stage > 4 || (xenon && !kind.supportsXenon())) throw new IllegalArgumentException("Invalid RBMK pellet stage/Xe state");
        return "rbmk_spent_pellet_" + kind.id() + "_" + stage + (xenon ? "_xenon" : "");
    }
    public static Map<String, RegistrySupplier<Item>> registerPellets(DeferredRegister<Item> registry) {
        var result = new LinkedHashMap<String, RegistrySupplier<Item>>();
        for (var kind : Kind.values()) for (int stage = 0; stage < 5; stage++) for (boolean xenon : new boolean[]{false, true}) {
            if (xenon && !kind.supportsXenon()) continue;
            int burnup = stage; var path = pelletPath(kind, stage, xenon);
            result.put(path, registry.register(path, () -> new SpentPellet(kind, burnup, xenon)));
        }
        return Collections.unmodifiableMap(result);
    }
    public static ItemStack fresh(Kind kind) {
        var result = new ItemStack(item(kind.rod));
        var rod = (RBMKRodItem) result.getItem();
        var tag = result.getOrCreateTag(); tag.putInt(VERSION_KEY, 1); tag.putString(KIND_KEY, kind.id());
        RBMKRodItem.setYield(result, rod.yield); RBMKRodItem.setCoreHeat(result, 20); RBMKRodItem.setHullHeat(result, 20); RBMKRodItem.setPoison(result, 0);
        return result;
    }
    public static boolean proven(ItemStack stack, Kind kind) {
        if (!stack.is(item(kind.rod)) || !stack.hasTag()) return false;
        var tag = stack.getTag();
        return tag.getInt(VERSION_KEY) == 1 && kind.id().equals(tag.getString(KIND_KEY))
                && tag.contains("yield", Tag.TAG_DOUBLE) && tag.contains("core", Tag.TAG_DOUBLE) && tag.contains("hull", Tag.TAG_DOUBLE)
                && Double.isFinite(tag.getDouble("yield")) && Double.isFinite(tag.getDouble("core")) && Double.isFinite(tag.getDouble("hull"))
                && Double.isFinite(tag.getDouble("xenon")) && tag.getDouble("yield") >= 0
                && tag.getDouble("core") >= 0 && tag.getDouble("hull") >= 0
                && tag.getDouble("xenon") >= 0 && tag.getDouble("xenon") <= 100
                && tag.getDouble("yield") <= ((RBMKRodItem) stack.getItem()).yield;
    }
    public static boolean canDisassemble(ItemStack stack, Kind kind) {
        return proven(stack, kind) && RBMKRodItem.getCoreHeat(stack) < 50 && RBMKRodItem.getHullHeat(stack) < 50
                && RBMKRodItem.getEnrichment(stack) <= .99;
    }
    public static boolean canUpgradeDrx(ItemStack balefire) {
        return proven(balefire, Kind.BALEFIRE)
                && RBMKRodItem.getEnrichment(balefire) == 1.0
                && RBMKRodItem.getCoreHeat(balefire) < 50 && RBMKRodItem.getHullHeat(balefire) < 50;
    }
    public static ItemStack disassemble(ItemStack stack, Kind kind) {
        if (!canDisassemble(stack, kind)) return ItemStack.EMPTY;
        int stage = 4 - Math.max(0, Math.min(4, (int) Math.ceil(RBMKRodItem.getEnrichment(stack) * 5 - 1)));
        boolean xenon = kind.supportsXenon() && RBMKRodItem.getPoisonLevel(stack) >= .5;
        return pellet(kind, stage, xenon, 8);
    }
    public static ItemStack pellet(Kind kind, int stage, boolean xenon, int count) {
        var path = pelletPath(kind, stage, xenon); var item = ModItems.SPENT_RBMK_PELLETS.get(path);
        if (item == null) throw new IllegalStateException("Unregistered RBMK recycling pellet: " + path);
        return new ItemStack(item.get(), count);
    }
}
