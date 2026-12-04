-- @name: ventasPorDia
SELECT CONVERT(VARCHAR(10), ISNULL(fecha_Cierre, fecha_Apertura), 23) AS etiqueta,
       ISNULL(SUM(total_Cuenta), 0.00) AS valor
FROM dbo.Cuentas_Mesa
WHERE estado = 'CERRADA'
GROUP BY CONVERT(VARCHAR(10), ISNULL(fecha_Cierre, fecha_Apertura), 23)
ORDER BY etiqueta ASC;

-- @name: productosMasVendidos
SELECT TOP 8 p.nombre AS etiqueta,
    ISNULL(SUM(d.cantidad), 0) AS valor
FROM dbo.Detalle_Cuenta d
         INNER JOIN dbo.Productos p ON p.id_Producto = d.id_Producto
         INNER JOIN dbo.Cuentas_Mesa c ON c.id_Cuenta = d.id_Cuenta
WHERE c.estado = 'CERRADA'
GROUP BY p.nombre
ORDER BY valor DESC, p.nombre ASC;

-- @name: ventasPorHora
SELECT RIGHT('0' + CAST(DATEPART(HOUR, ISNULL(fecha_Cierre, fecha_Apertura)) AS VARCHAR(2)), 2) + ':00' AS etiqueta,
    ISNULL(SUM(total_Cuenta), 0.00) AS valor
FROM dbo.Cuentas_Mesa
WHERE estado = 'CERRADA'
GROUP BY DATEPART(HOUR, ISNULL(fecha_Cierre, fecha_Apertura))
ORDER BY DATEPART(HOUR, ISNULL(fecha_Cierre, fecha_Apertura)) ASC;

-- @name: ingresosPorCategoria
SELECT ISNULL(p.categoria, 'General') AS etiqueta,
       ISNULL(SUM(d.subtotal), 0.00) AS valor
FROM dbo.Detalle_Cuenta d
         INNER JOIN dbo.Productos p ON p.id_Producto = d.id_Producto
         INNER JOIN dbo.Cuentas_Mesa c ON c.id_Cuenta = d.id_Cuenta
WHERE c.estado = 'CERRADA'
GROUP BY ISNULL(p.categoria, 'General')
ORDER BY valor DESC, etiqueta ASC;