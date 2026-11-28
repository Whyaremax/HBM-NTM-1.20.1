package com.hbm_m.handler;

import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemKilledByPlayerCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Survival counterpart of the rare legacy common-mob headgear roll. */
@Mod.EventBusSubscriber(modid = RefStrings.MODID)
public final class FabulousHatLoot {
    private static final String POOL = "hbm_m:fabulous_hat";

    private FabulousHatLoot() {}

    @SubscribeEvent
    public static void addHatLoot(LootTableLoadEvent event) {
        if ((!event.getName().equals(EntityType.ZOMBIE.getDefaultLootTable())
                && !event.getName().equals(EntityType.HUSK.getDefaultLootTable()))
                || event.getTable().getPool(POOL) != null) return;
        event.getTable().addPool(LootPool.lootPool().name(POOL)
                .when(LootItemKilledByPlayerCondition.killedByPlayer())
                .when(LootItemRandomChanceCondition.randomChance(1F / 128F))
                .add(LootItem.lootTableItem(ModItems.NOSSY_HAT.get())).build());
    }
}
