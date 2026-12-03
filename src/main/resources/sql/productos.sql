-- @name: listarProductos
SELECT id_Producto, codigo_SKU, nombre, categoria, unidad_Medida, costo_Unitario
FROM dbo.Productos
ORDER BY id_Producto DESC;

-- @name: listarProductosPorCategoria
SELECT id_Producto, codigo_SKU, nombre, categoria, unidad_Medida, costo_Unitario
FROM dbo.Productos
WHERE LOWER(LTRIM(RTRIM(categoria))) = LOWER(LTRIM(RTRIM(?)))
   OR LOWER(LTRIM(RTRIM(categoria))) LIKE LOWER(LTRIM(RTRIM(?)))
ORDER BY id_Producto DESC;

-- @name: insertarProducto
INSERT INTO dbo.Productos (codigo_SKU, nombre, categoria, unidad_Medida, costo_Unitario)
VALUES (?, ?, ?, ?, ?);