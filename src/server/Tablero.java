package server;

import java.util.Arrays;

/**
 * Representa el tablero lógico de 3x3 del juego y encapsula todas sus reglas.
 * Permite reiniciar casillas, validar coordenadas, colocar fichas, comprobar si hay
 * ganador o empate y serializar el estado actual a una cadena de 9 caracteres.
 * No conoce nada sobre sockets, red ni hilos.
 */
public class Tablero {

    // === Constantes y estado ===
    public static final int TAM = 3;         // Dimensión del tablero cuadrado (3x3)
    public static final char VACIA = '.';    // Símbolo que representa una casilla libre
    private final char[][] celdas = new char[TAM][TAM]; // Matriz de celdas del tablero

    // Inicializa el tablero con todas las casillas vacías al construirlo
    public Tablero() {
        reiniciar();
    }

    // === Operaciones sobre el tablero ===

    // Rellena todas las filas con el carácter de casilla vacía
    public void reiniciar() {
        for (char[] fila : celdas) {
            Arrays.fill(fila, VACIA);
        }
    }

    // Comprueba si (fila, col) está dentro del rango válido [0..2]
    public boolean dentro(int fila, int col) {
        return fila >= 0 && fila < TAM && col >= 0 && col < TAM;
    }

    /** Coloca la marca si la casilla está dentro y libre. Devuelve false en caso contrario. */
    public boolean colocar(int fila, int col, char marca) {
        // Rechaza la jugada si está fuera de límites o la celda ya está ocupada
        if (!dentro(fila, col) || celdas[fila][col] != VACIA) {
            return false;
        }
        // Guarda la marca en la celda indicada y confirma la jugada
        celdas[fila][col] = marca;
        return true;
    }

    // Comprueba si la marca 'm' ha completado una fila, columna o diagonal
    public boolean hayGanador(char m) {
        for (int i = 0; i < TAM; i++) {
            if (celdas[i][0] == m && celdas[i][1] == m && celdas[i][2] == m) return true; // Fila i
            if (celdas[0][i] == m && celdas[1][i] == m && celdas[2][i] == m) return true; // Columna i
        }
        // Revisa ambas diagonales principales
        return (celdas[0][0] == m && celdas[1][1] == m && celdas[2][2] == m)
            || (celdas[0][2] == m && celdas[1][1] == m && celdas[2][0] == m);
    }

    // Devuelve true si no queda ninguna casilla vacía en el tablero
    public boolean estaLleno() {
        for (char[] fila : celdas) {
            for (char c : fila) {
                if (c == VACIA) return false;
            }
        }
        return true;
    }

    /** 9 caracteres, fila a fila. Ej: "X.O..X...". */
    public String comoTexto() {
        // Concatena las 3 filas en un único String de 9 caracteres
        StringBuilder sb = new StringBuilder(TAM * TAM);
        for (char[] fila : celdas) {
            sb.append(fila);
        }
        return sb.toString();
    }
}
