package client;

import common.Protocolo;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cliente de consola del juego Tres en Raya online.
 * Se conecta por TCP al servidor, registra al jugador, escucha en un hilo secundario
 * las notificaciones del servidor para mostrarlas por pantalla y lee simultáneamente
 * las jugadas y comandos ('r' revancha, 'q' salir) introducidos por teclado.
 *
 * Uso: Cliente [host] [puerto] [nombre]
 */
public class Cliente {

    // Expresión regular que valida coordenadas "fila columna" o "fila,columna" (0-2)
    private static final Pattern JUGADA = Pattern.compile("^([0-2])\\s*[ ,]\\s*([0-2])$");

    // === Estado y canales de comunicación ===
    private final Socket socket;                // Socket TCP conectado al servidor
    private final BufferedReader in;            // Lector de líneas enviadas por el servidor
    private final PrintWriter out;              // Escritor de comandos hacia el servidor
    private volatile boolean terminado = false; // Bandera compartida para detener los hilos
    private volatile String marca = "?";        // Ficha asignada al jugador ('X' o 'O')

    // === Conexión, registro e hilo receptor ===

    // Abre el socket TCP y configura los flujos de lectura/escritura en UTF-8
    public Cliente(String host, int puerto) throws IOException {
        socket = new Socket(host, puerto);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
    }

    // Envía el comando inicial PLAY con el nombre del jugador
    public void registrar(String nombre) {
        out.println(Protocolo.PLAY + " " + nombre);
    }

    /** Hilo que escucha al servidor mientras el principal atiende el teclado. */
    private void escucharServidor() {
        try {
            String linea;
            // Lee continuamente las líneas del servidor hasta que cierre el flujo
            while ((linea = in.readLine()) != null) {
                procesar(linea);
            }
            // Si no cerramos localmente, informa de que el servidor cerró la conexión
            if (!terminado) System.out.println("El servidor ha cerrado la conexión.");
        } catch (IOException e) {
            // Muestra el error de red solo si la sesión seguía activa
            if (!terminado) System.out.println("Conexión perdida: " + e.getMessage());
        } finally {
            // Señaliza al hilo principal que debe finalizar
            terminado = true;
        }
    }

    // === Interpretación de mensajes del servidor ===

    // Despacha cada comando recibido del servidor según el protocolo
    private void procesar(String linea) {
        // Separa el comando principal (p[0]) de sus argumentos (resto)
        String[] p = linea.split(" ", 2);
        String resto = p.length > 1 ? p[1].trim() : "";

        switch (p[0]) {
            // Sala en espera de rival o de confirmación de revancha
            case Protocolo.WAIT -> System.out.println("Esperando al otro jugador...");

            // Inicio de partida: guarda la marca asignada y dibuja tablero vacío
            case Protocolo.START -> {
                marca = resto;
                System.out.println("¡Empieza la partida! Juegas con " + marca);
                TableroConsola.imprimir(".........");
            }

            // Jugada válida: dibuja el estado actualizado del tablero
            case Protocolo.OK -> TableroConsola.imprimir(resto);

            // Cambio de turno: indica si toca mover o esperar al rival
            case Protocolo.TURN -> System.out.println(resto.equals(marca)
                    ? ">>> Tu turno. Escribe: fila columna (ej. 1 1)"
                    : "Turno del rival...");

            // Jugada o comando rechazado: muestra el motivo enviado por el servidor
            case Protocolo.DENIED -> System.out.println("Jugada rechazada: " + resto);

            // Cierre de ronda: interpreta ganador, empate o abandono
            case Protocolo.END -> mostrarFin(resto);

            // Sala llena: informa y marca el cliente para cerrarse
            case Protocolo.FULL -> {
                System.out.println("El servidor te ha rechazado: " + resto);
                terminado = true;
            }

            // El rival salió fuera de partida: informa y cierra el cliente
            case Protocolo.LEFT -> {
                System.out.println("Tu rival se ha ido. Fin.");
                terminado = true;
            }

            // Cualquier otro mensaje no contemplado se muestra tal cual
            default -> System.out.println("[servidor] " + linea);
        }
    }

