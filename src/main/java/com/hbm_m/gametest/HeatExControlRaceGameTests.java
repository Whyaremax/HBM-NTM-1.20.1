package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.inventory.menu.HeatExMenu;
import com.hbm_m.network.HeatExControlPacket;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraftforge.common.util.FakePlayerFactory;
import com.mojang.authlib.GameProfile;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Each GUI field is a distinct server transaction; stale container data cannot restore its sibling. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class HeatExControlRaceGameTests {
    @GameTest(template="pwr_vessel",batch="pwr_heatex")
    public static void consecutiveAmountAndDelayControlsPreserveBothFieldsDespiteLaggedMenuDataAndDiskReload(GameTestHelper h){
        var at=new BlockPos(5,1,5);h.setBlock(at,ModBlocks.HEATEX.get());var be=(HeatExBlockEntity)h.getBlockEntity(at);var player=FakePlayerFactory.get(h.getLevel(),new GameProfile(UUID.fromString("2c023f60-58ac-4057-8bd6-b68c4ef2f83c"),"[hbm-heat-edit]"));var oldMenu=player.containerMenu;var oldPosition=player.position();
        try{
            player.setPos(be.getBlockPos().getX()+.5,be.getBlockPos().getY(),be.getBlockPos().getZ()-3);
            // Intentionally keep the menu's last advertised values at defaults
            // while both independent client edits arrive in the same tick.
            var delayed=new SimpleContainerData(HeatExBlockEntity.DATA_COUNT);delayed.set(4,24000);delayed.set(6,1);player.containerMenu=new HeatExMenu(1750,player.getInventory(),be,delayed);
            h.assertTrue(HeatExControlPacket.apply(player,be.getBlockPos(),HeatExMenu.AMOUNT_SETTING,23456)&&HeatExControlPacket.apply(player,be.getBlockPos(),HeatExMenu.DELAY_SETTING,7)&&be.getAmountToCool()==23456&&be.getTickDelay()==7,"Independent high-integer GUI edits overwrote a sibling from lagged initial data");
            h.assertTrue(HeatExControlPacket.apply(player,be.getBlockPos(),HeatExMenu.DELAY_SETTING,11)&&HeatExControlPacket.apply(player,be.getBlockPos(),HeatExMenu.AMOUNT_SETTING,16384)&&be.getAmountToCool()==16384&&be.getTickDelay()==11,"Reversed GUI edit order lost the earlier server-accepted field");
            var saved=be.saveWithoutMetadata();var restored=new HeatExBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());restored.load(saved);h.assertTrue(restored.getAmountToCool()==16384&&restored.getTickDelay()==11,"Accepted paired GUI settings were only visual and did not persist");
            var before=be.saveWithoutMetadata();h.assertTrue(!HeatExControlPacket.apply(player,be.getBlockPos(),HeatExMenu.AMOUNT_SETTING,24001)&&!HeatExControlPacket.apply(player,be.getBlockPos(),HeatExMenu.DELAY_SETTING,1201)&&before.equals(be.saveWithoutMetadata()),"Invalid UI edit changed its otherwise valid sibling state");h.succeed();
        }finally{player.containerMenu=oldMenu;player.setPos(oldPosition.x,oldPosition.y,oldPosition.z);}
    }

    @GameTest(template="pwr_vessel",batch="pwr_heatex")
    public static void realLateOldClosePacketCannotDestroyNewMenuAfterServerObservedCloseBarrier(GameTestHelper h){
        var at=new BlockPos(5,1,5);h.setBlock(at,ModBlocks.HEATEX.get());var be=(HeatExBlockEntity)h.getBlockEntity(at);var player=CompatibilityGameTests.makeHeadlessPlayer(h,be.getBlockPos().north(3));
        try{
            var oldMenu=new HeatExMenu(1751,player.getInventory(),be,be.getMenuData());var nextMenu=new HeatExMenu(1752,player.getInventory(),be,be.getMenuData());player.containerMenu=oldMenu;
            // Deterministically reproduce the actual old harness order: open
            // the next menu first, then deliver the old client's close packet.
            player.containerMenu=nextMenu;player.connection.handleContainerClose(new ServerboundContainerClosePacket(oldMenu.containerId));
            h.assertTrue(player.containerMenu==player.inventoryMenu&&!HeatExControlPacket.apply(player,be.getBlockPos(),HeatExMenu.AMOUNT_SETTING,23456),"Vanilla late-close reproduction did not revoke the prematurely opened menu");
            player.containerMenu=oldMenu;boolean[] opened={false};h.assertTrue(!ServerMenuTransition.openAfterClientClose(player,()->{opened[0]=true;player.containerMenu=nextMenu;})&&!opened[0]&&player.containerMenu==oldMenu,"Close barrier opened a new GUI before old close packet arrived");
            player.connection.handleContainerClose(new ServerboundContainerClosePacket(oldMenu.containerId));h.assertTrue(ServerMenuTransition.openAfterClientClose(player,()->{opened[0]=true;player.containerMenu=nextMenu;})&&opened[0]&&player.containerMenu==nextMenu,"Acknowledged real client close did not release the next menu");
            h.assertTrue(HeatExControlPacket.apply(player,be.getBlockPos(),HeatExMenu.AMOUNT_SETTING,23456)&&HeatExControlPacket.apply(player,be.getBlockPos(),HeatExMenu.DELAY_SETTING,7)&&be.getAmountToCool()==23456&&be.getTickDelay()==7,"Correctly sequenced real menu could not accept both source settings");h.succeed();
        }finally{player.containerMenu=player.inventoryMenu;h.getLevel().removePlayerImmediately(player,net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);}
    }
}
