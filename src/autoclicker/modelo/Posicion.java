package autoclicker.modelo;

/**
 * Un punto de la pantalla, en el mismo sistema de coordenadas que usan
 * MouseInfo y Robot (con varios monitores puede tener valores negativos).
 *
 * @param x coordenada horizontal en píxeles
 * @param y coordenada vertical en píxeles
 */
public record Posicion(int x, int y) {

    @Override
    public String toString() {
        return "X: " + x + ", Y: " + y;
    }
}
