USE TiendaTecnologicaByB;
GO

IF COL_LENGTH('dbo.CATEGORIA', 'Imagen_Categoria') IS NULL
BEGIN
    ALTER TABLE dbo.CATEGORIA ADD Imagen_Categoria NVARCHAR(255) NULL;
END;
GO

UPDATE dbo.CATEGORIA
SET Imagen_Categoria = CASE Nombre_Categoria
    WHEN N'Almacenamiento' THEN N'imagenes/categorias/almacenamiento.png'
    WHEN N'Laptops' THEN N'imagenes/categorias/laptops.png'
    WHEN N'Monitores' THEN N'imagenes/categorias/monitores.png'
    WHEN N'Periféricos' THEN N'imagenes/categorias/perifericos.png'
END
WHERE Imagen_Categoria IS NULL
  AND Nombre_Categoria IN (N'Almacenamiento', N'Laptops', N'Monitores', N'Periféricos');
GO
