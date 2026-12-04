-- @name: asegurarTablaProductos
IF OBJECT_ID('dbo.Productos', 'U') IS NULL
BEGIN
CREATE TABLE dbo.Productos (
                               id_Producto INT IDENTITY(1,1) PRIMARY KEY,
                               codigo_SKU VARCHAR(50) NOT NULL UNIQUE,
                               nombre VARCHAR(120) NOT NULL,
                               categoria VARCHAR(60) NOT NULL DEFAULT 'General',
                               proveedor VARCHAR(100) NULL DEFAULT 'General',
                               unidad_Medida VARCHAR(30) NOT NULL DEFAULT 'Pza',
                               unidad VARCHAR(30) NOT NULL DEFAULT 'Pza',
                               precio_Compra DECIMAL(10,2) NOT NULL DEFAULT 0.00,
                               precio DECIMAL(10,2) NOT NULL DEFAULT 0.00,
                               precio_Venta DECIMAL(10,2) NOT NULL DEFAULT 0.00,
                               stock INT NOT NULL DEFAULT 0
);
END
ELSE
BEGIN
    IF COL_LENGTH('dbo.Productos', 'codigo_SKU') IS NULL
ALTER TABLE dbo.Productos ADD codigo_SKU VARCHAR(50) NULL;

IF COL_LENGTH('dbo.Productos', 'categoria') IS NULL
ALTER TABLE dbo.Productos ADD categoria VARCHAR(60) NOT NULL DEFAULT 'General';

IF COL_LENGTH('dbo.Productos', 'proveedor') IS NULL
ALTER TABLE dbo.Productos ADD proveedor VARCHAR(100) NULL DEFAULT 'General';

IF COL_LENGTH('dbo.Productos', 'unidad_Medida') IS NULL
ALTER TABLE dbo.Productos ADD unidad_Medida VARCHAR(30) NOT NULL DEFAULT 'Pza';

IF COL_LENGTH('dbo.Productos', 'unidad') IS NULL
ALTER TABLE dbo.Productos ADD unidad VARCHAR(30) NOT NULL DEFAULT 'Pza';

IF COL_LENGTH('dbo.Productos', 'precio_Compra') IS NULL
ALTER TABLE dbo.Productos ADD precio_Compra DECIMAL(10,2) NOT NULL DEFAULT 0.00;

IF COL_LENGTH('dbo.Productos', 'precio') IS NULL
ALTER TABLE dbo.Productos ADD precio DECIMAL(10,2) NOT NULL DEFAULT 0.00;

IF COL_LENGTH('dbo.Productos', 'precio_Venta') IS NULL
ALTER TABLE dbo.Productos ADD precio_Venta DECIMAL(10,2) NOT NULL DEFAULT 0.00;

IF COL_LENGTH('dbo.Productos', 'stock') IS NULL
ALTER TABLE dbo.Productos ADD stock INT NOT NULL DEFAULT 0;

-- Sincronizar unidad_Medida y unidad en registros existentes
EXEC('UPDATE dbo.Productos SET unidad_Medida = COALESCE(NULLIF(LTRIM(RTRIM(unidad_Medida)), ''''), NULLIF(LTRIM(RTRIM(unidad)), ''''), ''Pza'');');
EXEC('UPDATE dbo.Productos SET unidad = COALESCE(NULLIF(LTRIM(RTRIM(unidad)), ''''), NULLIF(LTRIM(RTRIM(unidad_Medida)), ''''), ''Pza'');');

    -- Sincronizar precio y precio_Venta si existen
EXEC('UPDATE dbo.Productos SET precio = ISNULL(precio_Venta, 0.00) WHERE ISNULL(precio, 0.00) = 0.00 AND ISNULL(precio_Venta, 0.00) <> 0.00;');
EXEC('UPDATE dbo.Productos SET precio_Venta = ISNULL(precio, 0.00) WHERE ISNULL(precio_Venta, 0.00) = 0.00 AND ISNULL(precio, 0.00) <> 0.00;');

    IF COL_LENGTH('dbo.Productos', 'precio_Unitario') IS NOT NULL
