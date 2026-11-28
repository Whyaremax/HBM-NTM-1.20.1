package com.hbm_m.handler;

import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RefStrings.MODID)
public final class MedicalArmorLoot {
    public static final String SERUM_POOL = "hbm_m:armor_serum";
    public static final String SOAPY_WATER_POOL = "hbm_m:soapy_water";
    public static final String HEART_PIECE_POOL = "hbm_m:heart_piece";
    public static final String SCRUMPY_POOL = "hbm_m:scrumpy";
    private MedicalArmorLoot() {}

    @SubscribeEvent
    public static void onContainerLoot(LootTableLoadEvent event) {
        boolean mineshaft = event.getName().equals(BuiltInLootTables.ABANDONED_MINESHAFT);
        if (mineshaft) addPool(event, SERUM_POOL, ModItems.SERUM.get(), .10F);
        if (mineshaft || event.getName().equals(BuiltInLootTables.VILLAGE_WEAPONSMITH))
            addPool(event, SOAPY_WATER_POOL, ModItems.BATHWATER.get(), .04F);
        if (event.getName().equals(BuiltInLootTables.SIMPLE_DUNGEON)
                || event.getName().equals(BuiltInLootTables.DESERT_PYRAMID)
                || event.getName().equals(BuiltInLootTables.JUNGLE_TEMPLE))
            addPool(event, HEART_PIECE_POOL, ModItems.HEART_PIECE.get(), .04F);
        if (event.getName().equals(BuiltInLootTables.SIMPLE_DUNGEON) || event.getName().equals(BuiltInLootTables.DESERT_PYRAMID))
            addPool(event, SCRUMPY_POOL, ModItems.SCRUMPY.get(), .04F);
    }

    private static void addPool(LootTableLoadEvent event, String name, Item item, float chance) {
        if (event.getTable().getPool(name) == null) event.getTable().addPool(LootPool.lootPool().name(name)
                .when(LootItemRandomChanceCondition.randomChance(chance)).add(LootItem.lootTableItem(item)).build());
    }

    @SubscribeEvent
    public static void onMobDrops(LivingDropsEvent event) {
        var mob = event.getEntity();
        if (mob.level().isClientSide || !mob.level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)
                || !(event.getSource().getEntity() instanceof Player player) || player instanceof FakePlayer) return;
        if (mob instanceof Spider) tryDrop(event, ModItems.SPIDER_MILK.get(), 500);
        if (mob.getType() == EntityType.CAVE_SPIDER) tryDrop(event, ModItems.SERUM.get(), 100);
        if (mob instanceof Animal) tryDrop(event, ModItems.BANDAID.get(), 500);
        if (mob instanceof com.hbm_m.entity.mob.CyberCrabEntity) tryDrop(event, ModItems.WD40.get(), 500);
        if (mob instanceof net.minecraft.world.entity.monster.Enemy) tryDrop(event, ModItems.HEART_PIECE.get(), 1_000);
    }

    private static void tryDrop(LivingDropsEvent event, Item item, int chance) {
        var mob = event.getEntity();
        if (mob.getRandom().nextInt(chance) != 0) return;
        var drop = new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), new ItemStack(item));
        drop.setDefaultPickUpDelay();
        event.getDrops().add(drop);
    }

    public static void awardFurnaceFind(Player wearer, ItemStack output) {
        // No ore tags or machine output polling: this is a bonus on a real
        // player taking an exact ingot identity out of a cooking result slot.
        if (!(wearer instanceof ServerPlayer player) || player instanceof FakePlayer) return;
        Item reward;
        if (output.is(Items.IRON_INGOT)) reward = ModItems.LODESTONE.get();
        else if (output.is(ModItems.getIngot(ModIngots.URANIUM).get())) reward = ModItems.QUARTZ_PLUTONIUM.get();
        else return;
        if (player.getRandom().nextInt(64) != 0) return;
        var bonus = new ItemStack(reward);
        if (!player.getInventory().add(bonus)) player.drop(bonus, false);
    }
}
