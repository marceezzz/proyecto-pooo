# proyecto-poo
|INTEGRANTES|
- Kevin Eduardo Lesmes Leiva
- Marcela Sofia Pineda Rodriguez
- Juan David Pinzon Hurtado
- Diego Andres Betancourt Garcia
- Helen Tatiana Hernandez Moreno

|INSTRUCCIONES PARA CORRER EL PROGRAMA|
Instalar el JKD en su ultima versión, luego descargar los archivos del repositorio, se recomienda compilarlos y ejecutarlos en un IDE

## Separación lógica–interfaz

- `src.interfaz.InterfazRestaurante` contiene los componentes Swing y adapta las acciones del usuario a llamadas al servicio.
- `src.logica.RestauranteService` centraliza las operaciones del restaurante y coordina las clases del modelo.
- `src.Main` solamente inicia la interfaz.

La interfaz no manipula directamente productos, pedidos, mesas, caja ni facturas. Para agregar reglas del negocio, deben implementarse en `RestauranteService` o en las clases del modelo, no en los listeners o en la ventana.
