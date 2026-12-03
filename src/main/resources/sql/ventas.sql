-- @name: listarVentas
SELECT
    v.id_Venta,
    v.fecha_Venta,
    v.cantidad,
    COALESCE(v.total, 0.00) AS total,
    v.metodo_Pago
FROM dbo.Ventas v
ORDER BY v.id_Venta DESC;

-- @name: buscarVentas
SELECT
    v.id_Venta,
    v.fecha_Venta,
    v.cantidad,
    COALESCE(v.total, 0.00) AS total,
    v.metodo_Pago
FROM dbo.Ventas v
WHERE CAST(v.id_Venta AS VARCHAR(30)) LIKE ?
   OR CONVERT(VARCHAR(30), v.fecha_Venta, 120) LIKE ?
   OR LOWER(v.metodo_Pago) LIKE LOWER(?)
ORDER BY v.id_Venta DESC;