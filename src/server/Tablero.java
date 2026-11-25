package server; // Declara que esta clase pertenece al paquete 'server'

import java.util.Arrays; // Importa Arrays para rellenar filas del tablero cómodamente

/** Lógica pura del tablero 3x3. No sabe nada de red ni de hilos. */
public class Tablero { // Define la clase 'Tablero' que encapsula las reglas del tres en raya
    public static final int TAM = 3; // Dimensión del tablero cuadrado (3x3)
    public static final char VACIA = '.'; // Carácter que representa una casilla vacía

    private final char[][] celdas = new char[TAM][TAM]; // Matriz de caracteres 3x3 que almacena el estado del tablero

    public Tablero() { // Constructor del tablero
        reiniciar(); // Inicializa todas las casillas como vacías al crear el objeto
    }

    public void reiniciar() { // Restablece todas las casillas del tablero a estado vacío
        for (char[] fila : celdas) { // Recorre cada fila de la matriz bidimensional
            Arrays.fill(fila, VACIA); // Rellena toda la fila con el carácter '.' (VACIA)
        } // Fin del bucle sobre las filas
    }

    public boolean dentro(int fila, int col) { // Comprueba si unas coordenadas están dentro de los límites 0..2
        return fila >= 0 && fila < TAM && col >= 0 && col < TAM; // Devuelve true solo si fila y columna están entre 0 y TAM-1
    }

    /** Coloca la marca si la casilla está dentro y libre. Devuelve false en caso contrario. */
    public boolean colocar(int fila, int col, char marca) { // Intenta escribir una marca ('X' u 'O') en la posición indicada
        if (!dentro(fila, col) || celdas[fila][col] != VACIA) { // Si está fuera de rango o la casilla ya está ocupada
            return false; // Rechaza la jugada devolviendo false
        } // Fin de la validación de casilla
        celdas[fila][col] = marca; // Escribe la marca del jugador en la celda correspondiente
        return true; // Confirma que la ficha se colocó correctamente
    }

    public boolean hayGanador(char m) { // Comprueba si la marca 'm' ha formado tres en raya
        for (int i = 0; i < TAM; i++) { // Recorre los índices 0, 1 y 2 para revisar filas y columnas
            if (celdas[i][0] == m && celdas[i][1] == m && celdas[i][2] == m) return true; // fila // Comprueba si toda la fila i tiene la marca 'm'
            if (celdas[0][i] == m && celdas[1][i] == m && celdas[2][i] == m) return true; // columna // Comprueba si toda la columna i tiene la marca 'm'
        } // Fin de la comprobación de filas y columnas
        return (celdas[0][0] == m && celdas[1][1] == m && celdas[2][2] == m) // Comprueba la diagonal principal (de arriba-izquierda a abajo-derecha)
            || (celdas[0][2] == m && celdas[1][1] == m && celdas[2][0] == m); // Comprueba la diagonal secundaria (de arriba-derecha a abajo-izquierda)
    }

    public boolean estaLleno() { // Comprueba si no quedan casillas vacías (situación de posible empate)
        for (char[] fila : celdas) { // Recorre cada fila del tablero
            for (char c : fila) { // Recorre cada carácter dentro de la fila
                if (c == VACIA) return false; // En cuanto encuentra una casilla vacía, el tablero no está lleno
            } // Fin del recorrido de columnas
        } // Fin del recorrido de filas
        return true; // Si ninguna casilla era '.', devuelve true indicando tablero completo
    }

    /** 9 caracteres, fila a fila. Ej: "X.O..X...". */
    public String comoTexto() { // Serializa el tablero en una cadena de 9 caracteres para enviarlo por red
        StringBuilder sb = new StringBuilder(TAM * TAM); // Crea un StringBuilder con capacidad exacta para 9 caracteres
        for (char[] fila : celdas) { // Recorre las filas en orden (0, 1, 2)
            sb.append(fila); // Añade los 3 caracteres de la fila al StringBuilder
        } // Fin del bucle de serialización
        return sb.toString(); // Devuelve la cadena resultante de 9 caracteres
    }
}
