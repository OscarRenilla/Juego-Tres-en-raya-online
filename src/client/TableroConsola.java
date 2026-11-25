package client;

/**
 * Utilidad encargada de representar visualmente el tablero de tres en raya en la consola.
 * Recibe el estado del tablero serializado como una cadena de 9 caracteres (por ejemplo,
 * "X.O..X...") y lo imprime en formato de cuadrícula 3x3 con índices de filas y columnas.
 */
public final class TableroConsola {

    // Constructor privado para impedir crear instancias de esta clase auxiliar
    private TableroConsola() { }

    // Dibuja en consola el tablero 3x3 a partir de una cadena de 9 caracteres
    public static void imprimir(String t) {
        // Verifica que el texto exista y tenga exactamente 9 casillas
        if (t == null || t.length() != 9) {
            System.out.println("Tablero inválido: " + t);
            return;
        }

        // Separa visualmente el tablero y muestra la cabecera de columnas
        System.out.println();
        System.out.println("    0   1   2");

        // Recorre las 3 filas e imprime su índice, sus 3 celdas y los separadores
        for (int f = 0; f < 3; f++) {
            System.out.printf("%d   %c | %c | %c%n", f, t.charAt(f * 3), t.charAt(f * 3 + 1), t.charAt(f * 3 + 2));
            if (f < 2) System.out.println("   ---+---+---");
        }

        // Línea en blanco final para cerrar el tablero
        System.out.println();
    }
}
