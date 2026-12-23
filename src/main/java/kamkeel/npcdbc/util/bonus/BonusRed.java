package kamkeel.npcdbc.util.bonus;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads the bonus list DBC keeps per attribute ({@code id;*1.5|id;+20.0}) and shortens it for the network.
 * DBC sends the bonuses of every player in one text split by {@code : = | ;}, so an id with one of those
 * characters broke the whole list on the client. The reduced list carries no ids. No Minecraft code here.
 */
public final class BonusRed {

    /** Id of the entries of a reduced list. */
    public static final String TOTAL = "Total";
    /** What DBC writes for an attribute without bonuses. */
    public static final String VACIO = "n";
    /** Most bytes {@code ByteBufUtils.writeUTF8String} accepts. */
    public static final int MAX_BYTES = 16383;

    private BonusRed() {}

    /** Value of a {@code nbt_name} bonus. */
    public interface Nbt {
        double valor(String nombre);
    }

    public static final class Entrada {
        public final String id;
        public final char op;
        public final double valor;

        public Entrada(String id, char op, double valor) {
            this.id = id;
            this.op = op;
            this.valor = valor;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Entrada)) return false;
            Entrada e = (Entrada) o;
            return id.equals(e.id) && op == e.op && Double.compare(valor, e.valor) == 0;
        }

        @Override
        public int hashCode() {
            return id.hashCode() * 31 + op;
        }

        @Override
        public String toString() {
            return id + ";" + op + valor;
        }
    }

    public static boolean usaNbt(String lista) {
        return lista != null && (lista.contains("nbt_") || lista.contains("NBT_"));
    }

    /** Entries in order. Unreadable ones are skipped, as DBC does. */
    public static List<Entrada> leer(String lista, Nbt nbt) {
        List<Entrada> r = new ArrayList<>();
        if (lista == null || lista.isEmpty() || lista.equals(VACIO)) return r;
        for (String parte : lista.split("\\|")) {
            // DBC takes what follows the first ';'
            String[] campos = parte.split(";");
            if (campos.length < 2 || campos[1].length() < 2) continue;
            char op = campos[1].charAt(0);
            if ("+-*/%".indexOf(op) < 0) continue;
            String numero = campos[1].substring(1);
            double valor;
            if (usaNbt(numero)) {
                if (nbt == null || numero.length() <= 4) continue;
                valor = nbt.valor(numero.substring(4));
            } else {
                try {
                    valor = Double.parseDouble(numero);
                } catch (NumberFormatException e) {
                    continue;
                }
            }
            r.add(new Entrada(campos[0], op, valor));
        }
        return r;
    }

    public static double aplicar(List<Entrada> lista, double x) {
        for (Entrada e : lista) x = operar(e.op, x, e.valor);
        return x;
    }

    /** Same effect with as few entries as possible: one product and one sum, plus every {@code %} apart. */
    public static List<Entrada> reducir(List<Entrada> lista) {
        List<Entrada> r = new ArrayList<>();
        double a = 1, b = 0;
        for (Entrada e : lista) {
            boolean lineal = e.op != '%';
            double a2 = e.op == '*' || e.op == '/' ? operar(e.op, a, e.valor) : a;
            double b2 = lineal ? operar(e.op, b, e.valor) : b;
            if (lineal && finito(a2) && finito(b2)) {
                a = a2;
                b = b2;
                continue;
            }
            volcar(r, a, b);
            a = 1;
            b = 0;
            r.add(new Entrada(TOTAL, e.op, e.valor));
        }
        volcar(r, a, b);
        return r;
    }

    public static String escribir(List<Entrada> lista) {
        if (lista.isEmpty()) return VACIO;
        StringBuilder sb = new StringBuilder();
        for (Entrada e : lista) {
            if (sb.length() > 0) sb.append('|');
            sb.append(e);
        }
        return sb.toString();
    }

    /** DBC splits the stored list by these two: an id with them, or empty, corrupts it. */
    public static boolean idValido(String id) {
        return id != null && !id.trim().isEmpty() && id.indexOf(';') < 0 && id.indexOf('|') < 0;
    }

    /** Operation and amount as {@code /jrmcabonus} takes them: {@code *1.5}, {@code +nbt_name}. */
    public static boolean valorValido(String valor) {
        return valor != null && valor.length() > 1 && valor.indexOf(';') < 0 && valor.indexOf('|') < 0;
    }

    private static void volcar(List<Entrada> r, double a, double b) {
        if (a != 1) r.add(new Entrada(TOTAL, '*', a));
        if (b != 0) r.add(new Entrada(TOTAL, '+', b));
    }

    private static boolean finito(double d) {
        return !Double.isNaN(d) && !Double.isInfinite(d);
    }

    private static double operar(char op, double x, double v) {
        switch (op) {
            case '+': return x + v;
            case '-': return x - v;
            case '*': return x * v;
            case '/': return x / v;
            case '%': return x % v;
            default: return x;
        }
    }
}
