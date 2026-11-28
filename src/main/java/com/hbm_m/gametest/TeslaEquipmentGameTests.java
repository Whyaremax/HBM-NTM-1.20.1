package com.hbm_m.gametest;

import com.hbm_m.armormod.item.BackTeslaItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.TeslaCoilBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ModArmorFSBPowered;
import com.hbm_m.powerarmor.TeslaDischarge;
import com.hbm_m.util.ArmorUtil;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class TeslaEquipmentGameTests {
    @GameTest(template = "empty", batch = "ppe_tesla_coil")
    public static void originalCraftingPaysForACoilWithRealEnergyAndSaveState(GameTestHelper h) {
        var iron = new ItemStack(Items.IRON_INGOT);
        var cap = new ItemStack(ModItems.CAPACITOR.get());
        var copper = new ItemStack(ModItems.COIL_COPPER.get());
        var red = new ItemStack(ModItems.getIngot(ModIngots.RED_COPPER).get());
        var transformer = WatzProgressionGameTests.craft(h, "crafting/machine_transformer",
                List.of(iron, cap, iron, copper, red, copper, iron, cap, iron));
        h.assertTrue(transformer.is(ModBlocks.MACHINE_TRANSFORMER.get().asItem()), "The original transformer bill did not craft");
        var plastic = new ItemStack(ModItems.getIngot(ModIngots.BAKELITE).get());
        var plank = new ItemStack(Items.SPRUCE_PLANKS);
        var coilItem = WatzProgressionGameTests.craft(h, "crafting/tesla",
                List.of(copper, copper, copper, plastic, iron, plastic, plank, transformer, plank));
        h.assertTrue(coilItem.is(ModBlocks.TESLA.get().asItem()), "Coil could not use actual transformer, tagged Bakelite and spruce planks");
        var tape = new ItemStack(ModItems.DUCTTAPE.get());
        var wire = new ItemStack(ModItems.WIRE_GOLD.get());
        var upgrade = WatzProgressionGameTests.craft(h, "armor/back_tesla",
                List.of(tape, wire, tape, wire, coilItem, wire, tape, wire, tape));
        h.assertTrue(upgrade.is(ModItems.BACK_TESLA.get()), "The original wearable could not consume its coil");
        var meteor = new ItemStack(ModBlocks.METEOR_POLISHED.get());
        var star = new ItemStack(ModBlocks.getIngotBlock(ModIngots.STARMETAL).get());
        var swire = new ItemStack(ModItems.WIRE_SCHRABIDIUM.get());
        var battery = WatzProgressionGameTests.craft(h, "crafting/meteor_battery",
                List.of(meteor, star, meteor, meteor, swire, meteor, meteor, star, meteor));
        h.assertTrue(battery.is(ModBlocks.METEOR_BATTERY.get().asItem()), "Original Meteor Battery bill did not craft");

        var at = new BlockPos(2, 48, 2);
        prepare(h, at);
        h.setBlock(at, ModBlocks.TESLA.get());
        var coil = (TeslaCoilBlockEntity) h.getBlockEntity(at);
        var target = spawn(h, EntityType.HUSK, at.east(8));
        var feHandle = coil.getCapability(ForgeCapabilities.ENERGY, Direction.NORTH);
        var fe = feHandle.orElseThrow(AssertionError::new);
        var he = coil.getCapability(ModCapabilities.HBM_ENERGY_RECEIVER, Direction.DOWN).orElseThrow(AssertionError::new);
        h.runAfterDelay(2, () -> { try {
            tick(h, coil);
            float hp = target.getHealth();
            h.assertTrue(fe.receiveEnergy(8_000, true) == 8_000 && coil.energy() == 0 && !fe.canExtract(),
                    "Simulation added energy or the coil exposed an output");
            h.assertTrue(fe.receiveEnergy(5_000, false) == 5_000 && he.receiveEnergy(3_000, false) == 3_000,
                    "Forge and native cable views could not feed the same storage");
            tick(h, coil);
            h.assertTrue(coil.energy() == 3_000, "Coil miscounted its standard 5,000 HE payment; remaining=" + coil.energy());
            h.assertTrue(target.getHealth() < hp, "Charged coil did not hurt its unobstructed eight-block witness; "
                    + "before=" + hp + " after=" + target.getHealth() + " alive=" + target.isAlive() + " coil=" + coil.getBlockPos() + " target=" + target.position());
            var saved = coil.saveWithoutMetadata();
            h.setBlock(at, Blocks.AIR);
            h.assertTrue(!feHandle.isPresent() && fe.receiveEnergy(1_000, false) == 0 && !he.canReceive(),
                    "A disconnected cable could still charge a removed coil");
            h.setBlock(at, ModBlocks.TESLA.get());
            var loaded = (TeslaCoilBlockEntity) h.getBlockEntity(at);
            loaded.load(saved);
            h.assertTrue(loaded.energy() == 3_000 && loaded.saveWithoutMetadata().getInt("TeslaCooldown") == TeslaDischarge.PERIOD,
                    "Buffer or bounded discharge cadence did not survive reload");
            tick(h, loaded);
            h.assertTrue(loaded.energy() == 3_000, "A low-energy coil used an unpaid pulse");
            h.setBlock(at.below(), ModBlocks.METEOR_BATTERY.get());
            for (int i = 0; i < 6; i++) tick(h, loaded);
            h.assertTrue(loaded.energy() == TeslaCoilBlockEntity.CAPACITY - TeslaCoilBlockEntity.TICK_COST,
                    "The directly adjacent original Meteor Battery failed to replenish its coil");
            h.setBlock(at.below(), Blocks.AIR);
            tick(h, loaded);
            h.assertTrue(loaded.energy() == TeslaCoilBlockEntity.CAPACITY - 2 * TeslaCoilBlockEntity.TICK_COST,
                    "Removing the Meteor Battery left an infinite source");
            MainRegistry.LOGGER.info("HBM_TESLA_COIL_PASS originalCrafts=4 paid10Blocks=true forgeAndNative=true saveCooldown=true staleCapsDenied=true meteorFeed=true");
            h.succeed();
        } finally { target.discard(); } });
    }

    @GameTest(template = "empty", batch = "ppe_worn_tesla", timeoutTicks = 60)
    public static void poweredWearerChargesCreepersAndSpendsOnlyOnValidArcs(GameTestHelper h) {
        var at = new BlockPos(5, 48, 5);
        prepare(h, at);
        var owner = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(at));
        owner.setGameMode(GameType.SURVIVAL);
        var target = spawn(h, EntityType.HUSK, at.east(3));
        var blocked = spawn(h, EntityType.HUSK, at.south(4));
        var out = spawn(h, EntityType.HUSK, at.north(6));
        var creeper = spawn(h, EntityType.CREEPER, at.west(3));
        var cat = spawn(h, EntityType.OCELOT, at.north(2));
        h.setBlock(at.south(2), Blocks.STONE);
        h.setBlock(at.south(2).above(), Blocks.STONE);
        var faraday = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(at.offset(2, 0, 2)));
        CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(faraday);
        faraday.setGameMode(GameType.SURVIVAL);
        faraday.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        faraday.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
        faraday.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.CHAINMAIL_LEGGINGS));
        faraday.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        h.assertTrue(ArmorUtil.checkForFaraday(faraday), "Four qualifying pieces from different armor families should form Faraday shielding");
        var fitted = new ItemStack(ModItems.BACK_TESLA.get());
        var menu = new ArmorTableMenu(4, owner.getInventory(), owner.blockPosition());
        var armor = menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN);
        var socket = menu.getSlot(ArmorModificationHelper.plate_only);
        armor.set(new ItemStack(Items.IRON_CHESTPLATE));
        h.assertFalse(socket.mayPlace(fitted), "An unpowered iron chestplate accepted the electrical backpack");
        installSuit(owner);
        var chest = owner.getItemBySlot(EquipmentSlot.CHEST);
        var powered = (ModArmorFSBPowered) chest.getItem();
        var level = h.getLevel();
        int delay = 1 + (int) Math.floorMod(-(level.getGameTime() + owner.getId() + 1), TeslaDischarge.PERIOD);
        h.runAfterDelay(delay, () -> {
            try {
                owner.getInventory().setItem(0, fitted);
                long start = powered.getCharge(chest);
                float hp = target.getHealth();
                h.assertTrue(target.isAlive() && BackTeslaItem.tick(owner) == 0 && target.getHealth() == hp,
                        "A carried module caused a discharge or the attack witness was already lost");
                armor.set(chest);
                h.assertTrue(socket.mayPlace(fitted), "The powered chestplate rejected its original mount");
                socket.set(fitted);
                ItemStack worn = ItemStack.of(armor.remove(1).save(new CompoundTag()));
                owner.setItemSlot(EquipmentSlot.CHEST, worn);
                var boots = owner.getItemBySlot(EquipmentSlot.FEET);
                ((ModArmorFSBPowered) boots.getItem()).setCharge(boots, 0);
                h.assertTrue(BackTeslaItem.tick(owner) == 0 && powered.getCharge(worn) == start, "A flat piece fired or paid for an arc");
                ((ModArmorFSBPowered) boots.getItem()).setCharge(boots, 30_000);
                float allyHp = faraday.getHealth();
                int arcs = BackTeslaItem.tick(owner);
                h.assertTrue(arcs >= 2 && powered.getCharge(worn) == start - powered.consumption,
                        "Complete powered suit did not discharge once at the normal chest impact price: arcs=" + arcs
                                + " phase=" + Math.floorMod(level.getGameTime() + owner.getId(), TeslaDischarge.PERIOD)
                                + " fitted=" + BackTeslaItem.isFitted(worn) + " charge=" + powered.getCharge(worn));
                h.assertTrue(target.getHealth() < hp && creeper.isPowered()
                                && blocked.getHealth() == blocked.getMaxHealth() && out.getHealth() == out.getMaxHealth()
                                && cat.getHealth() == cat.getMaxHealth() && faraday.getHealth() == allyHp,
                        "Wearable pulse lost range/occlusion, cat exception, creeper charging, or Faraday protection");
                h.assertTrue(BackTeslaItem.isFitted(worn), "Reloaded chest lost the fitted module");
                ArmorModificationHelper.removeMod(worn, ArmorModificationHelper.plate_only);
                h.assertTrue(BackTeslaItem.tick(owner) == 0, "Removing attachment still let it fire");
                MainRegistry.LOGGER.info("HBM_BACK_TESLA_PASS unpoweredRejected=true realArmorTable=true savedMount=true fiveBlocks=true wall=true cat=true creeper=true faraday=true paidChest=true");
                h.succeed();
            } finally {
                owner.discard(); faraday.discard(); target.discard(); blocked.discard(); out.discard(); creeper.discard(); cat.discard();
            }
        });
    }

    private static <T extends LivingEntity> T spawn(GameTestHelper h, EntityType<T> type, BlockPos pos) {
        h.getLevel().getChunkAt(h.absolutePos(pos));
        var mob = h.spawn(type, pos);
        if (mob instanceof net.minecraft.world.entity.Mob m) m.setNoAi(true);
        mob.setNoGravity(true);
        return mob;
    }

    private static void prepare(GameTestHelper h, BlockPos center) {
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
            for (int y = 0; y <= 2; y++) h.setBlock(center.offset(x, y, z), Blocks.AIR);
        }
    }

    private static void tick(GameTestHelper h, TeslaCoilBlockEntity coil) {
        TeslaCoilBlockEntity.tick(h.getLevel(), coil.getBlockPos(), coil.getBlockState(), coil);
    }

    static void installSuit(ServerPlayer player) {
        var pieces = List.of(ModItems.HEV_HELMET.get(), ModItems.HEV_PLATE.get(), ModItems.HEV_LEGS.get(), ModItems.HEV_BOOTS.get());
        for (var piece : pieces) {
            var armor = (ModArmorFSBPowered) piece;
            var stack = new ItemStack(armor);
            armor.setCharge(stack, 30_000);
            player.setItemSlot(armor.getEquipmentSlot(), stack);
        }
    }
}
