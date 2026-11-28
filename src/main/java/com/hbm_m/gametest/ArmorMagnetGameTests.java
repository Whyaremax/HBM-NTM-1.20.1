package com.hbm_m.gametest;

import com.hbm_m.armormod.item.ArmorMagnetItem;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineCrucibleBlockEntity;
import com.hbm_m.blockentity.machines.MachineFoundryBasinBlockEntity;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class ArmorMagnetGameTests {
    static List<Item> tiers() {
        return List.of(ModItems.LODESTONE.get(), ModItems.HORSESHOE_MAGNET.get(), ModItems.INDUSTRIAL_MAGNET.get());
    }

    @GameTest(template = "empty", batch = "ppe_magnet_crafting")
    public static void magnetsHaveAnOriginalFurnaceFindAndPaidUpgradeChain(GameTestHelper h) {
        var offset = new BlockPos(3, 2, 1);
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(offset.above()));
        var lodestone = tiers().get(0);
        try {
            p.setGameMode(GameType.SURVIVAL);
            var wrong = ReactiveArmorGameTests.cook(h, offset, new ItemStack(Items.RAW_GOLD));
            p.getRandom().setSeed(MedicalArmorGameTests.seed(64, 0));
            ReactiveArmorGameTests.takeFromFurnace(p, wrong);
            h.assertTrue(p.getInventory().countItem(lodestone) == 0, "Other ingots paid the iron-only bonus");
            var paid = ReactiveArmorGameTests.cook(h, offset, new ItemStack(Items.RAW_IRON));
            p.getRandom().setSeed(MedicalArmorGameTests.seed(64, 1));
            ReactiveArmorGameTests.takeFromFurnace(p, paid);
            h.assertTrue(p.getInventory().countItem(lodestone) == 0, "Missed find made a lodestone");
            paid = ReactiveArmorGameTests.cook(h, offset, new ItemStack(Items.RAW_IRON));
            p.getRandom().setSeed(MedicalArmorGameTests.seed(64, 0));
            ReactiveArmorGameTests.takeFromFurnace(p, paid);
            ReactiveArmorGameTests.takeFromFurnace(p, paid);
            h.assertTrue(p.getInventory().countItem(lodestone) == 1 && p.getInventory().countItem(Items.IRON_INGOT) == 2
                    && paid.getItem(2).isEmpty(), "Vanilla iron extraction did not pay one lodestone or was repeatable");

            var smelt = (AbstractCookingRecipe) h.getLevel().getRecipeManager()
                    .byKey(RefStrings.resourceLocation("armor/lodestone_iron_crystal")).orElseThrow();
            h.assertTrue(smelt.getIngredients().stream().anyMatch(i -> i.test(new ItemStack(lodestone)))
                            && smelt.getResultItem(h.getLevel().registryAccess()).is(ModItems.CRYSTAL_IRON.get())
                            && smelt.getExperience() == 5F, "Original iron crystal furnace conversion missing");
            var horseshoe = ProtectiveArmorModGameTests.craft(h, tiers().get(1), Map.of('L', lodestone, 'I', Items.IRON_INGOT),
                    "L L", "I I", "ILI");
            var wire = castRealWire(h);
            var industrial = ProtectiveArmorModGameTests.craft(h, tiers().get(2), Map.of('S', ModItems.getIngot(ModIngots.STEEL).get(),
                    'M', horseshoe.getItem(), 'B', wire.getItem()), "SMS", " B ", "SMS");
            h.assertTrue(horseshoe.is(tiers().get(1)) && industrial.is(tiers().get(2)), "Wrong original magnet recipe output");
        } finally { p.discard(); }
        MainRegistry.LOGGER.info("HBM_MAGNET_CRAFT_PASS furnaceIronFind=true missedNoFind=true exactUpgradeBills=true paidRedCopperWire=true");
        h.succeed();
    }

    private static ItemStack castRealWire(GameTestHelper h) {
        var pos = new BlockPos(3, 1, 2);
        var basinPos = pos.west(2); // The north-facing crucible's model pours from the west spout.
        var level = h.getLevel();
        h.setBlock(pos, ModBlocks.CRUCIBLE.get());
        var pot = (MachineCrucibleBlockEntity) h.getBlockEntity(pos);
        var items = pot.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        var energy = pot.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        h.assertTrue(items.insertItem(0, new ItemStack(ModItems.getIngot(ModIngots.RED_COPPER).get()), false).isEmpty(),
                "Crucible denied Red Copper");
        for (int i = 0; i < MachineCrucibleBlockEntity.PROCESS_TIME; i++) {
            h.assertTrue(energy.receiveEnergy(3, false) == 3, "Crucible rejected finite paid heat");
            MachineCrucibleBlockEntity.serverTick(level, pot.getBlockPos(), pot.getBlockState(), pot);
        }
        h.assertTrue(pot.getMaterialNinths(MaterialType.MINGRADE) == 9_000, "Red Copper didn't melt to the named Mingrade material");
        h.setBlock(basinPos, ModBlocks.FOUNDRY_BASIN.get());
        var basin = (MachineFoundryBasinBlockEntity) h.getBlockEntity(basinPos);
        h.assertTrue(basin.insertMold(new ItemStack(ModItems.MOLD_WIRE_DENSE.get())), "Foundry basin refused its dense wire mold");
        for (int i = 0; i < 7; i++) MachineCrucibleBlockEntity.serverTick(level, pot.getBlockPos(), pot.getBlockState(), pot);
        for (int i = 0; i < MachineFoundryBasinBlockEntity.COOLOFF_TIME; i++)
            MachineFoundryBasinBlockEntity.tick(level, basin.getBlockPos(), basin.getBlockState(), basin);
        var result = basin.takeOutput();
        h.assertTrue(result.is(ModItems.WIRE_DENSE_MINGRADE.get()) && result.getCount() == 1
                && pot.getMaterialNinths(MaterialType.MINGRADE) == 0 && basin.takeOutput().isEmpty(), "Casting lost or duplicated Red Copper");
        return result;
    }

    @GameTest(template = "empty", batch = "ppe_magnet_motion", timeoutTicks = 80)
    public static void fittedMagnetTiersPulseAndPreserveDropAndToggleRules(GameTestHelper h) {
        var level = h.getLevel();
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 242, 1)));
        p.setGameMode(GameType.SURVIVAL);
        var origin = p.position();
        var drop = List.of(drop(h, origin.add(0, 4, 0), 0), drop(h, origin.add(0, 7, 0), 1),
                drop(h, origin.add(0, 11, 0), 2), drop(h, origin.add(0, 15, 0), 3),
                drop(h, origin.add(0, 3, 0), 4));
        drop.get(4).setPickUpDelay(400);
        var pulse = (Runnable) () -> h.assertTrue(Math.floorMod(level.getGameTime() + p.getId(), ArmorMagnetItem.INTERVAL) == 0,
                "Waiting for magnetic pulse");
        h.startSequence().thenIdle(2).thenWaitUntil(pulse).thenExecute(() -> {
            try {
                p.getInventory().add(new ItemStack(tiers().get(2)));
                h.assertFalse(ArmorMagnetItem.toggle(p), "An unworn magnet authorized the server toggle");
                ArmorMagnetItem.tickWorn(p);
                h.assertTrue(drop.stream().allMatch(d -> d.getDeltaMovement().lengthSqr() == 0), "Carried magnet pulled items");
                for (int tier = 0; tier < tiers().size(); tier++) {
                    var boots = MedicalArmorGameTests.fit(h, p, Items.IRON_BOOTS, tiers().get(tier));
                    p.setItemSlot(EquipmentSlot.FEET, ItemStack.of(boots.save(new CompoundTag())));
                    drop.forEach(d -> d.setDeltaMovement(Vec3.ZERO));
                    ArmorMagnetItem.tickWorn(p);
                    for (int i = 0; i < drop.size(); i++) {
                        h.assertTrue(i <= tier ? drop.get(i).getDeltaMovement().y < -.15
                                : drop.get(i).getDeltaMovement().lengthSqr() == 0,
                                "Range or pickup delay ignored at tier=" + tier + ", drop=" + i);
                    }
                }
                p.setItemSlot(EquipmentSlot.LEGS, MedicalArmorGameTests.fit(h, p, Items.IRON_LEGGINGS, tiers().get(0)));
                drop.forEach(d -> d.setDeltaMovement(Vec3.ZERO));
                ArmorMagnetItem.tickWorn(p);
                h.assertTrue(drop.get(0).getDeltaMovement().y < -.35 && drop.get(1).getDeltaMovement().y > -.25,
                        "Magnetic acceleration did not stack only where ranges overlap");

                h.assertTrue(ArmorMagnetItem.toggle(p) && !ArmorMagnetItem.isEnabled(p) && !ArmorMagnetItem.toggle(p),
                        "Toggle or repeated packet cooldown failed");
                var saved = p.saveWithoutId(new CompoundTag());
                p.getPersistentData().remove(Player.PERSISTED_NBT_TAG);
                h.assertTrue(ArmorMagnetItem.isEnabled(p), "Default should be enabled");
                p.load(saved);
                h.assertFalse(ArmorMagnetItem.isEnabled(p), "Off state did not survive vanilla player serialization");
                drop.forEach(d -> d.setDeltaMovement(Vec3.ZERO));
                ArmorMagnetItem.tickWorn(p);
                h.assertTrue(drop.stream().allMatch(d -> d.getDeltaMovement().lengthSqr() == 0), "Disabled magnet pulled a drop");
            } finally { p.discard(); drop.forEach(ItemEntity::discard); }
            MainRegistry.LOGGER.info("HBM_MAGNET_MOTION_PASS radii=5/8/12 stacking=true pickupDelay=true saveToggle=true noClientMotion=true");
        }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "ppe_magnet_budget", timeoutTicks = 80)
    public static void magnetOnlyProcessesBoundedLoadedItems(GameTestHelper h) {
        var level = h.getLevel();
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 242, 1)));
        p.setGameMode(GameType.SURVIVAL);
        var origin = p.position();
        var items = new ArrayList<ItemEntity>();
        p.setItemSlot(EquipmentSlot.HEAD, MedicalArmorGameTests.fit(h, p, Items.IRON_HELMET, ModItems.INDUSTRIAL_MAGNET.get()));
        for (int i = 0; i < 72; i++) items.add(drop(h, origin.add(0, 4 + i * .05, 0), i));
        h.startSequence().thenIdle(2).thenWaitUntil(() -> {
            // Accepted by addFreshEntity does not guarantee the entity section is query-visible yet.
            // Proceed only once all fixture drops are exactly what a
            // loaded local entity query would enumerate, then wait for the wearer's pulse phase.
            var visible = level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(12),
                    item -> item.isAlive() && !item.hasPickUpDelay() && !item.getItem().isEmpty());
            h.assertTrue(visible.size() == items.size() && visible.containsAll(items),
                    "Waiting for all 72 fixture drops to become visible to the loaded entity query; found " + visible.size());
            h.assertTrue(Math.floorMod(level.getGameTime() + p.getId(), ArmorMagnetItem.INTERVAL) == 0, "Waiting for pulse");
        })
                .thenExecute(() -> {
                    try {
                        long remote = 1_000_000;
                        var chunks = level.getChunkSource();
                        h.assertTrue(p.isAlive() && !p.isSpectator() && ArmorMagnetItem.wearsMagnet(p) && ArmorMagnetItem.isEnabled(p),
                                "Budget fixture is not an active Industrial Magnet wearer");
                        h.assertTrue(chunks.getChunkNow((int) remote, (int) remote) == null, "Remote witness chunk loaded");
                        items.forEach(item -> item.setDeltaMovement(Vec3.ZERO));
                        ArmorMagnetItem.tickWorn(p);
                        long pulled = items.stream().filter(i -> i.getDeltaMovement().lengthSqr() > 0).count();
                        h.assertTrue(pulled == ArmorMagnetItem.MAX_ITEMS_PER_PULSE, "Wrong number of items affected by a pulse: " + pulled);
                        h.assertTrue(chunks.getChunkNow((int) remote, (int) remote) == null, "Magnet force-loaded a remote chunk");
                    } finally { items.forEach(ItemEntity::discard); p.discard(); }
                    MainRegistry.LOGGER.info("HBM_MAGNET_BUDGET_PASS actualDrops=72 pulsed=64 loadedOnly=true");
                }).thenSucceed();
    }

    private static ItemEntity drop(GameTestHelper h, Vec3 origin, int identity) {
        var stack = new ItemStack(Items.STONE);
        stack.getOrCreateTag().putInt("magnet_test_identity", identity);
        var entity = new ItemEntity(h.getLevel(), origin.x, origin.y, origin.z, stack, 0, 0, 0);
        entity.setNoGravity(true);
        entity.setNoPickUpDelay();
        h.assertTrue(h.getLevel().addFreshEntity(entity), "Could not spawn a loaded magnet test drop");
        return entity;
    }
}
