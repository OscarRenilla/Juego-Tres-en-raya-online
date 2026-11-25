package common;

/**
 * Define todas las constantes del protocolo de comunicación textual entre cliente y servidor.
 * Cada mensaje enviado por red es UNA línea terminada en salto de línea con el formato:
 *   COMANDO [argumentos]
 * Al ser compartido por ambas partes, evita errores de formato o desincronización.
 */
public final class Protocolo {

    // Puerto TCP usado por defecto si no se especifica otro
    public static final int PUERTO_POR_DEFECTO = 5050;

    // === Cliente -> Servidor ===
    public static final String PLAY    = "PLAY";     // Registra al jugador con su nombre
    public static final String MOVE    = "MOVE";     // Envía una jugada (fila,col)
    public static final String REMATCH = "REMATCH";  // Solicita jugar una revancha
    public static final String BYE     = "BYE";      // Avisa de desconexión voluntaria

    // === Servidor -> Cliente ===
    public static final String FULL   = "FULL";      // Sala completa (ya hay 2 jugadores)
    public static final String WAIT   = "WAIT";      // Indica esperar al rival o a la revancha
    public static final String START  = "START";     // Inicia partida e indica la marca ('X' o 'O')
    public static final String OK     = "OK";        // Jugada aceptada + tablero actualizado
    public static final String DENIED = "DENIED";    // Petición o jugada rechazada + motivo
    public static final String TURN   = "TURN";      // Indica de quién es el turno actual
    public static final String END    = "END";       // Notifica el fin de la partida + resultado
    public static final String LEFT   = "LEFT";      // El rival se desconectó fuera de partida

    // === Argumentos de END ===
    public static final String WIN      = "WIN";      // Victoria de una de las marcas
    public static final String DRAW     = "DRAW";     // Empate (tablero lleno sin ganador)
    public static final String ABANDONO = "ABANDONO"; // Victoria provocada por abandono del rival

    // Constructor privado para evitar instanciar esta clase de constantes
    private Protocolo() { }
}
