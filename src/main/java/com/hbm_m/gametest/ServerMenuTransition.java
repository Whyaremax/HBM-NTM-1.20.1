package com.hbm_m.gametest;

import net.minecraft.server.level.ServerPlayer;

/** Test-harness ordering barrier, not an alternative machine-authority path. */
final class ServerMenuTransition {
    private ServerMenuTransition(){}
    static boolean openAfterClientClose(ServerPlayer player,Runnable open){
        // Vanilla1.20.1 ignores the ID on ServerboundContainerClosePacket.
        // A late close for the previous GUI can otherwise close a newly opened
        // server menu while that new GUI remains visible on the client.
        if(player.containerMenu!=player.inventoryMenu)return false;
        open.run();return true;
    }
}
