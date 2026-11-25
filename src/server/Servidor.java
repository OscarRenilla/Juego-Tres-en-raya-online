package server; // Declara que esta clase pertenece al paquete 'server'

import common.Protocolo; // Importa Protocolo para usar el puerto por defecto
import java.io.IOException; // Importa IOException para capturar errores al abrir o aceptar conexiones
import java.net.ServerSocket; // Importa ServerSocket para escuchar conexiones TCP entrantes
import java.net.Socket; // Importa Socket para representar cada conexión de cliente aceptada

/** Arranca el servidor: acepta conexiones y lanza un hilo por cada una. Uso: Servidor [puerto] */
public class Servidor { // Clase principal que pone en marcha el servidor del tres en raya
    public static void main(String[] args) { // Punto de entrada del servidor
        int puerto = Protocolo.PUERTO_POR_DEFECTO; // Inicializa el puerto con el valor por defecto (5050)
        if (args.length > 0) { // Si se pasó un argumento en línea de comandos
            try { // Intenta convertir el argumento recibido en un número entero
                puerto = Integer.parseInt(args[0]); // Asigna el puerto personalizado indicado
            } catch (NumberFormatException e) { // Si el argumento no es un número válido
                System.err.println("Puerto inválido, uso el " + puerto); // Informa por salida de error y mantiene el puerto por defecto
            } // Fin del try-catch de validación de puerto
        } // Fin de la comprobación de argumentos

        Partida partida = new Partida(); // Crea la única instancia compartida de Partida (monitor)
        try (ServerSocket servidor = new ServerSocket(puerto)) { // Abre el socket servidor en el puerto elegido (se cierra automáticamente al salir)
            System.out.println("[servidor] escuchando en el puerto " + puerto); // Muestra por consola que el servidor está listo
            while (true) { // Bucle infinito para aceptar clientes continuamente
                Socket socket = servidor.accept(); // Bloquea hasta que llega una conexión TCP de un cliente y la devuelve
                System.out.println("[servidor] conexión desde " + socket.getRemoteSocketAddress()); // Imprime la IP y puerto remoto del cliente conectado
                new Thread(new ManejadorJugador(socket, partida)).start(); // Crea y arranca un hilo nuevo para atender a ese cliente
            } // Fin del bucle de aceptación de conexiones
        } catch (IOException e) { // Captura errores al abrir el puerto o durante accept()
            System.err.println("[servidor] error: " + e.getMessage()); // Muestra el mensaje de error en la consola de errores
        } // Fin del try-catch del servidor
    }
}
