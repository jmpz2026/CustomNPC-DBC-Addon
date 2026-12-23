package kamkeel.npcdbc.client;

import JinRyuu.JRMCore.JRMCoreConfig;
import JinRyuu.JRMCore.JRMCoreH;
import kamkeel.npcdbc.util.bonus.BonusRed;
import kamkeel.npcdbc.util.bonus.OrigenBonus;
import net.minecraft.util.StatCollector;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Attribute bonuses in the stat sheet: the total DBC uses, then where each part comes from, in order. */
public final class BonusTooltip {

    private BonusTooltip() {}

    public static String describir(int atributo) {
        if (!JRMCoreConfig.JRMCABonusOn) return "";
        List<BonusRed.Entrada> total = BonusRed.leer(JRMCoreH.getBonusAttributes(atributo), null);
        List<List<BonusRed.Entrada>> todo = ClientCache.bonusDesglose;
        List<BonusRed.Entrada> partes = todo == null || atributo >= todo.size()
            ? Collections.<BonusRed.Entrada>emptyList() : todo.get(atributo);
        if (total.isEmpty() && partes.isEmpty()) return "";

        StringBuilder sb = new StringBuilder("\n§8").append(tr("titulo")).append(':');
        if (total.isEmpty()) sb.append(" x1");
        for (BonusRed.Entrada e : total) sb.append(' ').append(operacion(e));
        String anterior = null;
        for (BonusRed.Entrada e : partes) {
            String clave = OrigenBonus.clave(e.id);
            String nombre = clave == null ? e.id : StatCollector.translateToLocal(clave);
            // Consecutive parts of the same source share a line
            if (!nombre.equals(anterior)) sb.append("\n§8> ").append(nombre).append(':');
            sb.append(' ').append(operacion(e));
            anterior = nombre;
        }
        return sb.append("§8").toString();
    }

    private static String operacion(BonusRed.Entrada e) {
        DecimalFormat f = new DecimalFormat("#,##0.###", DecimalFormatSymbols.getInstance(Locale.US));
        char op = e.op;
        double v = e.valor;
        if ((op == '+' || op == '-') && v < 0) {
            op = op == '+' ? '-' : '+';
            v = -v;
        }
        boolean baja = op == '-' || op == '%' || op == '*' && v < 1 || op == '/' && v > 1;
        return (baja ? "§4" : "§2") + (op == '*' ? 'x' : op) + f.format(v);
    }

    private static String tr(String clave) {
        return StatCollector.translateToLocal(OrigenBonus.PREFIJO + clave);
    }
}
