package com.sonriente.network;

import com.sonriente.client.ClientScare;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: mostrar el susto a pantalla completa. */
public class ScarePacket {
    public final int ticks;
    public final boolean death;

    public ScarePacket(int ticks, boolean death) {
        this.ticks = ticks;
        this.death = death;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(ticks);
        buf.writeBoolean(death);
    }

    public static ScarePacket decode(FriendlyByteBuf buf) {
        return new ScarePacket(buf.readInt(), buf.readBoolean());
    }

    public static void handle(ScarePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientScare.start(msg.ticks, msg.death)));
        ctx.get().setPacketHandled(true);
    }
}
