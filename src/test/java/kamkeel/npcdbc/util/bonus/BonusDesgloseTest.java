package kamkeel.npcdbc.util.bonus;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import kamkeel.npcdbc.util.bonus.BonusRed.Entrada;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BonusDesgloseTest {

    private static List<List<Entrada>> conPrimera(List<Entrada> primera) {
        List<List<Entrada>> r = new ArrayList<>();
        r.add(primera);
        while (r.size() < BonusDesglose.ATRIBUTOS) r.add(Collections.<Entrada>emptyList());
        return r;
    }

    private static List<List<Entrada>> viaje(List<List<Entrada>> d) {
        ByteBuf b = Unpooled.buffer();
        BonusDesglose.escribir(b, d);
        List<List<Entrada>> r = BonusDesglose.leer(b);
        assertEquals(0, b.readableBytes());
        return r;
    }

    @Test
    void losIdsConSeparadoresYAcentosLleganIguales() {
        List<Entrada> l = new ArrayList<>();
        l.add(new Entrada("dbritems@casco:a=b:1", '*', 1.1));
        l.add(new Entrada("ñ;|§ 图腾", '-', 50));
        assertEquals(conPrimera(l), viaje(conPrimera(l)));
    }

    @Test
    void sinBonusLlegaVacio() {
        List<List<Entrada>> vacio = conPrimera(Collections.<Entrada>emptyList());
        assertEquals(vacio, viaje(vacio));
    }

    @Test
    void unaListaLargaSeRecortaSinRomperLasDemas() {
        List<Entrada> larga = new ArrayList<>();
        StringBuilder id = new StringBuilder();
        for (int i = 0; i < 500; i++) id.append('x');
        for (int i = 0; i < 500; i++) larga.add(new Entrada(id.toString(), '+', i));
        List<List<Entrada>> d = conPrimera(larga);
        d.set(5, Collections.singletonList(new Entrada("Rebirth", '*', 2)));
        List<List<Entrada>> r = viaje(d);
        assertEquals(BonusDesglose.MAX_ENTRADAS, r.get(0).size());
        assertEquals(BonusDesglose.MAX_ID, r.get(0).get(0).id.length());
        assertEquals(d.get(5), r.get(5));
    }

    @Test
    void cadaOrigenConocidoTieneSuNombre() {
        String[][] casos = {{"dbritems@casco:equipo.x.4:1", "casco"}, {"dbritems@mano:a:1", "mano"},
            {"dbritems:totem.machitos:pct", "totem"}, {"DbrPet0", "mascota"}, {"DbrPet1E", "mascota"}, {"Mascota", "mascota"},
            {"DbrSyn", "sincronizacion"}, {"Rebirth", "rebirth"}, {"DbrTalentos", "talentos"},
            {"LunasEventos", "luna"}, {"equipo:hab:furia", "equipo"}};
        for (String[] c : casos) assertEquals(OrigenBonus.PREFIJO + c[1], OrigenBonus.clave(c[0]));
        for (String raro : new String[]{"", "Buu", "dbritems@", "dbritems@capa:1"}) assertNull(OrigenBonus.clave(raro));
    }
}
