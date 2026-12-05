package interfaz;

public record OpcionFiltro(String id, String etiqueta) {
    @Override
    public String toString() {
        return etiqueta;
    }
}