package com.hbm_m.gametest;

import com.hbm_m.armormod.item.WingsItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.AnvilBlockEntity;
import com.hbm_m.inventory.menu.AnvilMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.network.WingInputPacket;
import com.hbm_m.powerarmor.WingFlight;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe_transplant")
@PrefixGameTestTemplate(false)
public final class WingsGameTests {
    @GameTest(template = "empty", batch = "ppe_wings")
    public static void constructsAndWearsLegacyWings(GameTestHelper h) {
        var spot = new BlockPos(1, 1, 1);
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(spot.above()));
        player.setGameMode(GameType.SURVIVAL);
        try {
            var inventory = player.getInventory();
            inventory.setItem(0, new ItemStack(Items.BONE, 16));
            inventory.setItem(1, new ItemStack(Items.LEATHER, 4));
            inventory.setItem(2, new ItemStack(Items.FEATHER, 24));
            h.setBlock(spot, ModBlocks.ANVIL_IRON.get());
            var anvil = (AnvilBlockEntity) h.getBlockEntity(spot);
            var limp = RefStrings.resourceLocation("armor/wings_limp");
            anvil.setSelectedRecipeId(limp);
            h.assertTrue(!anvil.craft(player, false), "Iron Anvil bypassed the source Steel tier");
            h.setBlock(spot, ModBlocks.ANVIL_STEEL.get());
            anvil = (AnvilBlockEntity) h.getBlockEntity(spot);
            anvil.setSelectedRecipeId(limp);
            inventory.setItem(2, new ItemStack(Items.FEATHER, 23));
            h.assertTrue(!anvil.craft(player, false), "Construction did not count all 24 feathers");
            inventory.setItem(2, new ItemStack(Items.FEATHER, 24));
            h.assertTrue(anvil.craft(player, false) && inventory.countItem(ModItems.WINGS_LIMP.get()) == 1
                    && inventory.countItem(Items.BONE) == 0 && inventory.countItem(Items.LEATHER) == 0
                    && inventory.countItem(Items.FEATHER) == 0, "Limp Wings did not pay all three original construction ingredients");
            var limpWings = new ItemStack(ModItems.WINGS_LIMP.get());
            var tachyon = new ItemStack(ModItems.PARTICLE_TACHYON.get());
            anvil.getItemHandler().setStackInSlot(0, limpWings.copy());
            anvil.getItemHandler().setStackInSlot(1, tachyon.copy());
            h.assertTrue(anvil.getItemHandler().getStackInSlot(2).isEmpty(), "Steel Anvil can forge Murky Wings");
            anvil.getItemHandler().setStackInSlot(0, ItemStack.EMPTY);
            anvil.getItemHandler().setStackInSlot(1, ItemStack.EMPTY);

            var undefined = new ItemStack(ModItems.UNDEFINED.get());
            var murkyAnvil = WatzProgressionGameTests.craft(h, "armor/anvil_murky", List.of(undefined, undefined, undefined,
                    undefined, new ItemStack(ModBlocks.ANVIL_STEEL.get()), undefined, undefined, undefined, undefined));
            h.assertTrue(murkyAnvil.is(ModBlocks.ANVIL_MURKY.get().asItem()), "Original Murky Anvil bill did not match");
            h.setBlock(spot, ModBlocks.ANVIL_MURKY.get());
            anvil = (AnvilBlockEntity) h.getBlockEntity(spot);
            anvil.getItemHandler().setStackInSlot(0, limpWings);
            anvil.getItemHandler().setStackInSlot(1, tachyon);
            var menu = new AnvilMenu(1, inventory, anvil);
            menu.clicked(38, 0, ClickType.PICKUP, player);
            var murky = menu.getCarried();
            h.assertTrue(murky.is(ModItems.WINGS_MURK.get()) && anvil.getItemHandler().getStackInSlot(0).isEmpty()
                    && anvil.getItemHandler().getStackInSlot(1).isEmpty(), "Actual smithing take did not produce wings and consume both inputs");

            player.setItemInHand(InteractionHand.MAIN_HAND, murky.copy());
            murky.getItem().use(h.getLevel(), player, InteractionHand.MAIN_HAND);
            h.assertTrue(WingFlight.hasMurkyWings(player), "Right-click did not equip Murky Wings");
            var table = new ArmorTableMenu(2, inventory, h.absolutePos(spot));
            var center = table.getSlot(ArmorTableMenu.SLOT_ARMOR_IN);
            var slot = table.getSlot(ArmorModificationHelper.plate_only);
            center.set(new ItemStack(Items.IRON_CHESTPLATE));
            h.assertTrue(slot.mayPlace(murky) && !ArmorModificationHelper.isApplicable(new ItemStack(Items.IRON_HELMET), murky),
                    "Wings accepted the wrong armor slot");
            slot.set(murky);
            var chest = ItemStack.of(center.remove(1).save(new CompoundTag()));
            h.assertTrue(chest.is(Items.IRON_CHESTPLATE) && WingsItem.equipped(chest) == ModItems.WINGS_MURK.get(),
                    "Fitted wings did not survive reloading their chestplate");
            player.setItemSlot(EquipmentSlot.CHEST, chest);
            h.assertTrue(MinecraftForge.EVENT_BUS.post(new LivingFallEvent(player, 12, 1)), "Fitted wings did not protect the wearer");
            player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            h.assertTrue(!MinecraftForge.EVENT_BUS.post(new LivingFallEvent(player, 12, 1)), "Carried wings protected an unequipped player");
        } finally {
            player.discard();
        }
        MainRegistry.LOGGER.info("HBM_WINGS_CRAFTING_PASS steelPaid=true murkySmithingPaid=true wear=true fittedReload=true fallProtection=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ppe_wings")
    public static void wingsKeepServerAuthorityAndRespectRelease(GameTestHelper h) {
        var pilot = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 12, 1)));
        pilot.setGameMode(GameType.SURVIVAL);
        pilot.setOnGround(false);
        pilot.setYRot(0);
        pilot.setXRot(0);
        pilot.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.WINGS_LIMP.get()));
        pilot.setShiftKeyDown(true);
        pilot.setDeltaMovement(new Vec3(0, -.9, 0));
        pilot.fallDistance = 9;
        WingFlight.tick(pilot);
        h.assertTrue(near(pilot.getDeltaMovement().y, -.32) && near(pilot.getDeltaMovement().z, .08)
                && pilot.fallDistance == 0, "Limp Wings did not cap descent then apply the original Sneak glide");
        pilot.setShiftKeyDown(false);
        pilot.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.WINGS_MURK.get()));
        var thrust = new WingInputPacket(true, true, 1, 0);
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            thrust.write(buffer);
            h.assertTrue(thrust.equals(WingInputPacket.decode(buffer)) && !buffer.isReadable(), "Wing packet changed intent");
        } finally { buffer.release(); }
        for (int i = 0; i < 16; i++) {
            int step = i;
            h.runAfterDelay(i + 1, () -> {
                pilot.setDeltaMovement(Vec3.ZERO);
                if (step == 0) {
                    WingFlight.acceptInput(pilot, true, true, 1, 0);
                    WingFlight.tick(pilot);
                    h.assertTrue(near(pilot.getDeltaMovement().y, .2) && near(pilot.getDeltaMovement().z, .0875),
                            "Murky Wings did not give original Jump climb and non-sprint forward acceleration");
                    var initial = pilot.getDeltaMovement();
                    WingFlight.tick(pilot);
                    h.assertTrue(initial.equals(pilot.getDeltaMovement()), "Extra callback applied extra wing thrust");
                } else if (step == 1) {
                    pilot.setShiftKeyDown(true);
                    pilot.setDeltaMovement(new Vec3(0, -.3, 0));
                    WingFlight.tick(pilot);
                    h.assertTrue(near(pilot.getDeltaMovement().y, -.1), "Sneak plus Jump did not brake the vertical descent");
                    pilot.setShiftKeyDown(false);
                } else if (step == 12) {
                    WingFlight.tick(pilot);
                    h.assertTrue(pilot.getDeltaMovement().equals(Vec3.ZERO), "Expired input still gives thrust");
                } else if (step == 13) {
                    WingFlight.acceptInput(pilot, true, true, 2, 0);
                    WingFlight.tick(pilot);
                    h.assertTrue(pilot.getDeltaMovement().equals(Vec3.ZERO), "Malformed steering axis produced thrust");
                } else if (step == 14) {
                    WingFlight.acceptInput(pilot, true, true, 1, 0);
                    WingFlight.acceptInput(pilot, false, false, 0, 0);
                    WingFlight.tick(pilot);
                    h.assertTrue(pilot.getDeltaMovement().equals(Vec3.ZERO), "Disabled wings still accelerated the player");
                } else if (step == 15) {
                    pilot.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                    WingFlight.acceptInput(pilot, true, true, 1, 0);
                    WingFlight.tick(pilot);
                    h.assertTrue(pilot.getDeltaMovement().equals(Vec3.ZERO), "Unauthorised wearer received thrust");
                    pilot.discard();
                    MainRegistry.LOGGER.info("HBM_WINGS_FLIGHT_PASS glide=true hover=true climb=true directional=true expiry=true malformedRejected=true");
                    h.succeed();
                }
            });
        }
    }

    private static boolean near(double a, double b) { return Math.abs(a - b) < .0001; }
}
