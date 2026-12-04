-- @name: inicializarTablasCuentas
IF OBJECT_ID('dbo.Cuentas_Mesa', 'U') IS NULL
BEGIN
CREATE TABLE dbo.Cuentas_Mesa (
                                  id_Cuenta INT IDENTITY(1,1) PRIMARY KEY,
                                  codigo_Cuenta VARCHAR(20) NOT NULL UNIQUE,
                                  nombre_Cuenta VARCHAR(100) NOT NULL,
                                  cantidad_Personas INT NOT NULL DEFAULT 1,
                                  mesa VARCHAR(30) NOT NULL,
                                  estado VARCHAR(20) NOT NULL DEFAULT 'ABIERTA',
                                  metodo_Pago VARCHAR(30) NULL,
                                  total_Cuenta DECIMAL(10,2) NOT NULL DEFAULT 0.00,
                                  fecha_Apertura DATETIME NOT NULL DEFAULT GETDATE(),
                                  fecha_Cierre DATETIME NULL,
                                  id_Corte INT NULL
);
END
ELSE
BEGIN
    IF COL_LENGTH('dbo.Cuentas_Mesa', 'metodo_Pago') IS NULL
BEGIN
ALTER TABLE dbo.Cuentas_Mesa ADD metodo_Pago VARCHAR(30) NULL;
END;

    IF COL_LENGTH('dbo.Cuentas_Mesa', 'id_Corte') IS NULL
BEGIN
ALTER TABLE dbo.Cuentas_Mesa ADD id_Corte INT NULL;
END;
END;

IF OBJECT_ID('dbo.Detalle_Cuenta', 'U') IS NULL
BEGIN
CREATE TABLE dbo.Detalle_Cuenta (
                                    id_Detalle INT IDENTITY(1,1) PRIMARY KEY,
                                    id_Cuenta INT NOT NULL,
                                    id_Producto INT NOT NULL,
                                    cantidad INT NOT NULL,
                                    precio_Unitario DECIMAL(10,2) NOT NULL,
                                    subtotal DECIMAL(10,2) NOT NULL,
                                    CONSTRAINT FK_DetalleCuenta_Cuenta FOREIGN KEY (id_Cuenta) REFERENCES dbo.Cuentas_Mesa(id_Cuenta),
                                    CONSTRAINT FK_DetalleCuenta_Producto FOREIGN KEY (id_Producto) REFERENCES dbo.Productos(id_Producto)
);
END;

-- @name: obtenerSiguienteCodigoCuenta
SELECT ISNULL(MAX(id_Cuenta), 0) + 1 AS siguiente
FROM dbo.Cuentas_Mesa;

-- @name: listarCuentasAbiertas
SELECT c.id_Cuenta,
       c.codigo_Cuenta,
       c.nombre_Cuenta,
       c.cantidad_Personas,
       c.mesa,
       c.estado,
       ISNULL((SELECT SUM(d.subtotal) FROM dbo.Detalle_Cuenta d WHERE d.id_Cuenta = c.id_Cuenta), 0.00) AS total_Calculado,
       c.fecha_Apertura
FROM dbo.Cuentas_Mesa c
WHERE c.estado = 'ABIERTA'
ORDER BY c.id_Cuenta DESC;

-- @name: insertarCuenta
INSERT INTO dbo.Cuentas_Mesa (codigo_Cuenta, nombre_Cuenta, cantidad_Personas, mesa, estado, total_Cuenta)
VALUES (?, ?, ?, ?, 'ABIERTA', 0.00);

-- @name: buscarCuentaPorCodigo
SELECT id_Cuenta, codigo_Cuenta, nombre_Cuenta, cantidad_Personas, mesa, estado, total_Cuenta
FROM dbo.Cuentas_Mesa
WHERE codigo_Cuenta = ?;

-- @name: listarDetalleCuenta
SELECT d.id_Detalle,
       d.id_Producto,
       p.codigo_SKU,
       p.nombre,
       d.cantidad,
       d.precio_Unitario,
       d.subtotal
FROM dbo.Detalle_Cuenta d
         INNER JOIN dbo.Productos p ON p.id_Producto = d.id_Producto
WHERE d.id_Cuenta = ?
ORDER BY d.id_Detalle ASC;

-- @name: agregarConsumoACuenta
INSERT INTO dbo.Detalle_Cuenta (id_Cuenta, id_Producto, cantidad, precio_Unitario, subtotal)
VALUES (?, ?, ?, ?, ?);

-- @name: eliminarDetalleCuenta
DELETE FROM dbo.Detalle_Cuenta
WHERE id_Detalle = ?;

-- @name: pagarCuenta
UPDATE dbo.Cuentas_Mesa
SET estado = 'PAGADA',
    metodo_Pago = ?,
    total_Cuenta = ?,
    fecha_Cierre = GETDATE()
WHERE id_Cuenta = ?;

-- @name: cerrarCuenta
UPDATE dbo.Cuentas_Mesa
SET estado = 'CERRADA',
    metodo_Pago = COALESCE(metodo_Pago, 'Efectivo'),
    total_Cuenta = ?,
    fecha_Cierre = GETDATE()
WHERE id_Cuenta = ?;

-- @name: cancelarCuenta
UPDATE dbo.Cuentas_Mesa
SET estado = 'CANCELADA',
    fecha_Cierre = GETDATE()
WHERE id_Cuenta = ?;