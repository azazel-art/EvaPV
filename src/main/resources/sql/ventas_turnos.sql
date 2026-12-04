-- @name: asegurarTablasTurnosYVentas
IF OBJECT_ID('dbo.Cortes_Caja', 'U') IS NULL
BEGIN
CREATE TABLE dbo.Cortes_Caja (
                                 id_Corte INT IDENTITY(1,1) PRIMARY KEY,
                                 id_Empleado INT NULL,
                                 folio_Corte VARCHAR(25) NOT NULL UNIQUE,
                                 nombre_Turno VARCHAR(50) NOT NULL DEFAULT 'Turno General',
                                 turno VARCHAR(50) NOT NULL DEFAULT 'Turno General',
                                 total_Cuentas INT NOT NULL DEFAULT 0,
                                 monto_Total DECIMAL(10,2) NOT NULL DEFAULT 0.00,
                                 fecha_Corte DATETIME NOT NULL DEFAULT GETDATE()
);
END
ELSE
BEGIN
    IF COL_LENGTH('dbo.Cortes_Caja', 'id_Empleado') IS NULL
BEGIN
ALTER TABLE dbo.Cortes_Caja ADD id_Empleado INT NULL;
END;

    IF COL_LENGTH('dbo.Cortes_Caja', 'folio_Corte') IS NULL
BEGIN
ALTER TABLE dbo.Cortes_Caja ADD folio_Corte VARCHAR(25) NULL;
END;

    IF COL_LENGTH('dbo.Cortes_Caja', 'nombre_Turno') IS NULL
BEGIN
ALTER TABLE dbo.Cortes_Caja ADD nombre_Turno VARCHAR(50) NOT NULL DEFAULT 'Turno General';
END;

    IF COL_LENGTH('dbo.Cortes_Caja', 'turno') IS NULL
BEGIN
ALTER TABLE dbo.Cortes_Caja ADD turno VARCHAR(50) NOT NULL DEFAULT 'Turno General';
END;

    IF COL_LENGTH('dbo.Cortes_Caja', 'total_Cuentas') IS NULL
BEGIN
ALTER TABLE dbo.Cortes_Caja ADD total_Cuentas INT NOT NULL DEFAULT 0;
END;

    IF COL_LENGTH('dbo.Cortes_Caja', 'monto_Total') IS NULL
BEGIN
ALTER TABLE dbo.Cortes_Caja ADD monto_Total DECIMAL(10,2) NOT NULL DEFAULT 0.00;
END;

    IF COL_LENGTH('dbo.Cortes_Caja', 'fecha_Corte') IS NULL
BEGIN
ALTER TABLE dbo.Cortes_Caja ADD fecha_Corte DATETIME NOT NULL DEFAULT GETDATE();
END;
END;

IF COL_LENGTH('dbo.Cuentas_Mesa', 'id_Corte') IS NULL
BEGIN
ALTER TABLE dbo.Cuentas_Mesa ADD id_Corte INT NULL;
END;

IF COL_LENGTH('dbo.Cuentas_Mesa', 'metodo_Pago') IS NULL
BEGIN
ALTER TABLE dbo.Cuentas_Mesa ADD metodo_Pago VARCHAR(30) NULL;
END;

-- @name: generarSiguienteFolioCorte
SELECT ISNULL(MAX(id_Corte), 0) + 1 AS siguiente
FROM dbo.Cortes_Caja;

-- @name: registrarCorteTurno
INSERT INTO dbo.Cortes_Caja (
    id_Empleado,
    folio_Corte,
    nombre_Turno,
    turno,
    total_Cuentas,
    monto_Total,
    fecha_Corte
)
    OUTPUT INSERTED.id_Corte
VALUES (
    COALESCE((SELECT TOP 1 id_Empleado FROM dbo.Empleados ORDER BY id_Empleado ASC), 1),
    ?,
    ?,
    ?,
    ?,
    ?,
    GETDATE()
    );

-- @name: obtenerUltimoIdCorte
SELECT SCOPE_IDENTITY() AS id_Corte;

-- @name: asociarCuentasCerradasACorte
UPDATE dbo.Cuentas_Mesa
SET id_Corte = ?
WHERE estado IN ('PAGADA', 'CERRADA')
  AND (id_Corte IS NULL OR id_Corte = 0);

