package kamkeel.npcdbc.util.bonus;

import JinRyuu.JRMCore.ComJrmcaBonus;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.network.packets.get.BonusDesglosePacket;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Server side of the bonus transport. Server thread only. */
public final class BonusServidor {

    /** By entity, so a new login or a respawn sends the list again. */
    private static final Map<EntityPlayerMP, Estado> ESTADOS = new WeakHashMap<>();

    private BonusServidor() {}

    private static final class Estado {
        String[] crudo;
        boolean usaNbt;
        List<List<BonusRed.Entrada>> desglose;
        String red;
    }

    /** Text of the player for data 31. Also sends the player their own breakdown when it changes. */
    public static String datos(EntityPlayerMP player, NBTTagCompound nbt) {
        String[] crudo = new String[BonusDesglose.ATRIBUTOS];
        boolean usaNbt = false;
        for (int i = 0; i < crudo.length; i++) {
            crudo[i] = nbt.getString("jrmcAttrBonus" + ComJrmcaBonus.ATTRIBUTES_SHORT[i]);
            usaNbt |= BonusRed.usaNbt(crudo[i]);
        }
        Estado estado = ESTADOS.get(player);
        if (estado != null && !usaNbt && !estado.usaNbt && Arrays.equals(crudo, estado.crudo)) return estado.red;

        List<List<BonusRed.Entrada>> desglose = new ArrayList<>(crudo.length);
        StringBuilder red = new StringBuilder();
        for (String lista : crudo) {
            List<BonusRed.Entrada> entradas = BonusRed.leer(lista, nbt::getDouble);
            desglose.add(entradas);
            red.append(BonusRed.escribir(BonusRed.reducir(entradas))).append('=');
        }
        boolean cambio = estado == null || !desglose.equals(estado.desglose);
        if (estado == null) ESTADOS.put(player, estado = new Estado());
        estado.crudo = crudo;
        estado.usaNbt = usaNbt;
        estado.desglose = desglose;
        estado.red = red.toString();
        if (cambio) DBCPacketHandler.Instance.sendToPlayer(new BonusDesglosePacket(desglose), player);
        return estado.red;
    }
}
