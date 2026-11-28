package com.hbm_m.creativetabs;

import java.util.function.Consumer;

import com.hbm_m.item.ModItems;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.missile.CustomMissileData;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Порт {@link com.hbm.creativetabs.MissileTab} — иконка вкладки и доп. предметы (кастомные ракеты).
 */
public final class MissileTab {

    private MissileTab() {
    }

    public static Item getTabIconItem() {
        if (ModItems.MISSILE_NUCLEAR.isPresent()) {
            return ModItems.MISSILE_NUCLEAR.get();
        }
        return Items.IRON_PICKAXE;
    }

    /** Original custom-missile assembly surface plus a named Extended Edition preset. */
    public static void appendExtraItems(Consumer<ItemStack> output) {
        output.accept(new ItemStack(ModBlocks.MACHINE_MISSILE_ASSEMBLY.get()));

        ItemStack example = new ItemStack(ModItems.MISSILE_CUSTOM.get());
        new CustomMissileData(
                id("mp_c_1"),
                id("mp_warhead_10_he"),
                id("mp_fuselage_10_kerosene"),
                id("mp_stability_10_flat"),
                id("mp_thruster_10_kerosene")
        ).writeToStack(example);
        output.accept(example);
        output.accept(uncleKim());

        ModItems.MISSILE_PART_ITEMS.values().forEach(item -> output.accept(new ItemStack(item.get())));
    }

    public static ItemStack uncleKim() {
        ItemStack preset = new ItemStack(ModItems.MISSILE_CUSTOM.get());
        new CustomMissileData(id("mp_c_3"), id("mp_warhead_10_nuclear"), id("mp_fuselage_10_15_kerosene"),
                id("mp_stability_15_flat"), id("mp_thruster_15_kerosene")).writeToStack(preset);
        return preset.setHoverName(Component.literal("Uncle Kim").withStyle(ChatFormatting.DARK_PURPLE));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("hbm_m", path);
    }
}
