package net.solmey.eslium.server;

import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;

public class ServerCommonPacketListenerImplServer {

    public static void disconnect(Component reason) {
        disconnect(new DisconnectionDetails(reason));
    }

    public static void disconnect(DisconnectionDetails details) {
        //this.connection.send(new ClientboundDisconnectPacket(details.reason()), PacketSendListener.thenRun(() -> this.connection.disconnect(details)));
        //this.connection.setReadOnly();
        //this.server.executeBlocking(this.connection::handleDisconnection);
    }
}
