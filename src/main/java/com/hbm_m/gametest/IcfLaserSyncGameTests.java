package com.hbm_m.gametest;

import com.hbm_m.blockentity.machines.icf.IcfLaserPartBlockEntity;
import com.hbm_m.blockentity.machines.icf.MachineIcfControllerBlockEntity;
import com.hbm_m.block.machines.icf.IcfLaserComponentBlock.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class IcfLaserSyncGameTests {
    @GameTest(template="fusion_facility",batch="icf_laser_sync")
    public static void pausedAndUnpoweredEpochFencesDirtyTheirOwnChunksWithoutChangingClientPayload(GameTestHelper h){
        int index=0;
        for(boolean paused:new boolean[]{true,false}){
            var core=h.absolutePos(new BlockPos(16+index*24,2,16+index*24));index++;
            var owner=IcfLaserFixtures.build(h.getLevel(),core,Direction.SOUTH);owner.setRecoveryPaused(paused);
            // Flush only the prior assembly's network dirty flag. No clock or
            // stored HE is injected; both fresh facilities genuinely have0HE.
            for(int tick=0;tick<5;tick++)MachineIcfControllerBlockEntity.tick(h.getLevel(),core,owner.getBlockState(),owner);
            var display=owner.getUpdateTag();var chunk=h.getLevel().getChunkAt(core);long epoch=h.getLevel().getGameTime();
            try{
                chunk.setUnsaved(false);owner.fireIcfLaser(epoch);
                h.assertTrue(chunk.isUnsaved()&&owner.getLastIcfTick()==epoch&&owner.saveWithoutMetadata().getLong("lastEpoch")==epoch,"Idle epoch fence was changed in memory without making its own chunk saveable: paused="+paused);
                h.assertTrue(display.equals(owner.getUpdateTag())&&owner.getEnergyStored()==0&&owner.getBeamPower()==0&&owner.getLaserLength()==0,"Persisting an idle epoch dirtied visible payload or fabricated laser energy");
            }finally{chunk.setUnsaved(true);}
        }h.succeed();
    }
    @GameTest(template="fusion_facility",batch="icf_laser_sync")
    public static void initialChunkAndOrdinaryPacketsCarryRealPhysicalPortOwnershipWithoutAnIndependentEnergyBank(GameTestHelper h){
        var core=h.absolutePos(new BlockPos(24,2,24));var owner=IcfLaserFixtures.build(h.getLevel(),core,Direction.SOUTH);
        var pos=IcfLaserFixtures.port(owner);var part=(IcfLaserPartBlockEntity)h.getLevel().getBlockEntity(pos);
        var initial=part.getUpdateTag();h.assertTrue(initial.getLong("controller")==core.asLong()&&initial.getString("original").equals("PORT")&&initial.getInt("icfLaserPartVersion")==1&&!initial.contains("energy"),"Initial chunk tag lost port owner/sourcekind or created another charged store");
        var clientPart=new IcfLaserPartBlockEntity(pos,part.getBlockState());clientPart.handleUpdateTag(initial);
        h.assertTrue(core.equals(clientPart.getControllerPos())&&clientPart.originalKind()==Kind.PORT,"Client physical-port ownership was not reconstructed from the real chunk tag");
        var packet=(ClientboundBlockEntityDataPacket)part.getUpdatePacket();h.assertTrue(packet!=null,"Changed physical port has no ordinary update packet");var packetTag=com.hbm_m.platform.PlatformHooks.getItemTag(packet);
        h.assertTrue(packetTag!=null&&packetTag.getLong("controller")==core.asLong()&&packetTag.getString("original").equals("PORT"),"Ordinary block update stripped physical port ownership");
        h.assertTrue(part.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(7000000,false)==7000000,"Real port rejected live finite display payment");
        var display=owner.getUpdateTag();var clientOwner=new MachineIcfControllerBlockEntity(core,owner.getBlockState());clientOwner.handleUpdateTag(display);
        h.assertTrue(clientOwner.getUpdateTag().getLong("energy")==7000000&&display.getLong("capacity")==15000000&&clientOwner.isAssembled()&&!display.contains("members")&&!display.contains("lastEpoch"),"Client display needed the entire topology or lost authoritative stored power");
        h.assertTrue(owner.getEnergyStored()==7000000,"Creating/sending display tags changed real server energy");h.succeed();
    }
}

