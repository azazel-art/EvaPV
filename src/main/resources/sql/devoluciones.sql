-- @name: buscarVentaPorFolio
SELECT
    id_Venta,
    fecha_Venta,
    cantidad,
    COALESCE(total, 0.00) AS total,
    metodo_Pago
FROM dbo.Ventas
WHERE CAST(id_Venta AS VARCHAR(30)) = ?;

-- @name: listarVentasRecientesParaDevolucion
SELECT TOP 50
    id_Venta,
    fecha_Venta,
    cantidad,
    COALESCE(total, 0.00) AS total,
    metodo_Pago
FROM dbo.Ventas
ORDER BY id_Venta DESC;