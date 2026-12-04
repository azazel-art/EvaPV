-- @name: asegurarColumnasInventarioProducto
IF COL_LENGTH('dbo.Productos', 'stock_Disponible') IS NULL
BEGIN
ALTER TABLE dbo.Productos ADD stock_Disponible INT NOT NULL DEFAULT 50;
END;

IF COL_LENGTH('dbo.Productos', 'unidades_Por_Pack') IS NULL
BEGIN
ALTER TABLE dbo.Productos ADD unidades_Por_Pack INT NOT NULL DEFAULT 1;
END;

IF COL_LENGTH('dbo.Productos', 'tipo_Presentacion') IS NULL
BEGIN
ALTER TABLE dbo.Productos ADD tipo_Presentacion VARCHAR(30) NOT NULL DEFAULT 'Unidad';
END;

-- @name: listarProductos
SELECT id_Producto,
       codigo_SKU,
       nombre,
       categoria,
       unidad_Medida,
       costo_Unitario,
       ISNULL(stock_Disponible, 0) AS stock_Disponible,
       ISNULL(unidades_Por_Pack, 1) AS unidades_Por_Pack,
       ISNULL(tipo_Presentacion, 'Unidad') AS tipo_Presentacion
FROM dbo.Productos
ORDER BY id_Producto DESC;

-- @name: listarProductosPorCategoria
SELECT id_Producto,
       codigo_SKU,
       nombre,
       categoria,
       unidad_Medida,
       costo_Unitario,
       ISNULL(stock_Disponible, 0) AS stock_Disponible,
       ISNULL(unidades_Por_Pack, 1) AS unidades_Por_Pack,
       ISNULL(tipo_Presentacion, 'Unidad') AS tipo_Presentacion
FROM dbo.Productos
WHERE LOWER(LTRIM(RTRIM(categoria))) = LOWER(LTRIM(RTRIM(?)))
   OR LOWER(LTRIM(RTRIM(categoria))) LIKE LOWER(LTRIM(RTRIM(?)))
ORDER BY id_Producto DESC;

-- @name: insertarProducto
INSERT INTO dbo.Productos (
    codigo_SKU,
    nombre,
    categoria,
    unidad_Medida,
    costo_Unitario,
    stock_Disponible,
    unidades_Por_Pack,
    tipo_Presentacion
)
VALUES (?, ?, ?, ?, ?, ?, ?, ?);

-- @name: descontarStockProducto
UPDATE dbo.Productos
SET stock_Disponible = stock_Disponible - ?
WHERE id_Producto = ?
  AND ISNULL(stock_Disponible, 0) >= ?;