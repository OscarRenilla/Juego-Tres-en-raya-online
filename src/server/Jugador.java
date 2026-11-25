package server;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * Modela a un jugador conectado al servidor.
 * Almacena su nombre, su índice de plaza (0 o 1), la ficha asignada ('X' o 'O'),
 * el socket TCP de su conexión y el flujo de salida para enviarle mensajes del protocolo.
 */
public class Jugador {

    // === Atributos del jugador ===
    private final String nombre;   // Nombre con el que se registró el jugador
    private final Socket socket;   // Conexión TCP individual del jugador
    private final PrintWriter out; // Flujo de salida para enviar mensajes al cliente
    private int indice;            // Plaza asignada en la partida (0 o 1)
    private char marca;            // Ficha asignada ('X' o 'O')

    // Crea un jugador asociando su nombre, socket y canal de salida
    public Jugador(String nombre, Socket socket, PrintWriter out) {
        this.nombre = nombre;
        this.socket = socket;
        this.out = out;
    }

    // Asigna al jugador su índice en la partida y su ficha correspondiente
    public void asignar(int indice, char marca) {
        this.indice = indice;
        this.marca = marca;
    }

    /** println con autoflush: una línea = un mensaje. */
    public void enviar(String mensaje) {
        out.println(mensaje);
    }

    // Cierra el socket del jugador ignorando errores si ya estaba cerrado
    public void cerrar() {
        try {
            socket.close();
        } catch (IOException ignorada) {
            // La conexión ya estaba cerrada
        }
    }

    // === Getters ===
    public String getNombre() { return nombre; }
    public int getIndice()    { return indice; }
    public char getMarca()    { return marca; }
}
