package Modelo;

/**
 * Elemento para un JComboBox: guarda un valor (id o código) y muestra un texto.
 */
public class ItemCombo {

    private final String valor;
    private final String texto;

    public ItemCombo(String valor, String texto) {
        this.valor = valor;
        this.texto = texto;
    }

    public String getValor() {
        return valor;
    }

    public String getTexto() {
        return texto;
    }

    @Override
    public String toString() {
        return texto;   // es lo que se ve en el desplegable
    }
}