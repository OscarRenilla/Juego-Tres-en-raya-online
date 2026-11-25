package client; // Declara que esta clase pertenece al paquete 'client'

import common.Protocolo; // Importa las constantes del protocolo compartidas con el servidor
import java.io.BufferedReader; // Importa BufferedReader para leer líneas de texto desde flujos de entrada
import java.io.IOException; // Importa IOException para manejar errores de entrada/salida y red
import java.io.InputStreamReader; // Importa InputStreamReader para convertir bytes en caracteres
import java.io.OutputStreamWriter; // Importa OutputStreamWriter para convertir caracteres en bytes
import java.io.PrintWriter; // Importa PrintWriter para enviar líneas de texto al servidor fácilmente
import java.net.Socket; // Importa Socket para establecer la conexión TCP con el servidor
import java.nio.charset.StandardCharsets; // Importa StandardCharsets para usar codificación UTF-8 explícita
import java.util.regex.Matcher; // Importa Matcher para comprobar y extraer grupos de una expresión regular
import java.util.regex.Pattern; // Importa Pattern para compilar la expresión regular de las jugadas

/** Cliente de consola. Uso: Cliente [host] [puerto] [nombre] */
public class Cliente { // Define la clase principal del cliente de consola
    private static final Pattern JUGADA = Pattern.compile("^([0-2])\\s*[ ,]\\s*([0-2])$"); // Expresión regular que valida coordenadas "fila columna" o "fila,columna" entre 0 y 2

    private final Socket socket; // Socket TCP conectado al servidor
    private final BufferedReader in; // Lector de mensajes entrantes enviados por el servidor
    private final PrintWriter out; // Escritor para enviar comandos al servidor
    private volatile boolean terminado = false; // Bandera visible entre hilos que indica si la sesión del cliente ha terminado
    private volatile String marca = "?"; // Marca asignada al jugador ('X' o 'O'); empieza como '?' hasta recibir START

    // Conexión, registro y hilo receptor // Agrupa el constructor, el envío del registro y la escucha asíncrona

