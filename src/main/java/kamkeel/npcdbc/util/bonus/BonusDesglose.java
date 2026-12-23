package kamkeel.npcdbc.util.bonus;

import io.netty.buffer.ByteBuf;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Bonuses of one player by source, for the stat sheet. Every field travels apart: ids may hold any character. */
public final class BonusDesglose {

    public static final int ATRIBUTOS = 6;
    static final int MAX_ENTRADAS = 100;
    static final int MAX_ID = 100;

    private BonusDesglose() {}

    public static void escribir(ByteBuf out, List<List<BonusRed.Entrada>> desglose) {
        for (int i = 0; i < ATRIBUTOS; i++) {
            List<BonusRed.Entrada> lista = desglose.get(i);
            int n = Math.min(lista.size(), MAX_ENTRADAS);
            out.writeByte(n);
            for (int j = 0; j < n; j++) {
                BonusRed.Entrada e = lista.get(j);
                String id = e.id.length() > MAX_ID ? e.id.substring(0, MAX_ID) : e.id;
                byte[] texto = id.getBytes(StandardCharsets.UTF_8);
                out.writeShort(texto.length);
                out.writeBytes(texto);
                out.writeByte(e.op);
                out.writeDouble(e.valor);
            }
        }
    }

    public static List<List<BonusRed.Entrada>> leer(ByteBuf in) {
        List<List<BonusRed.Entrada>> r = new ArrayList<>(ATRIBUTOS);
        for (int i = 0; i < ATRIBUTOS; i++) {
            int n = in.readUnsignedByte();
            List<BonusRed.Entrada> lista = new ArrayList<>(n);
            for (int j = 0; j < n; j++) {
                byte[] texto = new byte[in.readUnsignedShort()];
                in.readBytes(texto);
                lista.add(new BonusRed.Entrada(new String(texto, StandardCharsets.UTF_8), (char) in.readByte(), in.readDouble()));
            }
            r.add(lista);
        }
        return r;
    }
}
