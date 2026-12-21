package dev.cubism.client;

import dev.cubism.network.CubeNetworking;

public interface SpaceHandoffReceiver {
   void cubism$receiveBodyTransfer(CubeNetworking.BodyTransferPayload var1);
}