    public Cliente(String host, int puerto) throws IOException { // Constructor que abre la conexión con el servidor en host:puerto
        socket = new Socket(host, puerto); // Crea el socket y establece la conexión TCP con el servidor
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)); // Inicializa el lector del socket usando UTF-8
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true); // Inicializa el escritor del socket en UTF-8 con autoflush activado
    }

    public void registrar(String nombre) { // Envía el mensaje inicial de registro con el nombre del jugador
        out.println(Protocolo.PLAY + " " + nombre); // Envía "PLAY <nombre>" al servidor
    }

    /** Hilo que escucha al servidor mientras el principal atiende el teclado. */
    private void escucharServidor() { // Método ejecutado en un hilo secundario para recibir mensajes del servidor
        try { // Bloque try para capturar errores de lectura en el socket
            String linea; // Variable donde se almacena cada línea recibida del servidor
            while ((linea = in.readLine()) != null) { // Lee líneas del servidor continuamente hasta que cierre la conexión (null)
                procesar(linea); // Interpreta y reacciona al mensaje recibido
            } // Fin del bucle de lectura del servidor
            if (!terminado) System.out.println("El servidor ha cerrado la conexión."); // Si no habíamos marcado fin previo, avisa de cierre remoto
        } catch (IOException e) { // Captura fallos de red o cierre abrupto del socket
            if (!terminado) System.out.println("Conexión perdida: " + e.getMessage()); // Muestra el error solo si la desconexión no fue iniciada localmente
        } finally { // Se ejecuta siempre al salir del try/catch
            terminado = true; // Marca la sesión como terminada para que el hilo principal salga de su bucle
        } // Fin del bloque try-catch-finally
    }

    // Interpretar mensajes del servidor y dibujar // Lógica de despacho de los comandos recibidos

    private void procesar(String linea) { // Procesa una línea recibida desde el servidor
        String[] p = linea.split(" ", 2); // Divide el mensaje en como máximo 2 partes: comando (p[0]) y argumentos (p[1])
        String resto = p.length > 1 ? p[1].trim() : ""; // Obtiene los argumentos sin espacios extremos, o cadena vacía si no hay
        switch (p[0]) { // Evalúa el comando recibido según el protocolo
            case Protocolo.WAIT -> System.out.println("Esperando al otro jugador..."); // Caso WAIT: informa al usuario que debe esperar
            case Protocolo.START -> { // Caso START: inicia la partida
                marca = resto; // Guarda la marca asignada por el servidor ('X' u 'O')
                System.out.println("¡Empieza la partida! Juegas con " + marca); // Muestra un aviso de inicio y la ficha asignada
                TableroConsola.imprimir("........."); // Dibuja un tablero vacío de 9 puntos en la consola
            } // Fin del caso START
            case Protocolo.OK -> TableroConsola.imprimir(resto); // Caso OK: imprime el tablero actualizado recibido en 'resto'
            case Protocolo.TURN -> System.out.println(resto.equals(marca) // Caso TURN: comprueba si la marca del turno coincide con la nuestra
                    ? ">>> Tu turno. Escribe: fila columna (ej. 1 1)" // Mensaje cuando es nuestro turno
                    : "Turno del rival..."); // Mensaje cuando le toca al oponente
            case Protocolo.DENIED -> System.out.println("Jugada rechazada: " + resto); // Caso DENIED: muestra el motivo de rechazo enviado por el servidor
            case Protocolo.END -> mostrarFin(resto); // Caso END: delega en mostrarFin para anunciar ganador, empate o abandono
            case Protocolo.FULL -> { // Caso FULL: la partida ya tenía 2 jugadores
                System.out.println("El servidor te ha rechazado: " + resto); // Muestra el mensaje de sala llena
                terminado = true; // Marca el cliente como terminado para cerrar la aplicación
            } // Fin del caso FULL
            case Protocolo.LEFT -> { // Caso LEFT: el rival se desconectó fuera de una partida en curso
                System.out.println("Tu rival se ha ido. Fin."); // Informa de la salida del oponente
                terminado = true; // Marca el cliente como terminado para cerrar la aplicación
            } // Fin del caso LEFT
            default -> System.out.println("[servidor] " + linea); // Cualquier otro mensaje no reconocido se imprime en bruto
        } // Fin del switch de comandos
    }

    private void mostrarFin(String resto) { // Interpreta los argumentos del comando END y muestra el resultado
        String[] r = resto.split(" "); // Separa los argumentos del mensaje END por espacios
        boolean abandono = r.length > 2 && r[2].equals(Protocolo.ABANDONO); // Comprueba si el tercer argumento indica victoria por abandono
        if (r[0].equals(Protocolo.DRAW)) { // Si el resultado es empate (DRAW)
            System.out.println("Fin de la partida: EMPATE."); // Informa del empate por consola
        } else if (r[0].equals(Protocolo.WIN)) { // Si el resultado es victoria (WIN)
            boolean yo = r.length > 1 && r[1].equals(marca); // Determina si la marca ganadora coincide con la nuestra
            System.out.println((yo ? "¡HAS GANADO!" : "Has perdido.") + (abandono ? " (el rival abandonó)" : "")); // Imprime si ganamos o perdimos y aclara si fue por abandono
        } // Fin de la comprobación WIN/DRAW
        if (abandono) { // Si la partida acabó porque el rival se desconectó
            terminado = true; // Termina el cliente porque ya no hay rival para revancha
        } else { // Si la partida terminó normalmente (victoria o empate)
            System.out.println("Escribe 'r' para pedir revancha o 'q' para salir."); // Ofrece las opciones de revancha o salida
        } // Fin del condicional de abandono
    }

    // Entrada por teclado, revancha, BYE y cierre // Lectura no bloqueante del teclado y gestión de salida

    private void bucleEntrada() throws IOException, InterruptedException { // Lee comandos del usuario desde la entrada estándar hasta que termine el juego
        BufferedReader teclado = new BufferedReader(new InputStreamReader(System.in)); // Crea un lector para leer líneas del teclado
        while (!terminado) { // Mantiene el bucle activo mientras no haya terminado la sesión
            if (!teclado.ready()) {      // sondeo: así el bucle se entera si el hilo receptor termina
                Thread.sleep(100); // Pausa 100 ms antes de volver a comprobar si hay datos o si terminó el receptor
                continue; // Salta a la siguiente iteración del while
            } // Fin de la comprobación de disponibilidad en el teclado
            String linea = teclado.readLine(); // Lee la línea introducida por el usuario
            if (linea == null) break; // Si se cerró la entrada estándar (EOF), sale del bucle
            linea = linea.trim(); // Elimina espacios en blanco al principio y al final
            if (linea.isEmpty()) continue; // Si la línea estaba vacía, la ignora y vuelve al bucle

            if (linea.equalsIgnoreCase("q")) { // Si el usuario escribió 'q' o 'Q' para salir
                out.println(Protocolo.BYE); // Envía el comando BYE al servidor para avisar de la salida
                break; // Sale del bucle de entrada para cerrar el cliente
            } // Fin del comando de salida
            if (linea.equalsIgnoreCase("r")) { // Si el usuario escribió 'r' o 'R' para revancha
                out.println(Protocolo.REMATCH); // Envía el comando REMATCH al servidor
                continue; // Continúa esperando más comandos o mensajes
            } // Fin del comando de revancha
            Matcher m = JUGADA.matcher(linea); // Comprueba si la entrada coincide con el patrón de jugada (fila y columna)
            if (m.matches()) { // Si el formato de coordenadas es válido (0-2)
                out.println(Protocolo.MOVE + " " + m.group(1) + "," + m.group(2)); // Envía "MOVE fila,col" al servidor
            } else { // Si el texto no corresponde ni a 'q', ni a 'r', ni a coordenadas válidas
                System.out.println("Formato: fila columna (0-2), 'r' revancha, 'q' salir."); // Muestra la ayuda de formato al usuario
            } // Fin del análisis de la entrada
        } // Fin del bucle while (!terminado)
    }

    public void jugar() { // Inicia el hilo receptor y ejecuta el bucle de entrada en el hilo actual
        Thread receptor = new Thread(this::escucharServidor, "receptor"); // Crea un hilo llamado "receptor" que ejecuta escucharServidor
        receptor.setDaemon(true); // Marca el hilo como demonio para que no impida finalizar la JVM si el principal acaba
        receptor.start(); // Arranca la ejecución del hilo receptor
        try { // Bloque try para ejecutar el bucle de teclado
            bucleEntrada(); // Atiende la entrada del usuario hasta que salga o termine la partida
        } catch (IOException | InterruptedException e) { // Captura errores de lectura de teclado o interrupción del sleep
            System.out.println("Error de entrada: " + e.getMessage()); // Muestra el error producido durante la lectura
        } finally { // Se ejecuta siempre al finalizar el bucle o producirse un error
            cerrar(); // Cierra el socket y marca la sesión como terminada
        } // Fin del bloque try-catch-finally
    }

    private void cerrar() { // Libera los recursos de red del cliente
        terminado = true; // Asegura que la bandera de fin quede en true
        try { // Bloque try para cerrar el socket de forma segura
            socket.close();   // cierra también in y out
        } catch (IOException ignorada) { // Ignora errores si el socket ya estaba cerrado
            // nada que hacer // Comentario indicando que no requiere acción adicional
        } // Fin del try-catch de cierre
        System.out.println("Cliente cerrado."); // Notifica por consola que el cliente se ha cerrado
    }

    public static void main(String[] args) { // Punto de entrada del programa cliente
        String host = args.length > 0 ? args[0] : "localhost"; // Toma el host del primer argumento o usa "localhost" por defecto
        int puerto = Protocolo.PUERTO_POR_DEFECTO; // Inicializa el puerto con el valor por defecto del protocolo (5050)
        if (args.length > 1) { // Si se proporcionó un segundo argumento (puerto)
            try { // Intenta convertir el argumento a entero
                puerto = Integer.parseInt(args[1]); // Parsea el número de puerto indicado por el usuario
            } catch (NumberFormatException e) { // Si el argumento no es un número válido
                System.err.println("Puerto inválido, uso el " + puerto); // Avisa por error estándar y mantiene el puerto por defecto
            } // Fin del try-catch del puerto
        } // Fin de la comprobación del argumento de puerto
        try { // Intenta pedir nombre, conectar, registrar e iniciar la partida
            String nombre = args.length > 2 ? args[2] : null; // Toma el nombre del tercer argumento si existe; si no, queda null
            if (nombre == null) { // Si no se pasó el nombre por argumentos
                System.out.print("Tu nombre: "); // Solicita el nombre al usuario sin salto de línea
                nombre = new BufferedReader(new InputStreamReader(System.in)).readLine(); // Lee el nombre desde el teclado
            } // Fin de la lectura interactiva del nombre
            Cliente cliente = new Cliente(host, puerto); // Crea el cliente y abre la conexión con el servidor
            cliente.registrar(nombre == null || nombre.isBlank() ? "Jugador" : nombre.trim()); // Envía PLAY con el nombre (o "Jugador" si está vacío)
            cliente.jugar(); // Lanza el ciclo de juego (escucha del servidor + teclado)
        } catch (IOException e) { // Captura fallos al conectar con el servidor o leer el nombre
            System.err.println("No se pudo conectar con " + host + ":" + puerto + " -> " + e.getMessage()); // Muestra el motivo de error de conexión
        } // Fin del try-catch principal
    }
}
