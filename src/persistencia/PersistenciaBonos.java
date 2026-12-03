package persistencia;

import aplicacion.EstadoClub;
import java.math.BigDecimal;
import java.time.LocalDate;
import modelo.torneos.TorneoInterno;
import modelo.ventas.BonoDescuento;
import modelo.ventas.Venta;
import org.json.JSONArray;
import org.json.JSONObject;

final class PersistenciaBonos {

    private static void exigir(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new IllegalArgumentException(mensaje);
        }
    }

    static void salvar(JSONObject raiz, EstadoClub club) {
        JSONArray bonos = new JSONArray();
        for (BonoDescuento bono : club.getBonos().consultarParaPersistencia()) {
            Object ventaJson;
            if (bono.getVentaUso() == null) {
                ventaJson = JSONObject.NULL;
            } else {
                ventaJson = bono.getVentaUso();
            }
            bonos.put(new JSONObject().put("id", bono.getId()).put("titularId", bono.getTitularId())
                    .put("torneoId", bono.getTorneoId()).put("porcentaje", bono.getPorcentaje().toPlainString())
                    .put("fechaEmision", bono.getFechaEmision().toString()).put("ventaUso", ventaJson));
        }
        raiz.put("bonos", bonos);
    }

    /** Se ejecuta después de cargar ventas y torneos, porque cada bono referencia a ambos. */
    static void cargar(JSONObject raiz, EstadoClub club) {
        JSONArray bonos = raiz.getJSONArray("bonos");
        for (int i = 0; i < bonos.length(); i++) {
            JSONObject j = bonos.getJSONObject(i);
            BonoDescuento bono = new BonoDescuento(j.getString("id"), j.getString("titularId"),
                    j.getString("torneoId"), new BigDecimal(j.getString("porcentaje")),
                    LocalDate.parse(j.getString("fechaEmision")));
            TorneoInterno torneo = club.getTorneos().buscar(bono.getTorneoId());
            exigir(club.buscarUsuario(bono.getTitularId()) != null, "Bono sin titular registrado.");
            exigir(torneo != null && torneo.isFinalizado(), "Bono de un torneo inexistente o sin finalizar.");
            if (!j.isNull("ventaUso")) {
                Venta venta = club.getVentas().buscarVenta(j.getString("ventaUso"));
                exigir(venta != null && bono.getId().equals(venta.getBonoId())
                        && venta.getComprador().getId().equals(bono.getTitularId()),
                        "El uso del bono no coincide con la venta.");
                bono.registrarUso(venta.getIdVenta());
            }
            club.getBonos().cargar(bono);
        }
        for (Venta venta : club.getVentas().getVentasRegistradas()) {
            if (venta.getBonoId() != null) {
                BonoDescuento bono = club.getBonos().buscar(venta.getBonoId());
                exigir(bono != null && venta.getIdVenta().equals(bono.getVentaUso()),
                        "Venta con un bono inexistente o usado en otra venta.");
            }
        }
    }
}
