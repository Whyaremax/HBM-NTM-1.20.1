package com.hbm_m.gametest;

import com.hbm_m.armormod.item.GasSensorItem;
import com.hbm_m.armormod.item.NightVisionModItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.effect.EntityMist;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ModArmorFSBPowered;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class HelmetEquipmentGameTests {
    @GameTest(template = "empty", batch = "ppe_helmet_optics")
    public static void gogglesUseElectricSetPersistSwitchAndDebitOnlyTheHelmet(GameTestHelper h) {
        var optic = ModItems.NIGHT_VISION.get();
        var circuit = ModItems.ANALOG_CIRCUIT.get();
        var goggles = ProtectiveArmorModGameTests.craft(h, optic,
                Map.of('P', ModItems.getIngot(ModIngots.POLYMER).get(), 'G', Items.GLASS, 'C', circuit), "P P", "GCG");
        h.assertTrue(goggles.is(optic) && ProtectiveArmorModGameTests.craft(h, optic,
                Map.of('P', ModItems.getIngot(ModIngots.BAKELITE).get(), 'G', Items.RED_STAINED_GLASS, 'C', circuit),
                "P P", "GCG").is(optic), "The optics lost their original alternative liners/glass");
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        try {
            p.setGameMode(GameType.SURVIVAL);
            var menu = new ArmorTableMenu(1, p.getInventory(), p.blockPosition());
            var slot = menu.getSlot(ArmorModificationHelper.helmet_only);
            menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).set(new ItemStack(Items.IRON_CHESTPLATE));
            h.assertFalse(slot.mayPlace(goggles), "Goggles fit the chest");
            var iron = fit(h, p, Items.IRON_HELMET, ArmorModificationHelper.helmet_only, goggles);
            p.setItemSlot(EquipmentSlot.HEAD, iron);
            h.assertFalse(NightVisionModItem.active(p) || NightVisionModItem.setEnabled(p, false),
                    "A regular helmet activates or accepts control for powered optics");
            var t51 = ClassicArmorGameTests.pieces("t51");
            for (int i = 0; i < t51.size(); i++) {
                var stack = i == 0 ? fit(h, p, t51.get(i), ArmorModificationHelper.helmet_only, goggles) : new ItemStack(t51.get(i));
                p.setItemSlot(ClassicArmorGameTests.SLOTS[i], stack);
                ((ModArmorFSBPowered) stack.getItem()).setCharge(stack, 500_000);
            }
            h.assertTrue(NightVisionModItem.active(p) && !p.hasEffect(MobEffects.NIGHT_VISION), "Charged fitted set did not start active without a potion");
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0));
            var vanillaVision = p.getEffect(MobEffects.NIGHT_VISION);
            h.assertTrue(NightVisionModItem.setEnabled(p, false) && !NightVisionModItem.setEnabled(p, true), "No server switch or no packet spam limit");
            var saved = p.getItemBySlot(EquipmentSlot.HEAD).save(new CompoundTag());
            p.setItemSlot(EquipmentSlot.HEAD, ItemStack.of(saved));
            h.assertTrue(!NightVisionModItem.active(p) && p.getEffect(MobEffects.NIGHT_VISION) == vanillaVision, "Disabled optics reverted on reload or removed vanilla vision");
            for (int i = 0; i < 4096; i++) NightVisionModItem.tickUpkeep(p);
            h.assertTrue(charge(p, EquipmentSlot.HEAD) == 500_000, "Disabled optics are still billed");
            p.getCooldowns().removeCooldown(optic);
            h.assertTrue(NightVisionModItem.setEnabled(p, true) && NightVisionModItem.active(p), "Could not re-enable saved optics");
            p.getRandom().setSeed(409621L);
            for (int i = 0; i < 4096; i++) NightVisionModItem.tickUpkeep(p);
            long debited = 500_000 - charge(p, EquipmentSlot.HEAD);
            h.assertTrue(debited > 0 && debited < 50_000 && debited % 1_000 == 0
                    && charge(p, EquipmentSlot.CHEST) == 500_000 && p.getEffect(MobEffects.NIGHT_VISION) == vanillaVision,
                    "Wrong legacy optics cost, modified potion or debited another slot: " + debited);
            var boot = p.getItemBySlot(EquipmentSlot.FEET);
            ((ModArmorFSBPowered) boot.getItem()).setCharge(boot, 0);
            h.assertFalse(NightVisionModItem.active(p), "Zero-power boot did not revoke optics immediately");
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            h.assertFalse(NightVisionModItem.active(p), "A mismatched set powers the optics");
        } finally { p.discard(); }
        MainRegistry.LOGGER.info("HBM_HELMET_OPTICS_PASS exactRecipe=true helmetOnly=true poweredSet=true toggleSaved=true helmetCost=true potionUntouched=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ppe_gas_sensor")
    public static void sensorWarnsForActiveOwnedCloudsWithoutLoadingChunks(GameTestHelper h) {
        var sensor = ProtectiveArmorModGameTests.craft(h, ModItems.GAS_TESTER.get(), Map.of('G', ModItems.PLATE_GOLD.get(),
                'C', ModItems.VACUUM_TUBE.get(), 'I', ModItems.PLATE_IRON.get()), "G  ", "C  ", "I  ");
        h.assertTrue(sensor.is(ModItems.GAS_TESTER.get()), "Gas Sensor lost the gold plate / vacuum tube / iron plate recipe");
        var level = h.getLevel();
        var eye = h.absolutePos(new BlockPos(1, 242, 1));
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, eye.below());
        var cloudPos = eye.offset(3, 0, 1);
        var beyond = eye.offset(7, 0, 0);
        var config = ModClothConfig.get();
        boolean asbestos = config.enableAirborneAsbestos, radiation = config.enableRadiation, gas = config.enableToxicGasHazard;
        EntityMist mist = null;
        try {
            config.enableAirborneAsbestos = config.enableRadiation = config.enableToxicGasHazard = true;
            p.setGameMode(GameType.SURVIVAL);
            h.assertFalse(GasSensorItem.carriesSensor(p), "Empty player carries a sensor");
            p.getInventory().setItem(1, sensor.copy());
            h.assertTrue(GasSensorItem.carriesSensor(p), "Inventory sensor was not recognized");
            p.getInventory().removeItemNoUpdate(1);
            p.setItemSlot(EquipmentSlot.OFFHAND, sensor.copy());
            h.assertTrue(GasSensorItem.carriesSensor(p), "Offhand sensor was not recognized");
            p.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            var chest = fit(h, p, Items.IRON_CHESTPLATE, ArmorModificationHelper.extra, sensor.copy());
            p.setItemSlot(EquipmentSlot.CHEST, ItemStack.of(chest.save(new CompoundTag())));
            h.assertTrue(GasSensorItem.carriesSensor(p), "Saved installation in Special slot was not recognized");
            level.setBlockAndUpdate(cloudPos, ModBlocks.GAS_COAL.get().defaultBlockState());
            h.assertFalse(GasSensorItem.hasNearbyGas(level, eye), "Removed coal lung gas produced a warning");
            level.setBlockAndUpdate(cloudPos, ModBlocks.GAS_MONOXIDE.get().defaultBlockState());
            h.assertFalse(GasSensorItem.hasNearbyGas(level, eye), "Inert placeholder or tag emitted an alarm");
            level.setBlockAndUpdate(cloudPos, ModBlocks.GAS_ASBESTOS.get().defaultBlockState());
            h.assertTrue(GasSensorItem.hasNearbyGas(level, eye), "Odd-offset asbestos cloud was missed");
            config.enableAirborneAsbestos = false;
            h.assertFalse(GasSensorItem.hasNearbyGas(level, eye), "Disabled airborne asbestos emitted a warning");
            level.setBlockAndUpdate(cloudPos, ModBlocks.GAS_RADON_TOMB.get().defaultBlockState());
            h.assertTrue(GasSensorItem.hasNearbyGas(level, eye), "Tomb gas was missed at breathing height");
            config.enableRadiation = false;
            h.assertFalse(GasSensorItem.hasNearbyGas(level, eye), "Disabled radiation gas emitted a warning");
            level.removeBlock(cloudPos, false);
            config.enableRadiation = true;
            level.setBlockAndUpdate(beyond, ModBlocks.GAS_RADON_TOMB.get().defaultBlockState());
            h.assertFalse(GasSensorItem.hasNearbyGas(level, eye), "Warning extended past the sensor range");
            // Keep the entity in the player's test chunk. Odd offsets and
            // unloaded-neighbor behavior are already covered by the block checks.
            mist = spawnMist(h, eye.below(), Fluids.WATER);
            h.assertFalse(GasSensorItem.hasNearbyGas(level, eye), "Vanilla water mist falsely warned");
            mist.setFluidType(FluidType.forFluid(ModFluids.PHOSGENE.getSource()));
            h.assertTrue(GasSensorItem.hasNearbyGas(level, eye), "A real HBM toxic mist was not detected");
            mist.setFluidType(FluidType.forFluid(ModFluids.SOURGAS.getSource()));
            h.assertTrue(GasSensorItem.hasNearbyGas(level, eye), "A real HBM sour-gas mist was not detected");
            config.enableToxicGasHazard = false;
            h.assertFalse(GasSensorItem.hasNearbyGas(level, eye), "Disabled toxic gas emitted a warning");
            var unloaded = new BlockPos(1000010, 220, -1000010);
            var chunks = level.getChunkSource();
            int cx = unloaded.getX() >> 4, cz = unloaded.getZ() >> 4;
            h.assertTrue(chunks.getChunkNow(cx, cz) == null && !GasSensorItem.hasNearbyGas(level, unloaded)
                    && chunks.getChunkNow(cx, cz) == null, "Sensor loaded a remote chunk");
        } finally {
            if (mist != null) mist.discard();
            level.removeBlock(cloudPos, false);
            level.removeBlock(beyond, false);
            config.enableAirborneAsbestos = asbestos; config.enableRadiation = radiation; config.enableToxicGasHazard = gas;
            p.discard();
        }
        MainRegistry.LOGGER.info("HBM_GAS_SENSOR_PASS exactRecipe=true inventoryOffhandAndArmor=true actualGasBlocksAndMist=true disabledAndInertQuiet=true loadedOnly=true");
        h.succeed();
    }

    private static EntityMist spawnMist(GameTestHelper h, BlockPos at, Fluid fluid) {
        var mist = new EntityMist(ModEntities.ENTITY_MIST.get(), h.getLevel());
        mist.setPos(at.getX() + .5D, at.getY(), at.getZ() + .5D);
        mist.setFluidType(FluidType.forFluid(fluid)).setArea(2F, 2F).setDuration(40);
        h.assertTrue(h.getLevel().addFreshEntity(mist), "Could not spawn the test mist");
        mist.tick();
        return mist;
    }

    private static ItemStack fit(GameTestHelper h, ServerPlayer p, Item item, int slot, ItemStack mod) {
        var table = new ArmorTableMenu(1, p.getInventory(), p.blockPosition());
        var shell = table.getSlot(ArmorTableMenu.SLOT_ARMOR_IN);
        shell.set(new ItemStack(item));
        h.assertTrue(table.getSlot(slot).mayPlace(mod), "Incorrect armor table slot contract: " + mod);
        table.getSlot(slot).set(mod.copy());
        var fitted = shell.remove(1);
        h.assertTrue(ArmorModificationHelper.pryMod(fitted, slot).is(mod.getItem()), "Armor table did not save the hardware");
        return fitted;
    }

    private static long charge(ServerPlayer p, EquipmentSlot slot) {
        var stack = p.getItemBySlot(slot);
        return ((ModArmorFSBPowered) stack.getItem()).getCharge(stack);
    }
}