-- @name: listarCortesGuardados
SELECT id_Corte,
       ISNULL(folio_Corte, 'Sin folio') AS folio_Corte,
       ISNULL(NULLIF(LTRIM(RTRIM(nombre_Turno)), ''), ISNULL(NULLIF(LTRIM(RTRIM(turno)), ''), 'Turno General')) AS nombre_Turno,
       ISNULL(total_Cuentas, 0) AS total_Cuentas,
       ISNULL(monto_Total, 0.00) AS monto_Total,
       fecha_Corte
FROM dbo.Cortes_Caja
ORDER BY id_Corte DESC;

-- @name: listarHistorialVentas
SELECT c.id_Cuenta,
       c.codigo_Cuenta,
       c.nombre_Cuenta,
       c.mesa,
       c.cantidad_Personas,
       ISNULL(t.folio_Corte, 'Sin corte') AS folio_Corte,
       ISNULL(NULLIF(LTRIM(RTRIM(t.nombre_Turno)), ''), ISNULL(NULLIF(LTRIM(RTRIM(t.turno)), ''), 'Turno Actual')) AS nombre_Turno,
       ISNULL(c.metodo_Pago, 'Efectivo') AS metodo_Pago,
       ISNULL((SELECT SUM(d.cantidad) FROM dbo.Detalle_Cuenta d WHERE d.id_Cuenta = c.id_Cuenta), 0) AS total_Articulos,
       c.total_Cuenta,
       c.estado,
       ISNULL(c.fecha_Cierre, c.fecha_Apertura) AS fecha_Registro
FROM dbo.Cuentas_Mesa c
         LEFT JOIN dbo.Cortes_Caja t ON t.id_Corte = c.id_Corte
WHERE c.estado IN ('PAGADA', 'CERRADA')
ORDER BY ISNULL(t.id_Corte, 999999) DESC, ISNULL(c.fecha_Cierre, c.fecha_Apertura) DESC;

-- @name: buscarHistorialVentas
SELECT c.id_Cuenta,
       c.codigo_Cuenta,
       c.nombre_Cuenta,
       c.mesa,
       c.cantidad_Personas,
       ISNULL(t.folio_Corte, 'Sin corte') AS folio_Corte,
       ISNULL(NULLIF(LTRIM(RTRIM(t.nombre_Turno)), ''), ISNULL(NULLIF(LTRIM(RTRIM(t.turno)), ''), 'Turno Actual')) AS nombre_Turno,
       ISNULL(c.metodo_Pago, 'Efectivo') AS metodo_Pago,
       ISNULL((SELECT SUM(d.cantidad) FROM dbo.Detalle_Cuenta d WHERE d.id_Cuenta = c.id_Cuenta), 0) AS total_Articulos,
       c.total_Cuenta,
       c.estado,
       ISNULL(c.fecha_Cierre, c.fecha_Apertura) AS fecha_Registro
FROM dbo.Cuentas_Mesa c
         LEFT JOIN dbo.Cortes_Caja t ON t.id_Corte = c.id_Corte
WHERE c.estado IN ('PAGADA', 'CERRADA')
  AND (
    LOWER(ISNULL(c.codigo_Cuenta, '')) LIKE LOWER(?)
        OR LOWER(ISNULL(c.nombre_Cuenta, '')) LIKE LOWER(?)
        OR LOWER(ISNULL(c.mesa, '')) LIKE LOWER(?)
        OR LOWER(ISNULL(t.folio_Corte, '')) LIKE LOWER(?)
        OR LOWER(ISNULL(t.nombre_Turno, '')) LIKE LOWER(?)
        OR LOWER(ISNULL(t.turno, '')) LIKE LOWER(?)
        OR CONVERT(VARCHAR(20), ISNULL(c.fecha_Cierre, c.fecha_Apertura), 120) LIKE ?
    )
ORDER BY ISNULL(t.id_Corte, 999999) DESC, ISNULL(c.fecha_Cierre, c.fecha_Apertura) DESC;

-- @name: listarArticulosVendidosPorCuenta
SELECT p.codigo_SKU,
       p.nombre,
       p.categoria,
       d.cantidad,
       d.precio_Unitario,
       d.subtotal
FROM dbo.Detalle_Cuenta d
         INNER JOIN dbo.Productos p ON p.id_Producto = d.id_Producto
WHERE d.id_Cuenta = ?
ORDER BY d.id_Detalle ASC;