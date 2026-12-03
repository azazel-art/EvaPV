-- @name: obtenerResumenTurno
SELECT
    COALESCE((
                 SELECT TOP 1 fondo_Inicial
                 FROM dbo.Cortes_Caja
                 ORDER BY id_Corte DESC
             ), 0.00) AS fondo_Inicial,
    COALESCE((
                 SELECT SUM(total)
                 FROM dbo.Ventas
                 WHERE LOWER(metodo_Pago) = 'efectivo'
                   AND fecha_Venta > COALESCE((
                                                  SELECT MAX(COALESCE(fecha_Cierre, fecha_Apertura))
                                                  FROM dbo.Cortes_Caja
                                              ), '1900-01-01')
             ), 0.00) AS total_Ventas;

-- @name: listarCortes
SELECT
    id_Corte,
    COALESCE(fecha_Cierre, fecha_Apertura) AS fecha_Corte,
    total_Efectivo_Fisico,
    COALESCE(diferencia, 0.00) AS diferencia
FROM dbo.Cortes_Caja
ORDER BY id_Corte DESC;

-- @name: insertarCorte
INSERT INTO dbo.Cortes_Caja (
    id_Empleado,
    turno,
    fecha_Apertura,
    fecha_Cierre,
    fondo_Inicial,
    total_Efectivo_Sistema,
    total_Efectivo_Fisico,
    total_Tarjeta,
    total_Transferencia
)
    OUTPUT INSERTED.id_Corte
VALUES (?, ?, GETDATE(), GETDATE(), ?, ?, ?, 0.00, 0.00);