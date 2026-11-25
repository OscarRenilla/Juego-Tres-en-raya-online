package server; // Declara que esta clase pertenece al paquete 'server'

import common.Protocolo; // Importa las constantes del protocolo para construir mensajes al cliente
import java.util.Arrays; // Importa Arrays para reiniciar rápidamente el array de revanchas

/**
 * Estado de la única partida del servidor.
 * Es un MONITOR: todos los métodos públicos son synchronized, de modo que aunque cada jugador
 * tenga su propio hilo, solo uno modifica el estado a la vez (así los turnos nunca se pisan).
 */
public class Partida { // Clase que coordina el estado compartido entre los dos jugadores
    private final Jugador[] jugadores = new Jugador[2]; // [0] = X, [1] = O // Almacena las referencias a los dos jugadores (huecos 0 y 1)
    private final boolean[] quiereRevancha = new boolean[2]; // Registra si cada jugador (0 y 1) ha pedido revancha tras acabar
    private final Tablero tablero = new Tablero(); // Instancia del tablero 3x3 de la partida
    private char turno = 'X'; // Marca del jugador que tiene el turno actual (siempre empieza 'X')
    private boolean enCurso = false; // Indica si hay una partida activa admitiendo movimientos

    // Entrada de jugadores // Métodos relacionados con el aforo, unión e inicio

    public synchronized boolean estaLlena() { // Comprueba de forma sincronizada si ambos huecos están ocupados
        return jugadores[0] != null && jugadores[1] != null; // Devuelve true si ya hay jugador X y jugador O
    }

    /** Registra al jugador. Devuelve false si la partida ya tiene dos jugadores. */
    public synchronized boolean unir(Jugador jugador) { // Añade un jugador al primer hueco libre de forma atómica
        for (int i = 0; i < jugadores.length; i++) { // Recorre las dos plazas disponibles (0 y 1)
            if (jugadores[i] == null) { // Si encuentra una plaza libre
                jugadores[i] = jugador; // Coloca al jugador en esa posición
                jugador.asignar(i, i == 0 ? 'X' : 'O'); // Asigna índice i y marca ('X' al primero, 'O' al segundo)
                System.out.println("[servidor] " + jugador.getNombre() + " entra como " + jugador.getMarca()); // Muestra en consola del servidor quién entró y con qué marca
                if (i == 0) { // Si es el primer jugador en llegar
                    jugador.enviar(Protocolo.WAIT); // Le indica que espere a que se conecte el rival
                } else { // Si es el segundo jugador (ya están los dos)
                    empezar(); // Inicia automáticamente la partida
                } // Fin del condicional de primer/segundo jugador
                return true; // Confirma que el jugador fue admitido
            } // Fin de la comprobación de hueco libre
        } // Fin del bucle sobre plazas
        return false; // Si no había huecos libres, rechaza al jugador devolviendo false
    }

    private void empezar() { // Prepara e inicia una nueva ronda entre los dos jugadores conectados
        tablero.reiniciar(); // Limpia todas las casillas del tablero
        turno = 'X'; // Establece que el primer turno corresponde a 'X'
        enCurso = true; // Marca la partida como activa
        Arrays.fill(quiereRevancha, false); // Resetea las peticiones de revancha de ambos jugadores
        for (Jugador j : jugadores) { // Recorre los dos jugadores de la partida
            j.enviar(Protocolo.START + " " + j.getMarca()); // Envía a cada uno "START <su_marca>"
        } // Fin del envío individual de START
        difundir(Protocolo.TURN + " " + turno); // Notifica a ambos jugadores de quién es el turno inicial ('X')
    }

    private void difundir(String mensaje) { // Envía un mismo mensaje a todos los jugadores actualmente conectados
        for (Jugador j : jugadores) { // Recorre el array de jugadores
            if (j != null) j.enviar(mensaje); // Envía el mensaje si la plaza no es nula
        } // Fin del bucle de difusión
    }

    // Movimientos y turnos // Validación y ejecución de las jugadas recibidas

