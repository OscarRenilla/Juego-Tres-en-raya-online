package server;

import common.Protocolo;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * Punto de entrada del servidor del juego Tres en Raya online.
 * Abre un ServerSocket en el puerto indicado (o el puerto por defecto), mantiene una única
 * instancia compartida de Partida y lanza un hilo con ManejadorJugador por cada cliente
 * que se conecta.
 *
 * Uso: Servidor [puerto]
 */
public class Servidor {

    public static void main(String[] args) {
        // Usa el puerto por defecto (5050) salvo que se indique uno válido por argumento
        int puerto = Protocolo.PUERTO_POR_DEFECTO;
        if (args.length > 0) {
            try {
                puerto = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Puerto inválido, uso el " + puerto);
            }
        }

        // Crea el monitor compartido de la partida única del servidor
        Partida partida = new Partida();

        // Abre el socket servidor y lanza un hilo independiente por cada cliente conectado
        try (ServerSocket servidor = new ServerSocket(puerto)) {
            System.out.println("[servidor] escuchando en el puerto " + puerto);
            while (true) {
                Socket socket = servidor.accept();
                System.out.println("[servidor] conexión desde " + socket.getRemoteSocketAddress());
                new Thread(new ManejadorJugador(socket, partida)).start();
            }
        } catch (IOException e) {
            System.err.println("[servidor] error: " + e.getMessage());
        }
    }
}
