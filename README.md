# EvaPV — Motor Transaccional en Rust (Restaurante Basílico)

Módulo central de Punto de Venta, Control de Inventario y Corte de Caja de **EvaPV** migrado de Java a **Rust** utilizando exclusivamente la biblioteca estándar (`std`).

## Estructura del Proyecto
- `src/main.rs`: Interfaz interactiva de consola (CLI), simulación automática y suite de pruebas unitarias.
- `src/models.rs`: Entidades del dominio (`Producto`, `CuentaMesa`, `CorteCaja`, `Devolucion`) y manejo estricto de errores (`ErrorPOS`).
- `src/services.rs`: Lógica de negocio para apertura de cuentas (`CTA-XXXX`), descuento de inventario por unidad o pack, cobros, devoluciones y cortes de turno (`CRT-XXXX`).
- `src/analytics.rs`: Cálculo de productos más vendidos, ingresos por categoría y gráficas en consola.

## Ejecución y Pruebas
```bash
# Ejecutar pruebas unitarias
cargo test

# Ejecutar el sistema interactivo (Opción 9 ejecuta la simulación completa)
cargo run
