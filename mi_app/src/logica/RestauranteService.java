package src.logica;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import src.Archivos;
import src.Bebida;
import src.Buscador;
import src.Caja;
import src.Cliente;
import src.DatosRestaurante;
import src.Factura;
import src.LocalRestaurante;
import src.Mesa;
import src.Pedido;
import src.Plato;
import src.Postre;
import src.Producto;
import src.Ventas;

/** Reglas y casos de uso del restaurante. No depende de Swing ni de la consola. */
public class RestauranteService {
    private LocalRestaurante local;
    private Caja caja;
    private Ventas ventas;
    private final Buscador buscador = new Buscador();
    private final List<Producto> productos = new ArrayList<>();
    private final List<Cliente> clientes = new ArrayList<>();
    private final List<Pedido> pedidos = new ArrayList<>();
    private final List<Factura> facturas = new ArrayList<>();
    private Cliente clienteActual;
    private Pedido pedidoActual;

    public static final class ProductoInfo {
        private final int indice;
        private final String nombre;
        private final String categoria;
        private final int precio;
        private final int existencias;

        private ProductoInfo(int indice, Producto p) {
            this.indice = indice;
            this.nombre = p.getNombre();
            this.categoria = p.getCategoria();
            this.precio = p.getPrecio();
            this.existencias = p.getCantidad();
        }

        public int getIndice() { return indice; }
        public String getNombre() { return nombre; }
        public String getCategoria() { return categoria; }
        public int getPrecio() { return precio; }
        public int getExistencias() { return existencias; }
        @Override public String toString() { return nombre + " · $" + precio + " · " + existencias + " disp."; }
    }

    public RestauranteService() throws IOException, ClassNotFoundException {
        DatosRestaurante datos = Archivos.cargar();
        local = datos.getLocal() == null ? new LocalRestaurante(2, 5) : datos.getLocal();
        caja = datos.getCaja() == null ? new Caja() : datos.getCaja();
        ventas = datos.getVentas();
        agregarTodos(productos, datos.getProductos());
        agregarTodos(clientes, datos.getClientes());
        agregarTodos(pedidos, datos.getPedidos());
        agregarTodos(facturas, datos.getFacturas());
        clienteActual = datos.getClienteActual();
        pedidoActual = datos.getPedidoActual();
    }

    private static <T> void agregarTodos(List<T> destino, T[] origen) {
        if (origen != null) Collections.addAll(destino, origen);
    }

    public void guardar() throws IOException {
        Archivos.guardar(new DatosRestaurante(productos.toArray(new Producto[0]),
                clientes.toArray(new Cliente[0]), pedidos.toArray(new Pedido[0]),
                facturas.toArray(new Factura[0]), local, caja, ventas,
                clienteActual, pedidoActual));
    }

    public List<ProductoInfo> listarProductos(String consulta) {
        Producto[] resultado = consulta == null || consulta.trim().isEmpty()
                ? productos.toArray(new Producto[0])
                : buscador.buscar(productos.toArray(new Producto[0]), consulta);
        List<ProductoInfo> filas = new ArrayList<>();
        for (Producto p : resultado) filas.add(new ProductoInfo(productos.indexOf(p), p));
        return Collections.unmodifiableList(filas);
    }

    public List<ProductoInfo> listarProductosDisponibles() {
        List<ProductoInfo> resultado = new ArrayList<>();
        for (int i = 0; i < productos.size(); i++) {
            Producto p = productos.get(i);
            if (p.getCantidad() > 0) resultado.add(new ProductoInfo(i, p));
        }
        return Collections.unmodifiableList(resultado);
    }

