package client; // Declara que esta clase pertenece al paquete 'client'

/** Dibuja en consola un tablero recibido como 9 caracteres ("X.O..X..."). */
public final class TableroConsola { // Define la clase pública y final de utilidad 'TableroConsola'
    private TableroConsola() { } // Constructor privado para evitar instanciar esta clase auxiliar

    public static void imprimir(String t) { // Método estático que imprime el tablero en consola a partir de una cadena de 9 caracteres
        if (t == null || t.length() != 9) { // Comprueba si la cadena es nula o no tiene exactamente 9 caracteres
            System.out.println("Tablero inválido: " + t); // Muestra un mensaje de error si el formato recibido es incorrecto
            return; // Sale del método sin intentar dibujar el tablero
        } // Fin de la comprobación de validez del tablero
        System.out.println(); // Imprime una línea en blanco superior para separar visualmente el tablero
        System.out.println("    0   1   2"); // Imprime la cabecera con los índices de las columnas (0, 1 y 2)
        for (int f = 0; f < 3; f++) { // Recorre cada una de las 3 filas del tablero (índices 0, 1 y 2)
            System.out.printf("%d   %c | %c | %c%n", f, t.charAt(f * 3), t.charAt(f * 3 + 1), t.charAt(f * 3 + 2)); // Imprime el número de fila y las 3 casillas separadas por '|'
            if (f < 2) System.out.println("   ---+---+---"); // Dibuja la línea divisoria horizontal entre filas (excepto tras la última)
        } // Fin del bucle que recorre las filas
        System.out.println(); // Imprime una línea en blanco inferior para cerrar el bloque visual
    }
}
