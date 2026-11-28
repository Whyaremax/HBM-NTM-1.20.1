package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.fusion.MachineFusionKlystronBlock;
import com.hbm_m.blockentity.machines.fusion.MachineFusionTorusBlockEntity;
import com.hbm_m.blockentity.machines.fusion.MachineFusionKlystronBlockEntity;
import com.hbm_m.inventory.menu.FusionTorusMenu;
import com.hbm_m.inventory.menu.FusionKlystronMenu;
import com.hbm_m.network.FusionControlC2SPacket;
import com.mojang.authlib.GameProfile;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Direct packet handlers under actual FakePlayer/menu authorization, not direct BE setter acceptance. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class FusionControlGameTests {
    private static final int RECIPE=FusionControlC2SPacket.RECIPE,TORUS_RECOVERY=FusionControlC2SPacket.TORUS_RECOVERY,TARGET=FusionControlC2SPacket.KLYSTRON_TARGET,KLY_RECOVERY=FusionControlC2SPacket.KLYSTRON_RECOVERY;
    private static void player(GameTestHelper h,String caseName,Consumer<FakePlayer> action){
        var id=UUID.nameUUIDFromBytes(("hbm-fusion-controls-"+caseName).getBytes(StandardCharsets.UTF_8));var player=FakePlayerFactory.get(h.getLevel(),new GameProfile(id,"[hbm-fus-ctrl]"));var previousLevel=player.serverLevel();var previousPosition=player.position();var previousMode=player.gameMode.getGameModeForPlayer();var previousMenu=player.containerMenu;
        try{player.setServerLevel(h.getLevel());player.setGameMode(GameType.SURVIVAL);player.containerMenu=player.inventoryMenu;action.accept(player);}
        finally{player.containerMenu=previousMenu;player.setServerLevel(previousLevel);player.setGameMode(previousMode);player.setPos(previousPosition.x,previousPosition.y,previousPosition.z);}
    }
    private static void at(FakePlayer player,BlockPos pos,double offset){player.setPos(pos.getX()+.5+offset,pos.getY()+.5,pos.getZ()+.5);}
    private static boolean apply(FakePlayer player,BlockPos pos,int action,long value,ResourceLocation recipe){return FusionControlC2SPacket.apply(player,pos,action,value,recipe);}

    @GameTest(template="fusion_facility",batch="fusion_controls")
    public static void actualNearbyTorusMenuAcceptsSourcePhaseAndPauseButRejectsWrongPositionPhaseAndValues(GameTestHelper h){
        var torus=FusionFacilityGameTests.buildTorus(h,FusionFacilityGameTests.CORE);var pos=torus.getBlockPos();player(h,"torus",player->{
            at(player,pos,15);h.assertTrue(!apply(player,pos,RECIPE,0,FusionFacilityGameTests.phase("do")),"Torus control accepted an inventory-only player without its menu");player.containerMenu=new FusionTorusMenu(1701,player.getInventory(),torus);
            h.assertTrue(apply(player,pos,RECIPE,0,FusionFacilityGameTests.phase("do"))&&torus.getSelectedRecipeId().equals(FusionFacilityGameTests.phase("do")),"Legitimate source torus phase selection15blocks away was rejected");h.assertTrue(apply(player,pos,TORUS_RECOVERY,1,null)&&torus.isRecoveryPaused()&&apply(player,pos,TORUS_RECOVERY,0,null)&&!torus.isRecoveryPaused(),"Matching nearby torus menu cannot pause/resume explicitly");
            var before=torus.saveWithoutMetadata();for(long value:new long[]{-1,2,Long.MIN_VALUE,Long.MAX_VALUE})h.assertTrue(!apply(player,pos,TORUS_RECOVERY,value,null),"Malformed torus pause value was interpreted as true/false");
            h.assertTrue(!apply(player,pos.east(),RECIPE,0,FusionFacilityGameTests.phase("dd"))&&!apply(player,pos,RECIPE,0,ResourceLocation.fromNamespaceAndPath("hbm_m","fusion/not_a_source_phase"))&&!apply(player,pos,TARGET,250000,null)&&!apply(player,pos,255,0,null)&&before.equals(torus.saveWithoutMetadata()),"Wrong position/action/unknown recipe mutated authenticated torus state");
            h.assertTrue(apply(player,pos,RECIPE,0,null)&&torus.getSelectedRecipeId()==null,"Explicit permitted recipe clearing was lost");h.succeed();
        });
    }

    @GameTest(template="fusion_facility",batch="fusion_controls")
    public static void actualNearbyKlystronMenuBoundsIgnitionTargetAndPauseAndCannotOperateThroughOtherMenus(GameTestHelper h){
        var kly=FusionFacilityGameTests.buildKlystron(h,FusionFacilityGameTests.KLY,Direction.NORTH);var torus=FusionFacilityGameTests.buildTorus(h,FusionFacilityGameTests.CORE);var pos=kly.getBlockPos();player(h,"klystron",player->{
            at(player,pos,3);h.assertTrue(!apply(player,pos,TARGET,250000,null),"Ignition target accepted without its live source menu");player.containerMenu=new FusionKlystronMenu(1702,player.getInventory(),kly);
            h.assertTrue(apply(player,pos,TARGET,250000,null)&&kly.getOutputTarget()==250000&&apply(player,pos,KLY_RECOVERY,1,null)&&kly.isRecoveryPaused()&&apply(player,pos,KLY_RECOVERY,0,null)&&!kly.isRecoveryPaused(),"Legitimate source ignition target/pause/resume controls failed");
            var before=kly.saveWithoutMetadata();for(long value:new long[]{-1,1000001,Long.MIN_VALUE,Long.MAX_VALUE})h.assertTrue(!apply(player,pos,TARGET,value,null),"Out-of-source-range ignition target was accepted");for(long value:new long[]{-1,2,Long.MAX_VALUE})h.assertTrue(!apply(player,pos,KLY_RECOVERY,value,null),"Malformed ignition pause value was accepted");
            h.assertTrue(!apply(player,pos.east(),TARGET,1,null)&&!apply(player,pos,RECIPE,0,FusionFacilityGameTests.phase("do"))&&before.equals(kly.saveWithoutMetadata()),"Mismatched ignition position/action mutated machine");
            player.containerMenu=new FusionTorusMenu(1703,player.getInventory(),torus);h.assertTrue(!apply(player,pos,TARGET,1,null)&&kly.getOutputTarget()==250000,"A different machine's menu authorized ignition changes");
            player.containerMenu=new FusionKlystronMenu(1704,player.getInventory(),kly);h.assertTrue(apply(player,pos,TARGET,0,null)&&kly.getOutputTarget()==0&&apply(player,pos,TARGET,1000000,null)&&kly.getOutputTarget()==1000000,"Source lower/upper target endpoints were incorrectly rejected");h.succeed();
        });
    }

    @GameTest(template="fusion_facility",batch="fusion_controls")
    public static void distanceDimensionAndSpectatorChangesRevokePreviouslyValidTorusAndIgnitionMenus(GameTestHelper h){
        var torus=FusionFacilityGameTests.buildTorus(h,FusionFacilityGameTests.CORE);var kly=FusionFacilityGameTests.buildKlystron(h,FusionFacilityGameTests.KLY,Direction.NORTH);player(h,"revocation",player->{
            player.containerMenu=new FusionTorusMenu(1710,player.getInventory(),torus);at(player,torus.getBlockPos(),31.9);h.assertTrue(apply(player,torus.getBlockPos(),RECIPE,0,FusionFacilityGameTests.phase("do")),"Actual original32block torus allowance was narrowed");at(player,torus.getBlockPos(),32.1);h.assertTrue(!apply(player,torus.getBlockPos(),TORUS_RECOVERY,1,null)&&!torus.isRecoveryPaused(),"Moved distant player kept torus authorization");
            at(player,torus.getBlockPos(),2);player.setGameMode(GameType.SPECTATOR);h.assertTrue(!apply(player,torus.getBlockPos(),RECIPE,0,FusionFacilityGameTests.phase("dd"))&&!apply(player,torus.getBlockPos(),TORUS_RECOVERY,1,null)&&torus.getSelectedRecipeId().equals(FusionFacilityGameTests.phase("do"))&&!torus.isRecoveryPaused(),"Spectator retained machine recipe/pause authority");player.setGameMode(GameType.SURVIVAL);
            var other=h.getLevel().getServer().getLevel(Level.NETHER);if(other==null)other=h.getLevel().getServer().getLevel(Level.END);if(other!=null){player.setServerLevel(other);h.assertTrue(!apply(player,torus.getBlockPos(),TORUS_RECOVERY,1,null),"Other dimension reused an overworld source menu");player.setServerLevel(h.getLevel());}
            player.containerMenu=new FusionKlystronMenu(1711,player.getInventory(),kly);at(player,kly.getBlockPos(),7.9);h.assertTrue(apply(player,kly.getBlockPos(),TARGET,250000,null),"Valid nearby ignition target rejected");at(player,kly.getBlockPos(),8.1);h.assertTrue(!apply(player,kly.getBlockPos(),TARGET,1,null)&&kly.getOutputTarget()==250000,"Moved player retained distant klystron control");
            at(player,kly.getBlockPos(),2);player.setGameMode(GameType.SPECTATOR);h.assertTrue(!apply(player,kly.getBlockPos(),TARGET,1,null)&&!apply(player,kly.getBlockPos(),KLY_RECOVERY,1,null)&&kly.getOutputTarget()==250000&&!kly.isRecoveryPaused(),"Spectator retained ignition target/pause authority");player.setGameMode(GameType.SURVIVAL);
            if(other!=null){player.setServerLevel(other);h.assertTrue(!apply(player,kly.getBlockPos(),TARGET,1,null),"Other dimension reused an overworld ignition menu");player.setServerLevel(h.getLevel());}h.succeed();
        });
    }

    @GameTest(template="fusion_facility",batch="fusion_controls")
    public static void staleMenusCannotModifyReplacementMachinesAtTheSamePosition(GameTestHelper h){
        var kly=FusionFacilityGameTests.buildKlystron(h,FusionFacilityGameTests.KLY,Direction.NORTH);var pos=kly.getBlockPos();player(h,"stale",player->{
            at(player,pos,2);player.containerMenu=new FusionKlystronMenu(1720,player.getInventory(),kly);h.assertTrue(apply(player,pos,TARGET,250000,null),"Pre-break original source menu was not valid");h.getLevel().setBlock(pos,Blocks.AIR.defaultBlockState(),3);h.getLevel().setBlock(pos,ModBlocks.KLYSTRON.get().defaultBlockState().setValue(MachineFusionKlystronBlock.FACING,Direction.NORTH),3);var replacement=(MachineFusionKlystronBlockEntity)h.getLevel().getBlockEntity(pos);
            h.assertTrue(replacement!=kly&&replacement.isFacilityReady()&&!apply(player,pos,TARGET,1,null)&&!apply(player,pos,KLY_RECOVERY,1,null)&&replacement.getOutputTarget()==0&&!replacement.isRecoveryPaused(),"Stale menu changed a replacement ignition facility at the same coordinate");
            player.containerMenu=new FusionKlystronMenu(1721,player.getInventory(),replacement);h.assertTrue(apply(player,pos,TARGET,1,null)&&replacement.getOutputTarget()==1,"Fresh replacement menu could not regain ordinary authorized control");h.succeed();
        });
    }
}
