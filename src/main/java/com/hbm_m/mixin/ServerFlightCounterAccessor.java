package com.hbm_m.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerFlightCounterAccessor {
    @Accessor("clientIsFloating") void hbm_m$setClientIsFloating(boolean value);
    @Accessor("aboveGroundTickCount") void hbm_m$setAboveGroundTickCount(int value);
}
