package server; // Declara que esta clase pertenece al paquete 'server'

import common.Protocolo; // Importa las constantes del protocolo compartido
import java.io.BufferedReader; // Importa BufferedReader para leer líneas enviadas por el cliente
import java.io.IOException; // Importa IOException para capturar errores de red o desconexiones
import java.io.InputStreamReader; // Importa InputStreamReader para leer caracteres desde el socket
import java.io.OutputStreamWriter; // Importa OutputStreamWriter para escribir caracteres hacia el socket
import java.io.PrintWriter; // Importa PrintWriter para enviar líneas de respuesta al cliente
import java.net.Socket; // Importa Socket para gestionar la conexión TCP individual
import java.nio.charset.StandardCharsets; // Importa StandardCharsets para asegurar codificación UTF-8

/** Un hilo por conexión: lee las líneas del cliente y las traduce en llamadas a Partida. */
public class ManejadorJugador implements Runnable { // Clase ejecutable en un hilo independiente por cada cliente conectado
    private final Socket socket; // Socket de la conexión aceptada para este cliente
    private final Partida partida; // Referencia al monitor compartido que gestiona el estado de la partida

    public ManejadorJugador(Socket socket, Partida partida) { // Constructor que recibe el socket y la partida compartida
        this.socket = socket; // Guarda el socket del cliente
        this.partida = partida; // Guarda la referencia a la partida única del servidor
    }

    @Override // Sobrescribe el método run de la interfaz Runnable
    public void run() { // Código que ejecuta el hilo dedicado a este cliente
        Jugador jugador = null; // Referencia al objeto Jugador; será null hasta que complete el registro válido
        try (Socket s = socket) { // Try-with-resources que garantiza el cierre automático del socket al terminar el método
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8)); // Prepara el lector UTF-8 de líneas desde el cliente
            PrintWriter out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true); // Prepara el escritor UTF-8 con autoflush hacia el cliente

            // Registro: PLAY <nombre> // Fase inicial obligatoria de autenticación/registro
            if (partida.estaLlena()) { // Comprueba de antemano si ya hay 2 jugadores en la partida
                out.println(Protocolo.FULL + " Partida llena"); // Informa al cliente que la sala está llena
                return; // Finaliza el hilo (el try-with-resources cerrará el socket)
            } // Fin de la comprobación previa de aforo
            String linea = in.readLine(); // Espera y lee la primera línea enviada por el cliente
            if (linea == null) return; // Si el cliente cerró sin enviar nada, termina el hilo
            String[] p = linea.trim().split("\\s+", 2); // Divide la línea en comando y nombre (separados por espacios)
            if (!p[0].equalsIgnoreCase(Protocolo.PLAY) || p.length < 2 || p[1].isBlank()) { // Valida que empiece por PLAY y traiga un nombre no vacío
                out.println(Protocolo.DENIED + " se esperaba PLAY <nombre>"); // Rechaza el registro mal formado
                return; // Sale del hilo cerrando la conexión
            } // Fin de la validación del comando PLAY
            jugador = new Jugador(p[1].trim(), s, out); // Crea la instancia de Jugador con el nombre limpio, su socket y salida
            if (!partida.unir(jugador)) { // Intenta registrar al jugador en la partida de forma sincronizada
                out.println(Protocolo.FULL + " Partida llena"); // Si otro hilo llenó el hueco justo antes, avisa de partida llena
                jugador = null; // Anula la referencia para no intentar desconectarlo en el finally
                return; // Termina el hilo
            } // Fin del intento de unión a la partida

            // Bucle de comandos // Atiende los comandos del jugador mientras siga conectado
            while ((linea = in.readLine()) != null) { // Lee líneas del cliente hasta que cierre la conexión
                String[] c = linea.trim().split("\\s+", 2); // Divide cada línea en comando (c[0]) y posible argumento (c[1])
                String argumento = c.length > 1 ? c[1] : ""; // Extrae el argumento o cadena vacía si el comando no lleva parámetros
                switch (c[0].toUpperCase()) { // Normaliza el comando a mayúsculas y selecciona la acción
                    case Protocolo.MOVE -> partida.mover(jugador, argumento); // Si es MOVE, delega la jugada a Partida
                    case Protocolo.REMATCH -> partida.revancha(jugador); // Si es REMATCH, registra la petición de revancha
                    case Protocolo.BYE -> { return; } // Si es BYE, sale del método run (finally desconectará al jugador)
                    default -> jugador.enviar(Protocolo.DENIED + " comando desconocido"); // Cualquier otro comando recibe DENIED
                } // Fin del switch de comandos
            } // Fin del bucle de lectura de comandos
        } catch (IOException e) { // Captura errores de red o cierre inesperado del cliente
            System.out.println("[servidor] conexión cerrada: " + e.getMessage()); // Registra la desconexión en la consola del servidor
        } finally { // Se ejecuta siempre al salir del bloque try, sea por BYE, EOF o excepción
            // Pase lo que pase, avisar al rival y liberar recursos // Garantiza limpieza del estado de Partida
            if (jugador != null) { // Solo si el jugador llegó a registrarse en la partida
                partida.desconectar(jugador); // Notifica al rival (si existe) y reinicia el estado de la partida
            } // Fin de la comprobación de jugador registrado
        } // Fin del try-catch-finally
    }
}
