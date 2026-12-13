package src.logica;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import src.Bebida;
import src.Caja;
import src.Cliente;
import src.Factura;
import src.LocalRestaurante;
import src.Mesa;
import src.Pedido;
import src.Plato;
import src.Postre;
import src.Producto;
import src.Ventas;

/** Coordina las operaciones del restaurante sin depender de la interfaz Swing. */
public class RestauranteService {
    private final LocalRestaurante local = new LocalRestaurante(2, 5);
    private final Caja caja = new Caja();
    private final Ventas ventas = new Ventas();
    private final List<Producto> productos = new ArrayList<>();
    private final List<Pedido> pedidos = new ArrayList<>();
    private final List<Factura> facturas = new ArrayList<>();
    private Pedido pedidoActual;
    private Cliente clienteActual;

    public static final class ProductoInfo {
        private final String nombre;
        private final String categoria;
        private final int precio;
        private final int existencias;

        private ProductoInfo(Producto p) {
            nombre = p.getNombre();
            categoria = p.getCategoria();
            precio = p.getPrecio();
            existencias = p.getCantidad();
        }

        public String getNombre() { return nombre; }
        public String getCategoria() { return categoria; }
        public int getPrecio() { return precio; }
        public int getExistencias() { return existencias; }
    }

    public List<ProductoInfo> listarProductos() {
        List<ProductoInfo> resultado = new ArrayList<>();
        for (Producto p : productos) resultado.add(new ProductoInfo(p));
        return Collections.unmodifiableList(resultado);
    }

    public void agregarProducto(String categoria, String nombre, int precio, int cantidad) {
        validarProducto(nombre, precio, cantidad);
        if (buscarProducto(nombre) != null) throw new IllegalArgumentException("Ya existe un producto con ese nombre.");
        Producto producto;
        switch (categoria) {
            case "Bebida": producto = new Bebida(nombre.trim(), precio, cantidad, false); break;
            case "Bebida alcohólica": producto = new Bebida(nombre.trim(), precio, cantidad, true); break;
            case "Postre": producto = new Postre(nombre.trim(), precio, cantidad); break;
            case "Plato": producto = new Plato(nombre.trim(), precio, cantidad); break;
            default: throw new IllegalArgumentException("Selecciona una categoría válida.");
        }
        productos.add(producto);
    }

    public void editarProducto(int indice, int precio, int cantidad) {
        Producto p = productoEn(indice);
        if (precio <= 0 || cantidad < 0) throw new IllegalArgumentException("El precio debe ser positivo y las existencias no pueden ser negativas.");
        p.setPrecio(precio);
        p.setCantidad(cantidad);
    }

    public void eliminarProducto(int indice) {
        Producto p = productoEn(indice);
        if (pedidoActualContiene(p.getNombre()) || pedidoPendienteContiene(p.getNombre())) {
            throw new IllegalArgumentException("No se puede eliminar un producto que está en un pedido activo.");
        }
        productos.remove(indice);
    }

    public int getFilasMesas() { return local.getFilas(); }
    public int getColumnasMesas() { return local.getColumnas(); }
    public int getNumeroMesa(int fila, int columna) { return local.getMesa(fila, columna).getNumero(); }

    /** Devuelve L (libre), O (ocupada) o R (reservada). */
    public String getEstadoMesa(int numero) { return mesa(numero).getEstado(); }

    public List<Integer> listarMesasLibres() {
        List<Integer> resultado = new ArrayList<>();
        for (int numero = 1; numero <= local.getFilas() * local.getColumnas(); numero++) {
            if ("L".equals(getEstadoMesa(numero))) resultado.add(numero);
        }
        return Collections.unmodifiableList(resultado);
    }

    public boolean cambiarEstadoMesa(int numero, String accion) {
        Mesa mesa = mesa(numero);
        if (mesaTienePedidoPendiente(numero) || mesaTienePedidoActual(numero)) return false;
        int fila = filaMesa(numero), columna = columnaMesa(numero);
        switch (accion) {
            case "Ocupar": return "L".equals(mesa.getEstado()) && local.ocuparMesa(fila, columna);
            case "Reservar": return local.reservarMesa(fila, columna);
            case "Liberar reserva": return mesa.cancelarReserva();
            case "Liberar": return local.liberarMesa(fila, columna);
            default: throw new IllegalArgumentException("Acción de mesa desconocida.");
        }
    }

