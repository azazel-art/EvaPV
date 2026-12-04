-- @name: listarCuentasCerradasDelDia
SELECT id_Cuenta,
       codigo_Cuenta,
       nombre_Cuenta,
       mesa,
       cantidad_Personas,
       ISNULL(metodo_Pago, 'Efectivo') AS metodo_Pago,
       estado,
       total_Cuenta,
       fecha_Apertura,
       fecha_Cierre
FROM dbo.Cuentas_Mesa
WHERE estado IN ('PAGADA', 'CERRADA')
  AND id_Corte IS NULL
ORDER BY fecha_Cierre DESC;

-- @name: totalCuentasCerradasDelDia
SELECT COUNT(*) AS total_Cuentas,
       ISNULL(SUM(total_Cuenta), 0.00) AS monto_Total
FROM dbo.Cuentas_Mesa
WHERE estado IN ('PAGADA', 'CERRADA')
  AND id_Corte IS NULL;

-- @name: obtenerResumenTurno
SELECT
    COALESCE((
                 SELECT TOP 1 monto_Total
                 FROM dbo.Cortes_Caja
                 ORDER BY id_Corte DESC
             ), 0.00) AS fondo_Inicial,
    COALESCE((
                 SELECT SUM(total_Cuenta)
                 FROM dbo.Cuentas_Mesa
                 WHERE estado IN ('PAGADA', 'CERRADA')
                   AND id_Corte IS NULL
             ), 0.00) AS total_Ventas;

-- @name: listarCortes
SELECT
    id_Corte,
    COALESCE(fecha_Cierre, fecha_Apertura, GETDATE()) AS fecha_Corte,
    ISNULL(total_Efectivo_Fisico, 0.00) AS efectivo_Contado,
    ISNULL(diferencia, 0.00) AS diferencia
FROM dbo.Cortes_Caja
ORDER BY id_Corte DESC;

-- @name: insertarCorte
INSERT INTO dbo.Cortes_Caja (
    fondo_Inicial,
    total_Efectivo_Sistema,
    total_Efectivo_Fisico,
    diferencia,
    fecha_Cierre
)
    OUTPUT INSERTED.id_Corte
VALUES (?, ?, ?, ?, GETDATE());

-- @name: cerrarVentasDelCorte
UPDATE dbo.Cuentas_Mesa
SET id_Corte = ?
WHERE estado IN ('PAGADA', 'CERRADA')
  AND id_Corte IS NULL;