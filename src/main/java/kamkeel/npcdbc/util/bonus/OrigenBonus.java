package kamkeel.npcdbc.util.bonus;

import java.util.Arrays;
import java.util.List;

/** Lang key for the source of a bonus, from the ids the DBR plugins and mods write. */
public final class OrigenBonus {

    public static final String PREFIJO = "npcdbc.bonus.";
    private static final List<String> RANURAS = Arrays.asList("mano", "casco", "pechera", "pantalon", "botas", "extra");

    private OrigenBonus() {}

    /** Null when the source is unknown: the id is shown as it is. */
    public static String clave(String id) {
        String origen = origen(id);
        return origen == null ? null : PREFIJO + origen;
    }

    private static String origen(String id) {
        if (id.startsWith("dbritems@")) {
            int fin = id.indexOf(':');
            String ranura = fin < 0 ? "" : id.substring("dbritems@".length(), fin);
            return RANURAS.contains(ranura) ? ranura : null;
        }
        if (id.startsWith("dbritems:")) return "totem";
        if (id.startsWith("equipo:") || id.equals("DbrGranRegente")) return "equipo";
        if (id.matches("(DbrPet|Mascota)\\d*E?")) return "mascota";
        switch (id) {
            case "DbrSyn": return "sincronizacion";
            case "Rebirth": return "rebirth";
            case "DbrTalentos": return "talentos";
            case "LunasEventos": return "luna";
            default: return null;
        }
    }
}