    public synchronized void mover(Jugador jugador, String argumento) { // Procesa una petición MOVE de un jugador de forma sincronizada
        if (jugadores[1] == null) { // Si todavía falta el segundo jugador
            jugador.enviar(Protocolo.DENIED + " esperando al rival"); // Rechaza el movimiento porque no hay oponente
            return; // Sale del método sin alterar el tablero
        } // Fin de la comprobación de rival conectado
        if (!enCurso) { // Si la partida ya ha finalizado y no se ha iniciado revancha
            jugador.enviar(Protocolo.DENIED + " partida terminada"); // Rechaza el movimiento indicando que terminó
            return; // Sale del método
        } // Fin de la comprobación de partida en curso
        if (jugador.getMarca() != turno) { // Si el jugador intenta mover cuando le toca al otro
            jugador.enviar(Protocolo.DENIED + " no es tu turno"); // Rechaza la jugada por fuera de turno
            return; // Sale del método
        } // Fin de la comprobación de turno

        int fila, col; // Variables para almacenar la fila y la columna parseadas
        try { // Bloque try para convertir el argumento "fila,col" en enteros
            String[] partes = argumento.trim().split(","); // Separa el argumento por la coma
            if (partes.length != 2) throw new NumberFormatException(); // Exige exactamente 2 partes; si no, fuerza error de formato
            fila = Integer.parseInt(partes[0].trim()); // Convierte la primera parte a entero (fila)
            col = Integer.parseInt(partes[1].trim()); // Convierte la segunda parte a entero (columna)
        } catch (NumberFormatException e) { // Captura formato no numérico o cantidad incorrecta de partes
            jugador.enviar(Protocolo.DENIED + " formato invalido, usa MOVE fila,col"); // Avisa al cliente del formato esperado
            return; // Sale del método
        } // Fin del parseo de coordenadas

        if (!tablero.dentro(fila, col)) { // Comprueba si las coordenadas están dentro del rango 0..2
            jugador.enviar(Protocolo.DENIED + " fuera del tablero"); // Informa que la posición está fuera de límites
            return; // Sale del método
        } // Fin de la comprobación de límites
        if (!tablero.colocar(fila, col, turno)) { // Intenta colocar la ficha; devuelve false si ya estaba ocupada
            jugador.enviar(Protocolo.DENIED + " casilla ocupada"); // Informa que esa celda ya tiene una marca
            return; // Sale del método
        } // Fin de la colocación en el tablero

        difundir(Protocolo.OK + " " + tablero.comoTexto()); // Envía a ambos jugadores el nuevo estado completo del tablero

        if (tablero.hayGanador(turno)) { // Comprueba si el jugador actual ha hecho tres en raya
            enCurso = false; // Finaliza la partida actual
            difundir(Protocolo.END + " " + Protocolo.WIN + " " + turno); // Anuncia a ambos jugadores la victoria de esa marca
        } else if (tablero.estaLleno()) { // Si no hay ganador, comprueba si el tablero se llenó por completo
            enCurso = false; // Finaliza la partida actual
            difundir(Protocolo.END + " " + Protocolo.DRAW); // Anuncia a ambos jugadores el empate
        } else { // Si la partida continúa
            turno = (turno == 'X') ? 'O' : 'X'; // Alterna el turno al otro jugador
            difundir(Protocolo.TURN + " " + turno); // Notifica a ambos jugadores el nuevo turno
        } // Fin de la evaluación de fin de partida o cambio de turno
    }

    // Revancha, abandono y limpieza // Gestión de reinicio de ronda y desconexiones

    public synchronized void revancha(Jugador jugador) { // Registra la solicitud de revancha de un jugador
        if (jugadores[1] == null || enCurso) { // Solo permite pedir revancha si están ambos jugadores y la partida acabó
            jugador.enviar(Protocolo.DENIED + " la revancha solo se pide al terminar la partida"); // Rechaza la petición fuera de momento
            return; // Sale del método
        } // Fin de la validación de estado para revancha
        quiereRevancha[jugador.getIndice()] = true; // Marca que este jugador desea jugar otra ronda
        if (quiereRevancha[0] && quiereRevancha[1]) { // Si ambos jugadores ya han solicitado revancha
            empezar(); // Reinicia el tablero y arranca la nueva partida
        } else { // Si solo uno la ha pedido por ahora
            jugador.enviar(Protocolo.WAIT); // Pone al solicitante en espera del otro jugador
        } // Fin de la comprobación de consenso de revancha
    }

    /**
     * Se llama siempre que un jugador se va (BYE, caída de red o error). Idempotente.
     * Si queda un rival: si había partida en curso gana por abandono; si no, recibe LEFT.
     * En ambos casos se cierra su conexión y la partida queda libre para dos jugadores nuevos.
     */
    public synchronized void desconectar(Jugador jugador) { // Limpia la partida cuando un jugador se desconecta
        int i = jugador.getIndice(); // Obtiene la plaza (0 o 1) que ocupaba el jugador
        if (jugadores[i] != jugador) { // Comprueba si ese hueco ya no pertenece a este jugador (idempotencia)
            return; // ya estaba fuera // Si ya fue desconectado antes, no hace nada
        } // Fin de la comprobación de idempotencia
        jugadores[i] = null; // Libera la plaza del jugador desconectado
        System.out.println("[servidor] " + jugador.getNombre() + " se desconecta"); // Registra la salida en el log del servidor

        Jugador rival = jugadores[1 - i]; // Obtiene la referencia al rival usando el índice contrario (1-0=1, 1-1=0)
        if (rival != null) { // Si todavía había un oponente conectado
            if (enCurso) { // Si la partida estaba activa en el momento de la desconexión
                rival.enviar(Protocolo.END + " " + Protocolo.WIN + " " + rival.getMarca() + " " + Protocolo.ABANDONO); // Declara ganador al rival por abandono
            } else { // Si la partida aún no empezaba o ya había terminado
                rival.enviar(Protocolo.LEFT); // Avisa al rival de que su oponente se ha marchado
            } // Fin del envío de notificación al rival
            jugadores[1 - i] = null; // Libera también la plaza del rival
            rival.cerrar(); // Cierra el socket del rival para dejar la sala totalmente libre
        } // Fin del tratamiento del rival
        enCurso = false; // Asegura que la partida quede marcada como no activa
        turno = 'X'; // Restablece el turno inicial a 'X' para futuros jugadores
        tablero.reiniciar(); // Limpia el tablero para la próxima pareja de jugadores
        Arrays.fill(quiereRevancha, false); // Reinicia las banderas de revancha
    }

}
