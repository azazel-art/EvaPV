-- @name: listarInventario
SELECT
    a.id_Almacen_Registro,
    COALESCE(p.codigo_SKU, CAST(p.id_Producto AS VARCHAR(40))) AS codigo,
    p.nombre AS producto,
    a.stock_Actual,
    a.stock_Minimo,
    p.costo_Unitario,
    ar.nombre_Area
FROM dbo.Almacen a
INNER JOIN dbo.Productos p ON a.id_Producto = p.id_Producto
LEFT JOIN dbo.Areas ar ON a.id_Area = ar.id_Area
ORDER BY p.nombre ASC;

-- @name: buscarIdProductoPorCodigoONombre
SELECT TOP 1
    id_Producto,
    costo_Unitario
FROM dbo.Productos
WHERE codigo_SKU = ?
   OR LOWER(nombre) LIKE LOWER(?);

-- @name: actualizarStockAlmacen
UPDATE dbo.Almacen
SET stock_Actual = stock_Actual + ?
WHERE id_Producto = ?;

-- @name: insertarStockAlmacen
INSERT INTO dbo.Almacen (
    id_Producto,
    id_Area,
    descripcion,
    stock_Actual,
    stock_Minimo
)
VALUES (?, ?, ?, ?, ?);