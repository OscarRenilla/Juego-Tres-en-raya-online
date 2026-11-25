package server; // Declara que esta clase pertenece al paquete 'server'

import java.io.IOException; // Importa IOException para manejar posibles errores al cerrar el socket
import java.io.PrintWriter; // Importa PrintWriter para enviar mensajes de texto al cliente
import java.net.Socket; // Importa Socket para representar y cerrar la conexión del jugador

/** Un jugador conectado: nombre, marca (X/O) y su canal de salida. */
public class Jugador { // Define la clase 'Jugador' que representa a un cliente conectado en el servidor
    private final String nombre; // Nombre elegido por el jugador al registrarse
    private final Socket socket; // Socket TCP asociado a este jugador
    private final PrintWriter out; // Flujo de salida para enviar líneas al cliente
    private int indice; // Posición del jugador en la partida (0 o 1)
    private char marca; // Ficha asignada en la partida ('X' o 'O')

    public Jugador(String nombre, Socket socket, PrintWriter out) { // Constructor del jugador con su nombre y canales de red
        this.nombre = nombre; // Guarda el nombre del jugador
        this.socket = socket; // Guarda la referencia al socket de la conexión
        this.out = out; // Guarda el escritor usado para enviar mensajes al cliente
    }

    public void asignar(int indice, char marca) { // Asigna el hueco (0 o 1) y la ficha ('X' u 'O') al entrar en la partida
        this.indice = indice; // Almacena el índice del jugador dentro del array de la partida
        this.marca = marca; // Almacena el carácter de su marca
    }

    /** println con autoflush: una línea = un mensaje. */
    public void enviar(String mensaje) { // Envía un mensaje del protocolo al cliente
        out.println(mensaje); // Escribe la línea y la vacía inmediatamente gracias al autoflush del PrintWriter
    }

    public void cerrar() { // Cierra el socket del jugador (por ejemplo, cuando el rival abandona)
        try { // Bloque try para intentar el cierre del socket
            socket.close(); // Cierra la conexión TCP del jugador
        } catch (IOException ignorada) { // Captura la excepción si ocurre algún error al cerrar
            // ya estaba cerrado // Se ignora porque el objetivo es simplemente asegurar el cierre
        } // Fin del bloque try-catch
    }

    public String getNombre() { return nombre; } // Devuelve el nombre del jugador
    public int getIndice() { return indice; } // Devuelve el índice (0 o 1) del jugador en la partida
    public char getMarca() { return marca; } // Devuelve la marca ('X' o 'O') asignada al jugador
}
