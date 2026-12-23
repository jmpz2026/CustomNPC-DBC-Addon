package kamkeel.npcdbc.network.packets.get;

import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import kamkeel.npcdbc.client.ClientCache;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.network.LargeAbstractPacket;
import kamkeel.npcdbc.network.PacketChannel;
import kamkeel.npcdbc.network.packets.EnumPacketGet;
import kamkeel.npcdbc.util.bonus.BonusDesglose;
import kamkeel.npcdbc.util.bonus.BonusRed;
import net.minecraft.entity.player.EntityPlayer;
import noppes.npcs.CustomNpcs;

import java.util.List;

/** Server to client: the player's own attribute bonuses by source. Only the stat sheet reads it. */
public final class BonusDesglosePacket extends LargeAbstractPacket {
    public static final String packetName = "NPC|BonusDesglose";

    private List<List<BonusRed.Entrada>> desglose;

    public BonusDesglosePacket() {
    }

    public BonusDesglosePacket(List<List<BonusRed.Entrada>> desglose) {
        this.desglose = desglose;
    }

    @Override
    public Enum getType() {
        return EnumPacketGet.BonusDesglose;
    }

    @Override
    public PacketChannel getChannel() {
        return DBCPacketHandler.GET_PACKETS;
    }

    @Override
    protected byte[] getData() {
        ByteBuf buffer = Unpooled.buffer();
        BonusDesglose.escribir(buffer, desglose);
        byte[] bytes = new byte[buffer.readableBytes()];
        buffer.readBytes(bytes);
        return bytes;
    }

    @Override
    protected void handleCompleteData(ByteBuf data, EntityPlayer player) {
        if (CustomNpcs.side() != Side.CLIENT)
            return;
        ClientCache.bonusDesglose = BonusDesglose.leer(data);
    }
}
