package dev.luacomp.network;

import dev.luacomp.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> jogador: "olhe pela câmera" nesta posição e rotação. */
public record CameraViewPacket(double x, double y, double z, float yaw, float pitch, String name) {

    public static void encode(CameraViewPacket p, FriendlyByteBuf buf) {
        buf.writeDouble(p.x);
        buf.writeDouble(p.y);
        buf.writeDouble(p.z);
        buf.writeFloat(p.yaw);
        buf.writeFloat(p.pitch);
        buf.writeUtf(p.name, 64);
    }

    public static CameraViewPacket decode(FriendlyByteBuf buf) {
        return new CameraViewPacket(buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(), buf.readFloat(), buf.readUtf(64));
    }

    public static void handle(CameraViewPacket p, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleCamera(p)));
        ctx.setPacketHandled(true);
    }
}