    public List<String> listarProductosDisponibles() {
        List<String> resultado = new ArrayList<>();
        for (Producto p : productos) if (p.getCantidad() > 0) resultado.add(p.getNombre());
        return Collections.unmodifiableList(resultado);
    }

    public void iniciarPedido(String nombreCliente, int numeroMesa) {
        if (pedidoActual != null) throw new IllegalArgumentException("Termina o cancela el pedido actual antes de iniciar otro.");
        if (nombreCliente == null || nombreCliente.trim().isEmpty()) throw new IllegalArgumentException("Escribe el nombre del cliente.");
        if (productos.isEmpty()) throw new IllegalArgumentException("Primero agrega productos al inventario.");
        Mesa mesa = mesa(numeroMesa);
        if (!"L".equals(mesa.getEstado()) || !local.ocuparMesa(filaMesa(numeroMesa), columnaMesa(numeroMesa))) {
            throw new IllegalArgumentException("Esa mesa ya no está disponible.");
        }
        clienteActual = new Cliente(nombreCliente.trim(), mesa);
        pedidoActual = new Pedido(clienteActual);
    }

    public void agregarAlPedido(String nombreProducto, int cantidad) {
        if (pedidoActual == null) throw new IllegalArgumentException("Inicia un pedido antes de agregar productos.");
        Producto elegido = buscarProducto(nombreProducto);
        if (elegido == null) throw new IllegalArgumentException("El producto ya no está disponible.");
        if (cantidad < 1 || !pedidoActual.agregarDesdeMenu(productos.toArray(new Producto[0]), productos.indexOf(elegido) + 1, cantidad)) {
            throw new IllegalArgumentException("No hay existencias suficientes para esa cantidad.");
        }
    }

    public String getDetallePedidoActual() {
        if (pedidoActual == null) return "Inicia un pedido para comenzar.\n";
        StringBuilder sb = new StringBuilder("Cliente: ").append(clienteActual.getNombre())
                .append("\nMesa: ").append(clienteActual.getMesa().getNumero()).append("\n\n");
        for (Producto p : pedidoActual.getItems()) sb.append(p.getNombre()).append("  ·  ").append(p.getCantidad()).append(" x $").append(p.getPrecio()).append("\n");
        return sb.append("\nTotal: $").append(pedidoActual.calcularTotal()).toString();
    }

    public void confirmarPedidoActual() {
        if (pedidoActual == null) throw new IllegalArgumentException("No hay un pedido en preparación.");
        if (pedidoActual.getItems().length == 0) throw new IllegalArgumentException("Agrega al menos un producto antes de confirmar.");
        pedidoActual.PedidoFinalizado();
        pedidos.add(pedidoActual);
        pedidoActual = null;
        clienteActual = null;
    }

    public void cancelarPedidoActual() {
        if (pedidoActual == null) throw new IllegalArgumentException("No hay un pedido en preparación.");
        for (Producto item : pedidoActual.getItems()) {
            Producto stock = buscarProducto(item.getNombre());
            if (stock != null) stock.SumarCantidad(item.getCantidad());
        }
        int numeroMesa = clienteActual.getMesa().getNumero();
        local.liberarMesa(filaMesa(numeroMesa), columnaMesa(numeroMesa));
        pedidoActual = null;
        clienteActual = null;
    }

    public List<String> listarPedidosPendientes() {
        List<String> resultado = new ArrayList<>();
        for (int i = 0; i < pedidos.size(); i++) {
            Pedido p = pedidos.get(i);
            resultado.add("Pedido " + (i + 1) + " · " + p.getCliente().getNombre() + " · Mesa " + p.getCliente().getMesa().getNumero() + " · $" + p.calcularTotal());
        }
        return Collections.unmodifiableList(resultado);
    }

