-- @name: listarProductos
SELECT id_Producto, codigo_SKU, nombre, categoria, unidad_Medida
FROM dbo.Productos
ORDER BY id_Producto DESC;

-- @name: insertarProducto
INSERT INTO dbo.Productos (codigo_SKU, nombre, categoria, unidad_Medida, costo_Unitario)
VALUES (?, ?, ?, ?, ?);