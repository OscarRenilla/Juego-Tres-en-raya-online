package server;

import common.Protocolo;
import java.util.Arrays;

/**
 * Coordina el estado completo de la única partida del servidor entre los dos jugadores.
 * Gestiona la entrada de jugadores, el control de turnos, la validación de jugadas,
 * el resultado (victoria, empate o abandono) y las solicitudes de revancha.
 *
 * Actúa como MONITOR: todos sus métodos públicos son synchronized para que, aunque cada
 * jugador tenga su propio hilo, solo uno modifique el estado a la vez y no se pisen los turnos.
 */
public class Partida {

    // === Estado compartido del monitor ===
    private final Jugador[] jugadores = new Jugador[2];        // Plazas de la partida: [0] = X, [1] = O
    private final boolean[] quiereRevancha = new boolean[2]; // Votos de revancha por jugador
    private final Tablero tablero = new Tablero();           // Tablero lógico 3x3
    private char turno = 'X';                                // Ficha a la que le toca mover
    private boolean enCurso = false;                         // Indica si la ronda está activa

    // === Entrada de jugadores ===

    // Indica si ambas plazas están ocupadas
    public synchronized boolean estaLlena() {
        return jugadores[0] != null && jugadores[1] != null;
    }

    /** Registra al jugador. Devuelve false si la partida ya tiene dos jugadores. */
    public synchronized boolean unir(Jugador jugador) {
        // Busca la primera plaza libre y asigna ficha ('X' al primero, 'O' al segundo)
        for (int i = 0; i < jugadores.length; i++) {
            if (jugadores[i] == null) {
                jugadores[i] = jugador;
                jugador.asignar(i, i == 0 ? 'X' : 'O');
                System.out.println("[servidor] " + jugador.getNombre() + " entra como " + jugador.getMarca());

                // El primero espera al rival; con el segundo arranca la partida
                if (i == 0) {
                    jugador.enviar(Protocolo.WAIT);
                } else {
                    empezar();
                }
                return true;
            }
        }
        return false;
    }

    // Reinicia el tablero, asigna turno inicial a 'X' y notifica el inicio a ambos jugadores
    private void empezar() {
        tablero.reiniciar();
        turno = 'X';
        enCurso = true;
        Arrays.fill(quiereRevancha, false);

        for (Jugador j : jugadores) {
            j.enviar(Protocolo.START + " " + j.getMarca());
        }
        difundir(Protocolo.TURN + " " + turno);
    }

    // Envía un mismo mensaje a todos los jugadores conectados en la partida
    private void difundir(String mensaje) {
        for (Jugador j : jugadores) {
            if (j != null) j.enviar(mensaje);
        }
    }

    // === Movimientos y turnos ===

    // Valida y ejecuta una jugada "fila,col" recibida de un jugador
    public synchronized void mover(Jugador jugador, String argumento) {
        // Comprueba que haya rival, que la partida esté activa y que sea su turno
        if (jugadores[1] == null) {
            jugador.enviar(Protocolo.DENIED + " esperando al rival");
            return;
        }
        if (!enCurso) {
            jugador.enviar(Protocolo.DENIED + " partida terminada");
            return;
        }
        if (jugador.getMarca() != turno) {
            jugador.enviar(Protocolo.DENIED + " no es tu turno");
            return;
        }

        // Parsea las coordenadas "fila,col" enviadas tras el comando MOVE
        int fila, col;
        try {
            String[] partes = argumento.trim().split(",");
            if (partes.length != 2) throw new NumberFormatException();
            fila = Integer.parseInt(partes[0].trim());
            col = Integer.parseInt(partes[1].trim());
        } catch (NumberFormatException e) {
            jugador.enviar(Protocolo.DENIED + " formato invalido, usa MOVE fila,col");
            return;
        }

        // Verifica límites del tablero y que la casilla esté libre
        if (!tablero.dentro(fila, col)) {
            jugador.enviar(Protocolo.DENIED + " fuera del tablero");
            return;
        }
        if (!tablero.colocar(fila, col, turno)) {
            jugador.enviar(Protocolo.DENIED + " casilla ocupada");
            return;
        }

        // Envía el tablero actualizado a ambos jugadores
        difundir(Protocolo.OK + " " + tablero.comoTexto());

        // Evalúa si hay victoria, empate o cambio de turno
        if (tablero.hayGanador(turno)) {
            enCurso = false;
            difundir(Protocolo.END + " " + Protocolo.WIN + " " + turno);
        } else if (tablero.estaLleno()) {
            enCurso = false;
            difundir(Protocolo.END + " " + Protocolo.DRAW);
        } else {
            turno = (turno == 'X') ? 'O' : 'X';
            difundir(Protocolo.TURN + " " + turno);
        }
    }

    // === Revancha, abandono y limpieza ===

    // Registra el voto de revancha; si ambos la piden, inicia nueva ronda
    public synchronized void revancha(Jugador jugador) {
        if (jugadores[1] == null || enCurso) {
            jugador.enviar(Protocolo.DENIED + " la revancha solo se pide al terminar la partida");
            return;
        }
        quiereRevancha[jugador.getIndice()] = true;
        if (quiereRevancha[0] && quiereRevancha[1]) {
            empezar();
        } else {
            jugador.enviar(Protocolo.WAIT);
        }
    }

    /**
     * Se llama siempre que un jugador se va (BYE, caída de red o error). Idempotente.
     * Si queda un rival: si había partida en curso gana por abandono; si no, recibe LEFT.
     * En ambos casos se cierra su conexión y la partida queda libre para dos jugadores nuevos.
     */
    public synchronized void desconectar(Jugador jugador) {
        // Evita procesar dos veces la desconexión del mismo jugador
        int i = jugador.getIndice();
        if (jugadores[i] != jugador) {
            return;
        }
        jugadores[i] = null;
        System.out.println("[servidor] " + jugador.getNombre() + " se desconecta");

        // Si queda un rival conectado, le notifica el resultado y cierra su conexión
        Jugador rival = jugadores[1 - i];
        if (rival != null) {
            if (enCurso) {
                rival.enviar(Protocolo.END + " " + Protocolo.WIN + " " + rival.getMarca() + " " + Protocolo.ABANDONO);
            } else {
                rival.enviar(Protocolo.LEFT);
            }
            jugadores[1 - i] = null;
            rival.cerrar();
        }

        // Restaura el estado completo de la partida para futuros jugadores
        enCurso = false;
        turno = 'X';
        tablero.reiniciar();
        Arrays.fill(quiereRevancha, false);
    }
}
