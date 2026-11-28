package com.hbm_m.gametest;

import com.hbm_m.armormod.item.ArmorPadItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.generic.RedRoomLockBlock;
import com.hbm_m.handler.ArmorPolishLoot;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ModArmorFSBPowered;
import com.hbm_m.powerarmor.PowerArmorHandlers;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class ProtectiveArmorModGameTests {
    static List<Item> craftableMods() {
        return List.of(ModItems.PADS_RUBBER.get(), ModItems.PADS_SLIME.get(), ModItems.PADS_STATIC.get(),
                ModItems.OBSIDIAN_CLADDING.get());
    }

    @GameTest(template = "empty", batch = "protective_mods")
    public static void padRecipesAndFallDamage(GameTestHelper h) {
        var tape = ModItems.DUCTTAPE.get();
        var rubber = ModItems.getIngot(ModIngots.RUBBER).get();
        var first = craft(h, ModItems.PADS_RUBBER.get(), Map.of('P', rubber, 'I', ModItems.PLATE_IRON.get(), 'D', tape),
                "P P", "IDI", "P P");
        var second = craft(h, ModItems.PADS_SLIME.get(), Map.of('P', first.getItem(), 'S', Items.SLIME_BALL, 'D', tape),
                "SPS", "DSD", "SPS");
        var third = craft(h, ModItems.PADS_STATIC.get(), Map.of('C', Items.COPPER_INGOT, 'I', rubber, 'S', second.getItem(), 'D', tape),
                "CDC", "ISI", "CDC");
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        try {
            player.setGameMode(GameType.SURVIVAL);
            var pads = List.of(first, second, third);
            float[] expected = {6, 3, 9};
            for (int i = 0; i < pads.size(); i++) {
                var menu = new ArmorTableMenu(1, player.getInventory(), player.blockPosition());
                menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).set(new ItemStack(Items.IRON_LEGGINGS));
                h.assertFalse(menu.getSlot(ArmorModificationHelper.boots_only).mayPlace(pads.get(i)), "Pads fit the wrong armor slot");
                var boots = fit(h, player, Items.IRON_BOOTS, ArmorModificationHelper.boots_only, pads.get(i));
                h.assertTrue(damage(player, player.damageSources().fall(), 12F) == 12F, "Carried, unworn pads reduce fall damage");
                player.setItemSlot(EquipmentSlot.FEET, ItemStack.of(boots.save(new CompoundTag())));
                h.assertTrue(damage(player, player.damageSources().fall(), 12F) == expected[i]
                        && damage(player, player.damageSources().stalagmite(), 12F) == 12F
                        && damage(player, player.damageSources().generic(), 12F) == 12F,
                        "Incorrect fall-only protection for " + pads.get(i));
                player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            }
        } finally { player.discard(); }
        MainRegistry.LOGGER.info("HBM_PROTECTIVE_PADS_PASS sourceRecipes=3 wornOnly=true fallMultipliers=.5/.25/.75 saved=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "static_pad_walking")
    public static void staticPadsChargeOnlyFromGroundMovementInACompleteElectricSuit(GameTestHelper h) {
        var floor = new BlockPos(1, 1, 1);
        h.setBlock(floor, Blocks.STONE);
        h.setBlock(floor.east(), Blocks.STONE);
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(floor.above()));
        player.setGameMode(GameType.SURVIVAL);
        var parts = ClassicArmorGameTests.pieces("t51");
        for (int i = 0; i < parts.size(); i++) player.setItemSlot(ClassicArmorGameTests.SLOTS[i], new ItemStack(parts.get(i)));
        player.setItemSlot(EquipmentSlot.FEET, fit(h, player, parts.get(3), ArmorModificationHelper.boots_only,
                new ItemStack(ModItems.PADS_STATIC.get())));
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        var powered = (ModArmorFSBPowered) chest.getItem();
        powered.setCharge(chest, powered.getMaxCharge(chest) - 1);
        h.startSequence()
                .thenExecute(() -> ArmorPadItem.tickWalking(player))
                .thenExecuteAfter(1, () -> {
                    ArmorPadItem.tickWalking(player);
                    h.assertTrue(charge(player, EquipmentSlot.HEAD) == 0, "Pads charge an idle player");
                })
                .thenExecuteAfter(1, () -> {
                    walk(h, player);
                    ArmorPadItem.tickWalking(player);
                    ArmorPadItem.tickWalking(player); // even accidental duplicate invocation must credit once
                    h.assertTrue(charge(player, EquipmentSlot.HEAD) == 2 && charge(player, EquipmentSlot.LEGS) == 2
                            && charge(player, EquipmentSlot.FEET) == 2 && powered.getCharge(chest) == powered.getMaxCharge(chest),
                            "Real ground movement did not charge the unpowered matching set once, capped at capacity");
                })
                .thenExecuteAfter(1, () -> {
                    player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    walk(h, player);
                    ArmorPadItem.tickWalking(player);
                    h.assertTrue(charge(player, EquipmentSlot.FEET) == 2, "Static pads charge a mixed outfit");
                    player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(parts.get(0)));
                    player.setItemSlot(EquipmentSlot.FEET, new ItemStack(parts.get(3)));
                })
                .thenExecuteAfter(1, () -> {
                    walk(h, player);
                    ArmorPadItem.tickWalking(player);
                    h.assertTrue(charge(player, EquipmentSlot.HEAD) == 0, "Removed pads still charged on the next tick");
                    player.discard();
                    MainRegistry.LOGGER.info("HBM_STATIC_PADS_PASS groundMovement=true capped=true idleMixedAndRemovedOff=true oncePerTick=true");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", batch = "protective_cladding")
    public static void obsidianProtectsDroppedArmorButNeverItsWearer(GameTestHelper h) {
        var cladding = craft(h, ModItems.OBSIDIAN_CLADDING.get(), Map.of('O', Blocks.OBSIDIAN.asItem(),
                'P', ModItems.PLATE_STEEL.get(), 'D', ModItems.DUCTTAPE.get()), "OOO", "PDP", "OOO");
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        var level = h.getLevel();
        var protectedStack = fit(h, player, Items.IRON_CHESTPLATE, ArmorModificationHelper.cladding, cladding);
        var drop = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), protectedStack);
        var saved = drop.saveWithoutId(new CompoundTag());
        var reloaded = new ItemEntity(level, 0, 0, 0, ItemStack.EMPTY);
        reloaded.load(saved);
        try {
            var sources = level.damageSources();
            h.assertTrue(!reloaded.hurt(sources.lava(), 10F)
                    && !reloaded.hurt(sources.explosion(null, null), 10F)
                    && !reloaded.isRemoved(), "Cladding did not protect the saved drop");
            player.setGameMode(GameType.SURVIVAL);
            player.setItemSlot(EquipmentSlot.CHEST, protectedStack);
            h.assertTrue(damage(player, sources.lava(), 8F) == 8F, "Obsidian accidentally made the wearer fireproof");
            reloaded.setItem(new ItemStack(Items.IRON_CHESTPLATE));
            h.assertTrue(reloaded.hurt(sources.lava(), 10F) && reloaded.isRemoved(), "A replacement item inherited invulnerability");
            h.assertTrue(drop.hurt(sources.fellOutOfWorld(), 10F) && drop.isRemoved(), "Clad armor survived the void");
        } finally { drop.discard(); reloaded.discard(); player.discard(); }
        MainRegistry.LOGGER.info("HBM_OBSIDIAN_CLADDING_PASS originalRecipe=true droppedFireAndBlast=true survivesLoad=true notWearerOrVoid=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "armor_polish")
    public static void armorPolishDropsAndRollsPerWornPiece(GameTestHelper h) {
        var level = h.getLevel();
        var origin = h.absolutePos(new BlockPos(1, 2, 1));
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, origin);
        var polish = ModItems.ARMOR_POLISH.get();
        var tables = level.getServer().getLootData();
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(origin))
                .create(LootContextParamSets.CHEST);
        var smith = tables.getLootTable(BuiltInLootTables.VILLAGE_WEAPONSMITH);
        h.assertTrue(smith.getPool(ArmorPolishLoot.POOL) != null
                && level.getRecipeManager().getRecipes().stream().noneMatch(r -> r.getResultItem(level.registryAccess()).is(polish)),
                "Polish must be loot, not a craftable fallback");
        ItemStack found = ItemStack.EMPTY;
        int smithHits = 0, roomHits = 0;
        var room = tables.getLootTable(RedRoomLockBlock.LOOT);
        for (long seed = 1; seed <= 256; seed++) {
            var chest = smith.getRandomItems(params, seed).stream().filter(s -> s.is(polish)).findFirst();
            if (chest.isPresent()) { found = chest.get(); smithHits++; }
            if (room.getRandomItems(params, seed).stream().anyMatch(s -> s.is(polish))) roomHits++;
        }
        try {
            h.assertTrue(smithHits > 15 && smithHits < 65 && roomHits > 15, "Polish was not available in both real chest pools");
            player.setGameMode(GameType.SURVIVAL);
            player.getInventory().add(found.copy());
            var source = player.damageSources().generic();
            h.assertTrue(rollHits(player, source) == 0, "Carried polish applied without installed armor");
            player.setItemSlot(EquipmentSlot.HEAD, fit(h, player, Items.IRON_HELMET, ArmorModificationHelper.extra, found.copy()));
            int one = rollHits(player, source);
            player.setItemSlot(EquipmentSlot.LEGS, fit(h, player, Items.IRON_LEGGINGS, ArmorModificationHelper.extra, found.copy()));
            int two = rollHits(player, source);
            h.assertTrue(one >= 140 && one <= 270 && two >= 310 && two <= 490
                    && rollHits(player, player.damageSources().fellOutOfWorld()) == 0,
                    "Wrong independent 5% rolls or polish blocked void damage: " + one + "/" + two);
        } finally { player.discard(); }
        MainRegistry.LOGGER.info("HBM_ARMOR_POLISH_PASS realLoot=true lootOnly=true wornPerPiece=true noVoid=true");
        h.succeed();
    }

    static ItemStack craft(GameTestHelper h, Item item, Map<Character, Item> materials, String... rows) {
        var grid = new ArrayList<ItemStack>();
        for (String row : rows) for (char symbol : row.toCharArray()) {
            var material = materials.get(symbol);
            grid.add(material == null ? ItemStack.EMPTY : new ItemStack(material));
        }
        return WatzProgressionGameTests.craft(h, "armor/" + BuiltInRegistries.ITEM.getKey(item).getPath(), grid);
    }

    private static ItemStack fit(GameTestHelper h, ServerPlayer player, Item armor, int slot, ItemStack mod) {
        var menu = new ArmorTableMenu(1, player.getInventory(), player.blockPosition());
        menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).set(new ItemStack(armor));
        h.assertTrue(menu.getSlot(slot).mayPlace(mod), "Table rejects " + mod + " on " + armor);
        menu.getSlot(slot).set(mod);
        var fitted = menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).remove(1);
        h.assertTrue(ArmorModificationHelper.pryMod(fitted, slot).is(mod.getItem()), "Table did not persist the installed upgrade");
        return fitted;
    }

    private static void walk(GameTestHelper h, ServerPlayer player) {
        float before = player.walkDist;
        player.move(MoverType.SELF, new Vec3(.18, 0D, 0D));
        player.setOnGround(true);
        h.assertTrue(player.walkDist > before, "GameTest player did not walk");
    }

    private static long charge(ServerPlayer player, EquipmentSlot slot) {
        var stack = player.getItemBySlot(slot);
        return ((ModArmorFSBPowered) stack.getItem()).getCharge(stack);
    }

    private static int rollHits(ServerPlayer player, DamageSource source) {
        player.getRandom().setSeed(1209123L);
        int stopped = 0;
        for (int i = 0; i < 4096; i++) if (damage(player, source, 8F) == 0F) stopped++;
        return stopped;
    }

    private static float damage(ServerPlayer player, DamageSource source, float amount) {
        var event = new LivingHurtEvent(player, source, amount);
        PowerArmorHandlers.onLivingHurt(event);
        return event.getAmount();
    }
}
