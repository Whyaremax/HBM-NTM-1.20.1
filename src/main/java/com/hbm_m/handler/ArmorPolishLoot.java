package com.hbm_m.handler;

import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RefStrings.MODID)
public final class ArmorPolishLoot {
    public static final String POOL = "hbm_m:armor_polish";
    private ArmorPolishLoot() {}

    @SubscribeEvent
    public static void addLegacyFind(LootTableLoadEvent event) {
        if (!event.getName().equals(BuiltInLootTables.VILLAGE_WEAPONSMITH)) return;
        if (event.getTable().getPool(POOL) != null) return;
        // Modern weaponsmith chests replace 1.7.10's village blacksmith table.
        event.getTable().addPool(LootPool.lootPool().name(POOL)
                .when(LootItemRandomChanceCondition.randomChance(.15F))
                .add(LootItem.lootTableItem(ModItems.ARMOR_POLISH.get())).build());
    }
}
