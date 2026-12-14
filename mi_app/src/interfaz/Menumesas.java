package src.interfaz;

import java.io.IOException;
import java.util.Scanner;
import src.logica.RestauranteService;

/** Menú de consola heredado; delega las operaciones al servicio del restaurante. */
public final class Menumesas {
    private Menumesas() { }

    public static void mostrar(Scanner entrada, RestauranteService servicio) {
        int opcion = -1;
        while (opcion != 0) {
            System.out.println("\n|Cuadrícula de mesas|");
            for (int fila = 1; fila <= servicio.getFilasMesas(); fila++) {
                for (int columna = 1; columna <= servicio.getColumnasMesas(); columna++) {
                    int numero = servicio.getNumeroMesa(fila, columna);
                    System.out.print("[ " + servicio.getEstadoMesa(numero) + " ] ");
                }
                System.out.println();
            }
            System.out.println("Mesas libres: " + servicio.listarMesasLibres().size());
            System.out.println("1. Consultar mesa\n2. Ocupar mesa\n3. Liberar mesa\n4. Reservar mesa\n0. Volver");
            if (!entrada.hasNextInt()) { entrada.nextLine(); System.out.println("Opción inválida"); continue; }
            opcion = entrada.nextInt();
            if (opcion == 0) continue;
            if (opcion < 1 || opcion > 4) { System.out.println("Opción inválida"); continue; }
            System.out.print("Número de mesa: ");
            if (!entrada.hasNextInt()) { entrada.nextLine(); System.out.println("Número inválido"); continue; }
            int numero = entrada.nextInt();
            try {
                if (opcion == 1) {
                    System.out.println("Mesa " + numero + " · estado " + servicio.getEstadoMesa(numero));
                } else {
                    String accion = opcion == 2 ? "Ocupar" : opcion == 3 ? "Liberar" : "Reservar";
                    if (servicio.cambiarEstadoMesa(numero, accion)) {
                        servicio.guardar();
                        System.out.println("Estado actualizado");
                    } else System.out.println("No se pudo cambiar el estado de la mesa");
                }
            } catch (IllegalArgumentException | IOException ex) {
                System.out.println("No se pudo completar la operación: " + ex.getMessage());
            }
        }
    }
}
