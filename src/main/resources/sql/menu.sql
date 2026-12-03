-- @name: listarElementosMenu
SELECT
    id_Producto,
    COALESCE(codigo_SKU, '') AS codigo_SKU,
    nombre,
    categoria,
    costo_Unitario,
    unidad_Medida
FROM dbo.Productos
ORDER BY id_Producto DESC;

-- @name: insertarElementoMenu
INSERT INTO dbo.Productos (
    codigo_SKU,
    nombre,
    categoria,
    unidad_Medida,
    costo_Unitario
)
VALUES (?, ?, ?, ?, ?);