    public void agregarProducto(String categoria, String nombre, int precio, int cantidad) {
        if (nombre == null || nombre.trim().isEmpty() || precio <= 0 || cantidad < 0) {
            throw new IllegalArgumentException("Escribe un nombre, un precio positivo y existencias desde cero.");
        }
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

    public void editarProducto(int indice, int precio, int existencias) {
        Producto producto = productoEn(indice);
        if (precio <= 0 || existencias < 0) throw new IllegalArgumentException("El precio debe ser positivo y las existencias no pueden ser negativas.");
        producto.setPrecio(precio);
        producto.setCantidad(existencias);
    }

    public void eliminarProducto(int indice) {
        Producto producto = productoEn(indice);
        if (productoEnPedido(producto.getNombre())) throw new IllegalArgumentException("No se puede eliminar un producto que está en un pedido activo.");
        productos.remove(indice);
    }

    public int getFilasMesas() { return local.getFilas(); }
    public int getColumnasMesas() { return local.getColumnas(); }
    public int getNumeroMesa(int fila, int columna) { return local.getMesa(fila, columna).getNumero(); }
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
        if (mesaTienePedido(numero)) return false;
        int fila = filaMesa(numero), columna = columnaMesa(numero);
        switch (accion) {
            case "Ocupar": return "L".equals(mesa.getEstado()) && local.ocuparMesa(fila, columna);
            case "Reservar": return local.reservarMesa(fila, columna);
            case "Liberar reserva": return mesa.cancelarReserva();
            case "Liberar": return local.liberarMesa(fila, columna);
            default: throw new IllegalArgumentException("Acción de mesa desconocida.");
        }
    }

    public void iniciarPedido(String nombre, int numeroMesa) {
        if (pedidoActual != null) throw new IllegalArgumentException("Termina o cancela el pedido actual antes de iniciar otro.");
        if (nombre == null || nombre.trim().isEmpty()) throw new IllegalArgumentException("Escribe el nombre del cliente.");
        if (productos.isEmpty()) throw new IllegalArgumentException("Primero agrega productos al inventario.");
        Mesa mesa = mesa(numeroMesa);
        if (!"L".equals(mesa.getEstado()) || !local.ocuparMesa(filaMesa(numeroMesa), columnaMesa(numeroMesa))) {
            throw new IllegalArgumentException("Esa mesa ya no está disponible.");
        }
        clienteActual = new Cliente(nombre.trim(), mesa);
        pedidoActual = new Pedido(clienteActual);
    }

    public void agregarAlPedido(int indiceProducto, int cantidad) {
        if (pedidoActual == null) throw new IllegalArgumentException("Inicia un pedido antes de agregar productos.");
        Producto elegido = productoEn(indiceProducto);
        if (cantidad < 1 || !pedidoActual.agregarDesdeMenu(productos.toArray(new Producto[0]), indiceProducto + 1, cantidad)) {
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
        clientes.add(clienteActual);
        pedidoActual = null;
        clienteActual = null;
    }

    public void cancelarPedidoActual() {
        if (pedidoActual == null) throw new IllegalArgumentException("No hay un pedido en preparación.");
        for (Producto item : pedidoActual.getItems()) {
            for (Producto producto : productos) if (producto.getNombre().equals(item.getNombre())) producto.SumarCantidad(item.getCantidad());
        }
        int numeroMesa = clienteActual.getMesa().getNumero();
        local.liberarMesa(filaMesa(numeroMesa), columnaMesa(numeroMesa));
        pedidoActual = null;
        clientes.remove(clienteActual);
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
        int numeroMesa = pedido.getCliente().getMesa().getNumero();
        local.liberarMesa(filaMesa(numeroMesa), columnaMesa(numeroMesa));
        pedidos.remove(indice);
        clientes.remove(pedido.getCliente());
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

    private Producto productoEn(int indice) {
        if (indice < 0 || indice >= productos.size()) throw new IllegalArgumentException("Selecciona un producto válido.");
        return productos.get(indice);
    }
    private boolean productoEnPedido(String nombre) {
        if (pedidoActual != null) for (Producto p : pedidoActual.getItems()) if (p.getNombre().equals(nombre)) return true;
        for (Pedido pedido : pedidos) for (Producto p : pedido.getItems()) if (p.getNombre().equals(nombre)) return true;
        return false;
    }
    private boolean mesaTienePedido(int numero) {
        if (pedidoActual != null && clienteActual.getMesa().getNumero() == numero) return true;
        for (Pedido pedido : pedidos) if (pedido.getCliente().getMesa().getNumero() == numero) return true;
        return false;
    }
    private Mesa mesa(int numero) {
        if (numero < 1 || numero > local.getFilas() * local.getColumnas()) throw new IllegalArgumentException("Selecciona una mesa válida.");
        return local.getMesa(filaMesa(numero), columnaMesa(numero));
    }
    private int filaMesa(int numero) { return (numero - 1) / local.getColumnas() + 1; }
    private int columnaMesa(int numero) { return (numero - 1) % local.getColumnas() + 1; }
}