    public double cobrarPedido(int indice, int metodoPago) {
        if (indice < 0 || indice >= pedidos.size()) throw new IllegalArgumentException("Selecciona un pedido pendiente de pago.");
        Pedido pedido = pedidos.get(indice);
        double total = caja.registrarVenta(pedido.calcularTotal(), metodoPago);
        if (total < 0) throw new IllegalArgumentException("No se pudo registrar el pago. Revisa el total y el método.");
        facturas.add(new Factura(pedido, metodoPago, caja.getPedidosAtendidos(), total));
        for (Producto p : pedido.getItems()) ventas.registrar(p.getNombre(), p.getCantidad());
        Mesa mesa = pedido.getCliente().getMesa();
        if (mesa != null) local.liberarMesa(filaMesa(mesa.getNumero()), columnaMesa(mesa.getNumero()));
        pedidos.remove(indice);
        return total;
    }

    public String getResumenCaja() { return caja.resumen(); }

    public String getReporteFacturas() {
        if (facturas.isEmpty()) return "Aún no se han registrado facturas.";
        StringBuilder sb = new StringBuilder("FACTURAS\n==============================\n\n");
        for (Factura f : facturas) {
            sb.append("Factura #").append(f.getNumeroFactura()).append("\n")
                    .append(f.getPedido().getCliente().getNombre()).append(" · Mesa ")
                    .append(f.getPedido().getCliente().getMesa().getNumero()).append("\n");
            for (Producto p : f.getPedido().getItems()) sb.append("  ").append(p.getCantidad()).append(" x ").append(p.getNombre()).append(" — $").append(p.CalcularTotal()).append("\n");
            sb.append("Pago: ").append(f.getMetodo()).append("\nTotal: $").append(String.format("%.0f", f.getTotal())).append("\n\n");
        }
        return sb.toString();
    }

    public String getReporteVentas() {
        StringBuilder sb = new StringBuilder("PRODUCTOS MÁS VENDIDOS\n==============================\n\n");
        List<Map.Entry<String, Integer>> lista = ventas.masVendidos();
        if (lista.isEmpty()) return sb.append("Aún no se han vendido productos.").toString();
        for (Map.Entry<String, Integer> e : lista) sb.append(e.getKey()).append("  ·  ").append(e.getValue()).append(" unidades\n");
        return sb.toString();
    }

    public boolean hayPedidoActual() { return pedidoActual != null; }
    public int getCantidadPedidosPendientes() { return pedidos.size(); }
    public int getCantidadProductos() { return productos.size(); }

    private Producto productoEn(int indice) {
        if (indice < 0 || indice >= productos.size()) throw new IllegalArgumentException("Selecciona un producto válido.");
        return productos.get(indice);
    }

    private void validarProducto(String nombre, int precio, int cantidad) {
        if (nombre == null || nombre.trim().isEmpty() || precio <= 0 || cantidad < 0) {
            throw new IllegalArgumentException("Escribe un nombre, un precio positivo y existencias desde cero.");
        }
    }

    private Producto buscarProducto(String nombre) {
        if (nombre == null) return null;
        for (Producto p : productos) if (p.getNombre().equalsIgnoreCase(nombre)) return p;
        return null;
    }

    private boolean pedidoActualContiene(String nombre) {
        if (pedidoActual == null) return false;
        for (Producto p : pedidoActual.getItems()) if (p.getNombre().equalsIgnoreCase(nombre)) return true;
        return false;
    }

    private boolean pedidoPendienteContiene(String nombre) {
        for (Pedido pedido : pedidos) for (Producto p : pedido.getItems()) if (p.getNombre().equalsIgnoreCase(nombre)) return true;
        return false;
    }

    private boolean mesaTienePedidoActual(int numero) { return pedidoActual != null && clienteActual.getMesa().getNumero() == numero; }
    private boolean mesaTienePedidoPendiente(int numero) {
        for (Pedido p : pedidos) if (p.getCliente().getMesa().getNumero() == numero) return true;
        return false;
    }

    private Mesa mesa(int numero) {
        if (numero < 1 || numero > local.getFilas() * local.getColumnas()) throw new IllegalArgumentException("Selecciona una mesa válida.");
        return local.getMesa(filaMesa(numero), columnaMesa(numero));
    }
    private int filaMesa(int numero) { return (numero - 1) / local.getColumnas() + 1; }
    private int columnaMesa(int numero) { return (numero - 1) % local.getColumnas() + 1; }
}