BEGIN
EXEC('UPDATE dbo.Productos SET precio = ISNULL(precio_Unitario, 0.00) WHERE ISNULL(precio, 0.00) = 0.00 AND ISNULL(precio_Unitario, 0.00) <> 0.00;');
EXEC('UPDATE dbo.Productos SET precio_Venta = ISNULL(precio, 0.00) WHERE ISNULL(precio_Venta, 0.00) = 0.00 AND ISNULL(precio, 0.00) <> 0.00;');
END;

    IF COL_LENGTH('dbo.Productos', 'existencias') IS NOT NULL
BEGIN
EXEC('UPDATE dbo.Productos SET stock = ISNULL(existencias, 0) WHERE ISNULL(stock, 0) = 0 AND ISNULL(existencias, 0) <> 0;');
END;
END;

-- @name: listarCategoriasExistentes
SELECT DISTINCT LTRIM(RTRIM(categoria)) AS categoria
FROM dbo.Productos
WHERE categoria IS NOT NULL
  AND LTRIM(RTRIM(categoria)) <> ''
ORDER BY categoria ASC;

-- @name: listarProductos
SELECT id_Producto,
       ISNULL(codigo_SKU, '') AS codigo_SKU,
       ISNULL(nombre, '') AS nombre,
       ISNULL(categoria, 'General') AS categoria,
       ISNULL(proveedor, 'General') AS proveedor,
       COALESCE(NULLIF(LTRIM(RTRIM(unidad_Medida)), ''), NULLIF(LTRIM(RTRIM(unidad)), ''), 'Pza') AS unidad,
       ISNULL(stock, 0) AS stock,
       ISNULL(precio_Compra, 0.00) AS precio_Compra,
       ISNULL(precio, 0.00) AS precio
FROM dbo.Productos
ORDER BY nombre ASC;

-- @name: buscarProductos
SELECT id_Producto,
       ISNULL(codigo_SKU, '') AS codigo_SKU,
       ISNULL(nombre, '') AS nombre,
       ISNULL(categoria, 'General') AS categoria,
       ISNULL(proveedor, 'General') AS proveedor,
       COALESCE(NULLIF(LTRIM(RTRIM(unidad_Medida)), ''), NULLIF(LTRIM(RTRIM(unidad)), ''), 'Pza') AS unidad,
       ISNULL(stock, 0) AS stock,
       ISNULL(precio_Compra, 0.00) AS precio_Compra,
       ISNULL(precio, 0.00) AS precio
FROM dbo.Productos
WHERE LOWER(ISNULL(codigo_SKU, '')) LIKE LOWER(?)
   OR LOWER(ISNULL(nombre, '')) LIKE LOWER(?)
   OR LOWER(ISNULL(categoria, '')) LIKE LOWER(?)
   OR LOWER(ISNULL(proveedor, '')) LIKE LOWER(?)
   OR LOWER(COALESCE(NULLIF(LTRIM(RTRIM(unidad_Medida)), ''), NULLIF(LTRIM(RTRIM(unidad)), ''), 'Pza')) LIKE LOWER(?)
ORDER BY nombre ASC;

-- @name: existeProductoPorSku
SELECT COUNT(1) AS total
FROM dbo.Productos
WHERE UPPER(LTRIM(RTRIM(ISNULL(codigo_SKU, '')))) = UPPER(LTRIM(RTRIM(?)));

-- @name: insertarProducto
INSERT INTO dbo.Productos (
    codigo_SKU,
    nombre,
    categoria,
    proveedor,
    unidad_Medida,
    unidad,
    stock,
    precio_Compra,
    precio,
    precio_Venta
)
VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?);

-- @name: actualizarStockProducto
UPDATE dbo.Productos
SET stock = ?
WHERE id_Producto = ?;