    // Muestra el resultado final recibido tras el comando END
    private void mostrarFin(String resto) {
        String[] r = resto.split(" ");
        boolean abandono = r.length > 2 && r[2].equals(Protocolo.ABANDONO);

        // Imprime empate o si el jugador local ha ganado/perdido
        if (r[0].equals(Protocolo.DRAW)) {
            System.out.println("Fin de la partida: EMPATE.");
        } else if (r[0].equals(Protocolo.WIN)) {
            boolean yo = r.length > 1 && r[1].equals(marca);
            System.out.println((yo ? "¡HAS GANADO!" : "Has perdido.") + (abandono ? " (el rival abandonó)" : ""));
        }

        // Si hubo abandono termina el cliente; si no, ofrece revancha o salir
        if (abandono) {
            terminado = true;
        } else {
            System.out.println("Escribe 'r' para pedir revancha o 'q' para salir.");
        }
    }

    // === Entrada por teclado, revancha, BYE y cierre ===

    // Lee comandos del usuario sin bloquear indefinidamente si el servidor cierra
    private void bucleEntrada() throws IOException, InterruptedException {
        BufferedReader teclado = new BufferedReader(new InputStreamReader(System.in));

        while (!terminado) {
            // Sondeo cada 100 ms para detectar si el hilo receptor marcó terminado
            if (!teclado.ready()) {
                Thread.sleep(100);
                continue;
            }

            // Lee la línea del teclado y descarta entradas nulas o vacías
            String linea = teclado.readLine();
            if (linea == null) break;
            linea = linea.trim();
            if (linea.isEmpty()) continue;

            // Comando 'q': envía BYE al servidor y sale del bucle
            if (linea.equalsIgnoreCase("q")) {
                out.println(Protocolo.BYE);
                break;
            }

            // Comando 'r': solicita revancha al servidor
            if (linea.equalsIgnoreCase("r")) {
                out.println(Protocolo.REMATCH);
                continue;
            }

            // Comprueba si la entrada es una coordenada válida y envía MOVE
            Matcher m = JUGADA.matcher(linea);
            if (m.matches()) {
                out.println(Protocolo.MOVE + " " + m.group(1) + "," + m.group(2));
            } else {
                System.out.println("Formato: fila columna (0-2), 'r' revancha, 'q' salir.");
            }
        }
    }

    // Lanza el hilo receptor en segundo plano y atiende el teclado en el hilo actual
    public void jugar() {
        Thread receptor = new Thread(this::escucharServidor, "receptor");
        receptor.setDaemon(true);
        receptor.start();

        try {
            bucleEntrada();
        } catch (IOException | InterruptedException e) {
            System.out.println("Error de entrada: " + e.getMessage());
        } finally {
            cerrar();
        }
    }

    // Cierra el socket (y sus flujos asociados) marcando la sesión como terminada
    private void cerrar() {
        terminado = true;
        try {
            socket.close();
        } catch (IOException ignorada) {
            // El socket ya estaba cerrado
        }
        System.out.println("Cliente cerrado.");
    }

    // === Punto de entrada ===

    public static void main(String[] args) {
        // Toma host y puerto desde argumentos o usa valores por defecto
        String host = args.length > 0 ? args[0] : "localhost";
        int puerto = Protocolo.PUERTO_POR_DEFECTO;

        if (args.length > 1) {
            try {
                puerto = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.err.println("Puerto inválido, uso el " + puerto);
            }
        }

        try {
            // Obtiene el nombre del jugador por argumento o preguntándolo por consola
            String nombre = args.length > 2 ? args[2] : null;
            if (nombre == null) {
                System.out.print("Tu nombre: ");
                nombre = new BufferedReader(new InputStreamReader(System.in)).readLine();
            }

            // Conecta con el servidor, registra al jugador e inicia el juego
            Cliente cliente = new Cliente(host, puerto);
            cliente.registrar(nombre == null || nombre.isBlank() ? "Jugador" : nombre.trim());
            cliente.jugar();
        } catch (IOException e) {
            System.err.println("No se pudo conectar con " + host + ":" + puerto + " -> " + e.getMessage());
        }
    }
}
