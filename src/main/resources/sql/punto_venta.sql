-- @name: buscarProductoPorCodigoONombre
SELECT TOP 1
    id_Producto,
    COALESCE(codigo_SKU, CAST(id_Producto AS VARCHAR(40))) AS codigo,
    nombre,
    costo_Unitario
FROM dbo.Productos
WHERE codigo_SKU = ?
   OR LOWER(nombre) LIKE LOWER(?);

-- @name: insertarVenta
INSERT INTO dbo.Ventas (
    id_Empleado,
    id_Area,
    id_Producto,
    cantidad,
    precio_Unitario,
    total,
    metodo_Pago,
    fecha_Venta
)
VALUES (?, ?, ?, ?, ?, ?, ?, GETDATE());