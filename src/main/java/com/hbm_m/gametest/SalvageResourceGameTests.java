package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.bomb.LandmineBlock;
import com.hbm_m.blockentity.bomb.DataDrivenBombBlockEntity;
import com.hbm_m.blockentity.machines.MachineCentrifugeBlockEntity;
import com.hbm_m.blockentity.machines.MachineShredderBlockEntity;
import com.hbm_m.bomb.BombDefinitionManager;
import com.hbm_m.bomb.BombEffectProfile;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.datagen.recipes.CommonResourceRecipeGenerator;
import com.hbm_m.event.BombDefuser;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.recipe.ShredderRecipe;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.fml.ModList;

@GameTestHolder(RefStrings.MODID)
@PrefixGameTestTemplate(false)
public final class SalvageResourceGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private SalvageResourceGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void defuserInteractionRecoversDudMaterialsExactlyOnce(GameTestHelper helper) {
        BlockPos absolute = helper.absolutePos(POS);
        var player = CompatibilityGameTests.makeHeadlessPlayer(helper, absolute.above(2));
        boolean previousSafeMode = LandmineBlock.safeMode;
        try {
            player.setGameMode(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DEFUSER.get()));
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.DEFUSER.get()));
            var fixtures = Map.of(
                    ModBlocks.DUD_NUKE.get(), Map.of(ModItems.BILLET_PLUTONIUM.get(), 4, ModItems.BALL_TNT.get(), 8),
                    ModBlocks.DUD_SALTED.get(), Map.of(ModItems.BILLET_PLUTONIUM.get(), 2,
                            ModItems.BALL_TNT.get(), 8, ModItems.COBALT_RAW.get(), 8),
                    ModBlocks.DUD_CONVENTIONAL.get(), Map.of(ModItems.PLATE_STEEL.get(), 8, ModItems.BALL_TNT.get(), 16));
            for (var fixture : fixtures.entrySet()) {
                helper.setBlock(POS, fixture.getKey());
                var hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
                var result = player.gameMode.useItemOn(player, helper.getLevel(),
                        player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
                helper.assertTrue(result.consumesAction(), "Defuser's real interaction hook did not handle the dud");
                helper.assertTrue(helper.getLevel().getBlockState(absolute).isAir(), "Defused dud remained placed");
                helper.assertTrue(LandmineBlock.safeMode == previousSafeMode, "Defusing leaked global safe mode");
                helper.assertFalse(BombDefuser.defuse(player, InteractionHand.OFF_HAND, absolute),
                        "An off-hand/repeated click salvaged the same dud twice");
                List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absolute).inflate(0.75));
                helper.assertTrue(drops.size() == fixture.getValue().size(), "Unexpected extra dud salvage");
                fixture.getValue().forEach((item, count) -> helper.assertTrue(drops.stream()
                                .filter(entity -> entity.getItem().is(item)).mapToInt(entity -> entity.getItem().getCount()).sum() == count,
                        "Wrong salvage count for " + item));
                drops.forEach(ItemEntity::discard);
            }
        } finally {
            LandmineBlock.safeMode = previousSafeMode;
            player.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void dudSalvageRejectsWrongToolsAndNonBuildingPlayers(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.DUD_NUKE.get());
        BlockPos absolute = helper.absolutePos(POS);
        var player = CompatibilityGameTests.makeHeadlessPlayer(helper, absolute.above(2));
        boolean previousSafeMode = LandmineBlock.safeMode;
        try {
            player.setGameMode(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
            helper.assertFalse(BombDefuser.defuse(player, InteractionHand.MAIN_HAND, absolute), "Wrong tool produced salvage");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DEFUSER.get()));
            for (GameType mode : List.of(GameType.SPECTATOR, GameType.ADVENTURE)) {
                player.setGameMode(mode);
                helper.assertFalse(BombDefuser.defuse(player, InteractionHand.MAIN_HAND, absolute), "Non-building player defused a dud");
            }
            helper.assertTrue(helper.getLevel().getBlockState(absolute).is(ModBlocks.DUD_NUKE.get()), "Denied interaction removed the dud");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absolute)).isEmpty(), "Denied interaction paid salvage");
            player.setGameMode(GameType.SURVIVAL);
            LandmineBlock.safeMode = true;
            helper.assertTrue(BombDefuser.defuse(player, InteractionHand.MAIN_HAND, absolute), "Valid defusing failed");
            helper.assertTrue(LandmineBlock.safeMode, "Defusing overwrote an existing safe-mode setting");
        } finally {
            LandmineBlock.safeMode = previousSafeMode;
            player.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void salvagedCustomNukeHasNuclearProfileAndPersistsArmed(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.NUKE_CUSTOM.get());
        var bomb = (DataDrivenBombBlockEntity) helper.getBlockEntity(POS);
        var definition = BombDefinitionManager.find(id("custom_nuke")).orElseThrow();
        helper.assertTrue(bomb.canPlaceItem(0, new ItemStack(ModItems.BALL_TNT.get())), "TNT salvage cannot enter the bomb");
        helper.assertTrue(bomb.canPlaceItem(1, new ItemStack(ModItems.BILLET_PLUTONIUM.get())), "Fuel salvage cannot enter the bomb");
        helper.assertFalse(bomb.canPlaceItem(2, new ItemStack(ModItems.getIngot(ModIngots.URANIUM).get())), "Natural uranium became bomb-ready fuel");
        bomb.setItem(0, new ItemStack(ModItems.BALL_TNT.get(), 7));
        bomb.setItem(1, new ItemStack(ModItems.BILLET_PLUTONIUM.get(), 4));
        helper.assertTrue(definition.evaluate(bomb).scores().get("nuke") == 0D, "Nuclear score bypassed the explosive gate");
        bomb.setItem(0, new ItemStack(ModItems.BALL_TNT.get(), 8));
        var evaluation = definition.evaluate(bomb);
        helper.assertTrue(evaluation.ready() && evaluation.profile() == BombEffectProfile.STANDARD
                        && evaluation.fallout() && evaluation.radiation() && evaluation.scores().get("nuke") == 60D,
                "Dud salvage did not produce the expected nuclear profile: " + evaluation);
        helper.assertTrue(bomb.arm(), "Salvaged Custom Nuke could not arm");
        try {
            var saved = bomb.saveWithoutMetadata();
            var restored = new DataDrivenBombBlockEntity(bomb.getBlockPos(), bomb.getBlockState());
            restored.load(saved);
            helper.assertTrue(restored.isArmed() && restored.fuseRemaining() == bomb.fuseRemaining(), "Armed salvage bomb lost its fuse on reload");
            helper.assertTrue(definition.evaluate(restored).equals(evaluation), "Salvage inventory or yield changed on reload");
            helper.assertTrue(restored.disarm() && restored.getItem(1).getCount() == 4, "Safe disarming lost the recovered fuel");
        } finally {
            bomb.disarm();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 230)
    public static void poweredCentrifugeRefinesSalvageAfterSaveReload(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.CENTRIFUGE.get());
        var machine = (MachineCentrifugeBlockEntity) helper.getBlockEntity(POS);
        machine.getInventory().setStackInSlot(1, new ItemStack(ModItems.BILLET_PLUTONIUM.get()));
        machine.setEnergyStored(10_000);
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(machine.getContainerData().get(0) > 0, "Centrifuge did not begin processing salvage");
            int progress = machine.getContainerData().get(0);
            long energy = machine.getEnergyStored();
            machine.load(machine.saveWithoutMetadata());
            helper.assertTrue(machine.getContainerData().get(0) == progress && machine.getEnergyStored() == energy,
                    "Centrifuge lost progress or power on save/reload");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(machine.getInventory().getStackInSlot(1).isEmpty(), "Salvaged billet not processed");
            assertStack(helper, machine.getInventory().getStackInSlot(2), ModItems.NUGGET_PU239.get(), 5);
            assertStack(helper, machine.getInventory().getStackInSlot(3), ModItems.NUGGET_PU240.get(), 1);
            helper.assertTrue(machine.getEnergyStored() < 10_000, "Refinement used no power");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void blockedSalvageRefinementCannotConsumeOrDuplicateInput(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.CENTRIFUGE.get());
        var machine = (MachineCentrifugeBlockEntity) helper.getBlockEntity(POS);
        machine.getInventory().setStackInSlot(1, new ItemStack(ModItems.BILLET_PLUTONIUM.get()));
        machine.getInventory().setStackInSlot(3, new ItemStack(Items.COBBLESTONE, 64));
        machine.setEnergyStored(10_000);
        helper.runAtTickTime(160, () -> {
            assertStack(helper, machine.getInventory().getStackInSlot(1), ModItems.BILLET_PLUTONIUM.get(), 1);
            helper.assertTrue(machine.getInventory().getStackInSlot(2).isEmpty(), "Blocked coproduct duplicated Pu-239");
            helper.assertTrue(machine.getEnergyStored() == 10_000, "Blocked refinement consumed power");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 150)
    public static void poweredShredderProcessesLimestoneAsbestosAndLignite(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.SHREDDER.get());
        var machine = (MachineShredderBlockEntity) helper.getBlockEntity(POS);
        var inventory = machine.getInventory();
        inventory.setStackInSlot(0, new ItemStack(ModBlocks.RESOURCE_LIMESTONE.get()));
        inventory.setStackInSlot(1, new ItemStack(ModBlocks.ASBESTOS_ORE.get()));
        inventory.setStackInSlot(2, new ItemStack(ModBlocks.LIGNITE_ORE.get()));
        inventory.setStackInSlot(27, new ItemStack(ModItems.BLADE_STEEL.get()));
        inventory.setStackInSlot(28, new ItemStack(ModItems.BLADE_STEEL.get()));
        machine.setEnergyStored(10_000);
        helper.succeedWhen(() -> {
            for (int slot = 0; slot < 3; slot++) helper.assertTrue(inventory.getStackInSlot(slot).isEmpty(), "Ore was not shredded");
            assertStack(helper, inventory.getStackInSlot(9), ModItems.getPowders(ModPowders.LIMESTONE).get(), 4);
            assertStack(helper, inventory.getStackInSlot(10), ModItems.getPowder(ModIngots.ASBESTOS).get(), 2);
            assertStack(helper, inventory.getStackInSlot(11), ModItems.LIGNITE_POWDER.get(), 4);
            helper.assertTrue(machine.getEnergyStored() < 10_000 && inventory.getStackInSlot(27).getDamageValue() == 1,
                    "Ore processing skipped power/blade wear");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void commonResourceRecipesResolveBothStratumIdsAndCookingOutputs(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        CommonResourceRecipeGenerator.strata().forEach((material, blocks) -> {
            var recipe = (ShredderRecipe) recipes.byKey(id("shredder/resource_" + material)).orElseThrow();
            helper.assertFalse(recipe.isIncomplete(), "Empty resource tag: " + material);
            blocks.forEach(block -> helper.assertTrue(recipe.matches(new SimpleContainer(new ItemStack(block)), helper.getLevel()),
                    "Resource recipe rejected published block ID: " + block));
        });
        Map<String, Item> cooked = Map.of(
                "resource_bauxite", ModItems.getIngot(ModIngots.ALUMINUM).get(),
                "resource_hematite", Items.IRON_INGOT, "resource_malachite", Items.COPPER_INGOT,
                "resource_asbestos", ModItems.getIngot(ModIngots.ASBESTOS).get(), "resource_sulfur", ModItems.SULFUR.get(),
                "asbestos_ore", ModItems.getIngot(ModIngots.ASBESTOS).get(), "lignite_ore", ModItems.LIGNITE.get(),
                "sulfur_ore", ModItems.SULFUR.get(), "fluorite_ore", ModItems.FLUORITE.get(), "cinnabar_ore", ModItems.CINNABAR.get());
        cooked.forEach((name, output) -> {
            for (String type : List.of("smelting/", "blasting/")) {
                var recipe = recipes.byKey(id(type + name)).orElseThrow();
                helper.assertFalse(recipe.isIncomplete(), "Empty cooking ingredient: " + recipe.getId());
                assertStack(helper, recipe.getResultItem(helper.getLevel().registryAccess()), output, 1);
            }
        });
        helper.assertTrue(ForgeHooks.getBurnTime(new ItemStack(ModItems.LIGNITE_POWDER.get()), RecipeType.SMELTING) == 1200,
                "Lignite dust lost its legacy furnace fuel value");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void refinedPlutoniumCraftsAUsableCustomNukeModule(GameTestHelper helper) {
        var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);
        for (int slot = 0; slot < 9; slot++) grid.setItem(slot, new ItemStack(ModItems.NUGGET_PU239.get()));
        var recipes = helper.getLevel().getRecipeManager();
        ItemStack ingot = recipes.getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel()).orElseThrow()
                .assemble(grid, helper.getLevel().registryAccess());
        assertStack(helper, ingot, ModItems.getIngot(ModIngots.PLUTONIUM239).get(), 1);
        for (int slot = 0; slot < 9; slot++) {
            grid.setItem(slot, slot == 4 ? ingot : new ItemStack(slot % 2 == 0 ? ModItems.PLATE_COPPER.get() : ModItems.PLATE_LEAD.get()));
        }
        var recipe = recipes.getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel()).orElseThrow();
        helper.assertTrue(recipe.getId().equals(id("crafting/custom_nuke_from_plutonium")), "Pu-239 module recipe was shadowed");
        ItemStack module = recipe.assemble(grid, helper.getLevel().registryAccess());
        assertStack(helper, module, ModItems.CUSTOM_NUKE.get(), 1);
        var bomb = new SimpleContainer(27);
        bomb.setItem(0, new ItemStack(ModItems.BALL_TNT.get(), 8));
        bomb.setItem(1, module);
        var evaluation = BombDefinitionManager.find(id("custom_nuke")).orElseThrow().evaluate(bomb);
        helper.assertTrue(evaluation.ready() && evaluation.profile() == BombEffectProfile.STANDARD, "Refined salvage module cannot fuel a Custom Nuke");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void salvageRefinementRetainsEmcWithoutMultiplyingIt(GameTestHelper helper) {
        if (!Boolean.getBoolean("hbm_m.expectProjectE")
                || ModClothConfig.get().projectEPolicy != ModClothConfig.ProjectEPolicy.PERMISSIVE) {
            helper.succeed();
            return;
        }
        helper.assertTrue(ModList.get().isLoaded("projecte"), "ProjectE runtime missing");
        try {
            Class<?> api = Class.forName("moze_intel.projecte.api.ProjectEAPI");
            Object proxy = api.getMethod("getEMCProxy").invoke(null);
            var getValue = Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue", ItemStack.class);
            long billet = ((Number) getValue.invoke(proxy, new ItemStack(ModItems.BILLET_PLUTONIUM.get()))).longValue();
            long pu239 = ((Number) getValue.invoke(proxy, new ItemStack(ModItems.NUGGET_PU239.get()))).longValue();
            long pu240 = ((Number) getValue.invoke(proxy, new ItemStack(ModItems.NUGGET_PU240.get()))).longValue();
            long module = ((Number) getValue.invoke(proxy, new ItemStack(ModItems.CUSTOM_NUKE.get()))).longValue();
            helper.assertTrue(billet > 0 && pu239 > 0 && pu240 > 0 && module > 0,
                    "Salvage refinement lost EMC: billet=" + billet + " Pu239=" + pu239 + " Pu240=" + pu240 + " module=" + module);
            helper.assertTrue(5 * pu239 + pu240 <= billet, "Salvage centrifuging generated extra EMC");
        } catch (ReflectiveOperationException error) {
            throw new AssertionError("Could not inspect installed ProjectE EMC values", error);
        }
        helper.succeed();
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, path);
    }

    private static void assertStack(GameTestHelper helper, ItemStack stack, Item item, int count) {
        helper.assertTrue(stack.is(item) && stack.getCount() == count,
                "Expected " + count + " " + item + ", got " + stack);
    }
}
