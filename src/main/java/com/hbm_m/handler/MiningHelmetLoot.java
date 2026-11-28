package com.hbm_m.handler;

import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MainRegistry.MOD_ID)
public final class MiningHelmetLoot {
    private static final String POOL = "hbm_m:mining_helmet";
    private MiningHelmetLoot() {}

    @SubscribeEvent
    public static void addLegacyFind(LootTableLoadEvent event) {
        float chance;
        if (event.getName().equals(BuiltInLootTables.ABANDONED_MINESHAFT)) chance = .125F;
        else if (event.getName().equals(BuiltInLootTables.SPAWN_BONUS_CHEST)) chance = .2F;
        else return;
        if (event.getTable().getPool(POOL) != null) return;
        event.getTable().addPool(LootPool.lootPool().name(POOL)
                .when(LootItemRandomChanceCondition.randomChance(chance)).add(LootItem.lootTableItem(ModItems.NO9.get())).build());
    }
}
