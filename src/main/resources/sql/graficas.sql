-- @name: ventasPorCategoria
SELECT
    COALESCE(p.categoria, 'Sin categoría') AS categoria,
    COALESCE(SUM(v.total), 0.00) AS monto_total
FROM dbo.Ventas v
LEFT JOIN dbo.Productos p ON v.id_Producto = p.id_Producto
GROUP BY COALESCE(p.categoria, 'Sin categoría')
ORDER BY monto_total DESC;

-- @name: tendenciaIngresosPorFecha
SELECT
    CONVERT(VARCHAR(10), v.fecha_Venta, 120) AS periodo,
    COALESCE(SUM(v.total), 0.00) AS total_periodo
FROM dbo.Ventas v
GROUP BY CONVERT(VARCHAR(10), v.fecha_Venta, 120)
ORDER BY periodo ASC;
