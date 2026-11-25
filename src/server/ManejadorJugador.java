package server;

import common.Protocolo;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Atiende la conexión de un único cliente en un hilo independiente (Runnable).
 * Gestiona el registro inicial (PLAY), lee continuamente los comandos recibidos
 * (MOVE, REMATCH, BYE) para delegarlos en Partida y garantiza la desconexión
 * y limpieza de recursos cuando el cliente sale o se pierde la conexión.
 */
public class ManejadorJugador implements Runnable {

    // === Dependencias de la conexión ===
    private final Socket socket;   // Socket TCP aceptado para este cliente
    private final Partida partida; // Monitor compartido que gestiona la partida

    // Guarda el socket del cliente y la referencia a la partida compartida
    public ManejadorJugador(Socket socket, Partida partida) {
        this.socket = socket;
        this.partida = partida;
    }

    @Override
    public void run() {
        Jugador jugador = null;

        // El try-with-resources garantiza cerrar el socket al salir del hilo
        try (Socket s = socket) {
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);

            // === Fase 1: Registro (PLAY <nombre>) ===

            // Comprobación rápida de aforo antes de esperar datos del cliente
            if (partida.estaLlena()) {
                out.println(Protocolo.FULL + " Partida llena");
                return;
            }

            // Lee la primera línea y valida que cumpla el formato "PLAY <nombre>"
            String linea = in.readLine();
            if (linea == null) return;
            String[] p = linea.trim().split("\\s+", 2);
            if (!p[0].equalsIgnoreCase(Protocolo.PLAY) || p.length < 2 || p[1].isBlank()) {
                out.println(Protocolo.DENIED + " se esperaba PLAY <nombre>");
                return;
            }

            // Crea al jugador e intenta unirlo de forma sincronizada a la partida
            jugador = new Jugador(p[1].trim(), s, out);
            if (!partida.unir(jugador)) {
                out.println(Protocolo.FULL + " Partida llena");
                jugador = null;
                return;
            }

            // === Fase 2: Bucle de comandos ===

            // Lee órdenes del cliente hasta que desconecte o envíe BYE
            while ((linea = in.readLine()) != null) {
                String[] c = linea.trim().split("\\s+", 2);
                String argumento = c.length > 1 ? c[1] : "";

                switch (c[0].toUpperCase()) {
                    case Protocolo.MOVE    -> partida.mover(jugador, argumento);
                    case Protocolo.REMATCH -> partida.revancha(jugador);
                    case Protocolo.BYE     -> { return; }
                    default                -> jugador.enviar(Protocolo.DENIED + " comando desconocido");
                }
            }
        } catch (IOException e) {
            System.out.println("[servidor] conexión cerrada: " + e.getMessage());
        } finally {
            // === Fase 3: Limpieza y aviso al rival ===
            if (jugador != null) {
                partida.desconectar(jugador);
            }
        }
    }
}
