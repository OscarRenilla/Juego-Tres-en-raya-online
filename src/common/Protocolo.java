package common; // Declara que esta clase pertenece al paquete 'common' (compartido por cliente y servidor)

/**
 * Constantes del protocolo textual. Cada mensaje es UNA línea terminada en salto de línea:
 *   COMANDO [argumentos]
 * Compartido por cliente y servidor para que nunca se desincronicen.
 */
public final class Protocolo { // Define la clase pública y final (no heredable) 'Protocolo'
    public static final int PUERTO_POR_DEFECTO = 5050; // Puerto TCP usado por defecto si no se especifica otro

    // Cliente -> Servidor // Sección de comandos que envía el cliente al servidor
    public static final String PLAY = "PLAY"; // Comando para registrar/unir un jugador con su nombre
    public static final String MOVE = "MOVE"; // Comando para enviar una jugada (fila,columna)
    public static final String REMATCH = "REMATCH"; // Comando para solicitar una partida de revancha
    public static final String BYE = "BYE"; // Comando para avisar de que el cliente se desconecta voluntariamente

    // Servidor -> Cliente // Sección de respuestas y notificaciones que envía el servidor al cliente
    public static final String FULL = "FULL"; // Indica que la partida ya tiene dos jugadores y no admite más
    public static final String WAIT = "WAIT"; // Indica al jugador que debe esperar al rival (o a su confirmación de revancha)
    public static final String START = "START"; // Indica que comienza la partida junto con la marca asignada ('X' o 'O')
    public static final String OK = "OK"; // Confirma una jugada válida y envía el estado actualizado del tablero
    public static final String DENIED = "DENIED"; // Rechaza una petición o jugada inválida junto con el motivo
    public static final String TURN = "TURN"; // Indica de quién es el turno actual ('X' o 'O')
    public static final String END = "END"; // Notifica el fin de la partida seguido del resultado
    public static final String LEFT = "LEFT"; // Notifica que el rival se desconectó cuando la partida no estaba en curso

    // Argumentos de END // Posibles motivos/resultados enviados junto al comando END
    public static final String WIN = "WIN"; // Indica victoria de una de las marcas
    public static final String DRAW = "DRAW"; // Indica empate (tablero lleno sin ganador)
    public static final String ABANDONO = "ABANDONO"; // Indica que la victoria se produjo porque el rival abandonó en curso

    private Protocolo() { } // Constructor privado para impedir que se creen instancias de esta clase de constantes
}
