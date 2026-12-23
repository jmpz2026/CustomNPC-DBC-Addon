package kamkeel.npcdbc.util.bonus;

import kamkeel.npcdbc.util.bonus.BonusRed.Entrada;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class BonusRedTest {

    /** Shape of a full list on the live server, with the ids that broke the client. */
    private static final String EQUIPADO = "Rebirth;*1.5|DbrPet0;*1.2|DbrPet0E;*1.05|DbrSyn;*1.1|DbrTalentos;*1.0800"
        + "|dbritems:totem.machitos;+20000.0|dbritems:totem.machitos:pct;*1.05|dbritems@casco:equipo.corona_supreme.4:1;*1.1"
        + "|dbritems@casco:equipo.corona_supreme.4:2;+12000.0|dbritems@mano:espada=rara:1;*1.15";

    private static String reducida(String lista) {
        return BonusRed.escribir(BonusRed.reducir(BonusRed.leer(lista, null)));
    }

    private static double conLista(String lista, double x) {
        return BonusRed.aplicar(BonusRed.leer(lista, null), x);
    }

    /** One player's data 31. */
    private static String dato(String lista) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) sb.append(reducida(lista)).append('=');
        return sb.toString();
    }

    /** What DBC does with the data of every player: joins it to send it and splits it in the client. */
    private static String[] viaje(String... datos) {
        StringBuilder sb = new StringBuilder(":");
        for (String d : datos) sb.append(':').append(d);
        return sb.toString().replaceAll("::", "").split(":");
    }

    @Test
    void laListaCompletaDaLoMismoReducida() {
        String red = reducida(EQUIPADO);
        for (int x : new int[]{0, 1, 999, 150_000, 6_482_380}) {
            assertEquals(conLista(EQUIPADO, x), conLista(red, x), 1e-3);
        }
        assertEquals(2, BonusRed.leer(red, null).size());
    }

    @Test
    void elOrdenDeSumasYProductosSeRespeta() {
        assertEquals(220, conLista(reducida("a;+10|b;*2"), 100), 1e-9);
        assertEquals(210, conLista(reducida("a;*2|b;+10"), 100), 1e-9);
        assertEquals(45, conLista(reducida("a;-10|b;/2"), 100), 1e-9);
    }

    @Test
    void elModuloSeConservaEnSuSitio() {
        String lista = "a;*3|b;%7|c;+5";
        for (int x = 0; x < 50; x++) assertEquals(conLista(lista, x), conLista(reducida(lista), x), 1e-9);
    }

    @Test
    void dividirPorCeroNoAcabaEnNaN() {
        assertEquals(conLista("a;+5|b;/0", 10), conLista(reducida("a;+5|b;/0"), 10));
    }

    @Test
    void sinBonusViajaLaMarcaDeDbc() {
        for (String vacia : new String[]{null, "", "n", "|", "a;*1", "a;+0"}) assertEquals("n", reducida(vacia));
    }

    @Test
    void loIlegibleSeSaltaSinFallar() {
        String basura = "solo|;|a;|b;*|c;*x|d;?3|;;|e;*2|f;+1|";
        assertEquals("Total;*2.0|Total;+1.0", reducida(basura));
    }

    @Test
    void losNbtSeResuelvenAntesDeReducir() {
        List<Entrada> l = BonusRed.leer("a;*nbt_poder|b;+3", nombre -> nombre.equals("poder") ? 4 : -1);
        assertEquals(23, BonusRed.aplicar(BonusRed.reducir(l), 5), 1e-9);
    }

    @Test
    void cadaJugadorRecibeLoSuyoConIdsQueLlevanSeparadores() {
        String[] listas = {EQUIPADO, "x:y=z;*2", "n"};
        String[] recibido = viaje(dato(listas[0]), dato(listas[1]), dato(listas[2]));
        assertEquals(3, recibido.length);
        for (int j = 0; j < 3; j++) {
            String[] stats = recibido[j].split("=");
            assertEquals(6, stats.length);
            for (String stat : stats) assertEquals(conLista(listas[j], 50_000), conLista(stat, 50_000), 1e-3);
        }
    }

    /** The bug: DBC sends the ids and the client gets more pieces than players. */
    @Test
    void sinReducirLosDosPuntosCorrenLasPosiciones() {
        assertNotEquals(2, viaje(EQUIPADO + "=n=n=n=n=n=", "n=n=n=n=n=n=").length);
    }

    @Test
    void treintaJugadoresCabenEnUnTexto() {
        String[] datos = new String[30];
        String peor = "a;*" + (1 + 1 / 3.0) + "|b;+" + 123456789.123456789;
        for (int i = 0; i < 30; i++) datos[i] = dato(peor);
        int bytes = 0;
        for (String d : datos) bytes += d.getBytes(StandardCharsets.UTF_8).length + 1;
        assertTrue(bytes < BonusRed.MAX_BYTES, bytes + " bytes");
    }

    @Test
    void cualquierListaDifiereComoMuchoEnUno() {
        Random r = new Random(6130);
        for (int n = 0; n < 20_000; n++) {
            List<Entrada> lista = new ArrayList<>();
            for (int i = r.nextInt(18); i > 0; i--) {
                char op = "+-*/".charAt(r.nextInt(4));
                boolean suma = op == '+' || op == '-';
                lista.add(new Entrada("id:" + i, op, suma ? r.nextInt(100_000) : 0.5 + r.nextInt(250) / 100.0));
            }
            int x = r.nextInt(1_000_000);
            String texto = BonusRed.escribir(lista);
            int completo = (int) conLista(texto, x);
            int corto = (int) conLista(reducida(texto), x);
            assertTrue(Math.abs((long) completo - corto) <= 1, texto + " con " + x + ": " + completo + " y " + corto);
        }
    }

    @Test
    void soloSeRechazanLosIdsQueRompenLaLista() {
        assertTrue(BonusRed.idValido("dbritems@casco:a=b:1"));
        for (String malo : new String[]{null, "", " ", "a;b", "a|b"}) assertFalse(BonusRed.idValido(malo));
        assertTrue(BonusRed.valorValido("*1.5"));
        for (String malo : new String[]{null, "", "*", "*1;2", "*1|x"}) assertFalse(BonusRed.valorValido(malo));
    }
}
