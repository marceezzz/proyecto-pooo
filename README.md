# Proyecto POO: Ricos BBQ

## Integrantes
- Kevin Eduardo Lesmes Leiva
- Marcela Sofia Pineda Rodriguez
- Juan David Pinzon Hurtado
- Diego Andres Betancourt Garcia
- Helen Tatiana Hernandez Moreno

## Requisitos
- JDK 17 o superior.
- NetBeans opcional; el proyecto conserva la configuración Ant de NetBeans.

## Ejecución
Al ejecutar `src.Main` se abre la interfaz gráfica.

Desde la raíz del repositorio, en PowerShell, compila y ejecuta así:

```powershell
New-Item -ItemType Directory -Force build\classes | Out-Null
$archivosJava = Get-ChildItem mi_app\src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac --release 17 -d build\classes $archivosJava
java -cp build\classes src.Main
```

## Separación lógica–interfaz

- `src.interfaz` contiene Swing y los menús de presentación. Los listeners delegan las acciones.
- `src.logica.RestauranteService` contiene los casos de uso, validaciones, persistencia y coordinación del negocio.
- `src` contiene las entidades y reglas propias del modelo. `Main` solo inicia la interfaz.

La interfaz solicita datos, invoca el servicio y actualiza los componentes visuales; no modifica directamente el inventario, los pedidos, las mesas, la caja ni las facturas.

## Datos guardados
El programa guarda inventario, mesas, pedidos, facturas, caja, ventas y el pedido en curso en `datos/restaurante.dat`, relativo al directorio de ejecución. La interfaz guarda los cambios al realizarlos y vuelve a guardar al cerrar la ventana.
