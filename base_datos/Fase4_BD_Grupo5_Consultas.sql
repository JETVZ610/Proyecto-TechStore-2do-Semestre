-- Proyecto Integrador - Fase 4 - Bases de Datos
-- Bit&Byte - Grupo 5 - Paralelo "A"
-- Integrantes: José Estévez, Paco Choez, Cristian Vilca

USE TiendaTecnologicaByB;
Go

--																		CONSULTAS QUE RESPONDEN A NECESIDADES DEL NEGOCIO

	-- Consulta 1:
		-- Necesidad: Identificar los productos activos cuyo stock es igual o inferior al stock mínimo y necesitan reabastecimiento.

SELECT ID_Producto, Nombre_Producto, Stock, Stock_Minimo, Estado_Producto
FROM PRODUCTO
WHERE Stock <= Stock_Minimo
    AND Estado_Producto = N'Activo'
ORDER BY Stock, ID_Producto;


	-- Consulta 2:
		-- Necesidad: Identificar los productos con mayor cantidad de unidades vendidas y el valor generado durante un período determinado (noviembre de 2026), sin incluir pedidos cancelados.
		-- Los importes se muestran sin IVA.
		-- El total del período se obtiene sumando los importes agrupados de cada producto.

SELECT dv.ID_Producto, pr.Nombre_Producto,
       SUM(dv.Cantidad) AS Unidades_Vendidas,
       SUM(dv.Cantidad * dv.Precio_Unitario_Venta) AS Valor_Ventas,
       SUM(SUM(dv.Cantidad * dv.Precio_Unitario_Venta)) OVER () AS Total_Periodo_Sin_IVA
FROM DETALLE_VENTA AS dv
INNER JOIN PRODUCTO AS pr
	ON dv.ID_Producto = pr.ID_Producto
INNER JOIN VENTA AS v
	ON dv.ID_Venta = v.ID_Venta
LEFT JOIN PEDIDO AS p
	ON v.ID_Venta = p.ID_Venta
WHERE v.Fecha_Venta >= '2026-11-01' AND v.Fecha_Venta < '2026-12-01' AND (p.ID_Venta IS NULL OR p.Estado_Pedido <> N'Cancelado')
GROUP BY dv.ID_Producto, pr.Nombre_Producto
ORDER BY Unidades_Vendidas DESC, dv.ID_Producto;


	-- Consulta 3:
		-- Necesidad: Consultar los pedidos que todavía no son entregados al cliente.

SELECT ID_Venta, ID_Persona_ClienteOnline, Estado_Pedido, ID_Ciudad_Envio
FROM PEDIDO
WHERE Estado_Pedido IN (N'Empaquetándose', N'En camino')
ORDER BY Estado_Pedido, ID_Venta;


	-- Consulta 4:
		-- Necesidad: Consultar los pagos realizados durante un período determinado (noviembre de 2026) y verificar si fueron reembolsados.

SELECT ID_Pago, ID_Venta, Fecha_Pago, Monto, Estado_Pago, Fecha_Reembolso
FROM PAGO
WHERE Fecha_Pago >= '2026-11-01' AND Fecha_Pago < '2026-12-01'
ORDER BY Fecha_Pago, ID_Pago;


	-- Consulta 5:
		-- Necesidad: Consultar qué proveedores pueden suministrar cada producto y el precio de compra que ofrecen.

SELECT RUC_Proveedor, ID_Producto, Precio_Compra_Ofrecido
FROM SUMINISTRA
ORDER BY ID_Producto, Precio_Compra_Ofrecido, RUC_Proveedor;


	-- Consulta 6:
		-- Necesidad: Consultar las compras realizadas a proveedores durante un período determinado (octubre de 2026).

SELECT ID_Compra, Fecha_Compra, RUC_Proveedor, ID_Persona_Empleado, ID_IVA
FROM COMPRA
WHERE Fecha_Compra >= '2026-10-01' AND Fecha_Compra < '2026-11-01'
ORDER BY Fecha_Compra, ID_Compra;

--																						CONSULTAS CON JOIN


	-- Consulta 7:
		-- Necesidad: Consultar las personas registradas junto con la ciudad y provincia de su dirección principal.

SELECT p.ID_Persona, p.Nombres, p.Apellidos, c.Nombre_Ciudad, c.Provincia
FROM PERSONA AS p
INNER JOIN CIUDAD AS c
	ON p.ID_Ciudad = c.ID_Ciudad
ORDER BY p.ID_Persona;


	-- Consulta 8:
		-- Necesidad: Identificar los productos más vendidos por categoría y marca, excluyendo los pedidos cancelados.
		-- Incluye ventas presenciales y pedidos no cancelados de todo el historial.

SELECT c.Nombre_Categoria, m.Nombre_Marca, pr.ID_Producto, pr.Nombre_Producto,
       SUM(dv.Cantidad) AS Unidades_Vendidas,
       SUM(dv.Cantidad * dv.Precio_Unitario_Venta) AS Valor_Ventas_Sin_IVA
FROM DETALLE_VENTA AS dv
INNER JOIN PRODUCTO AS pr
	ON dv.ID_Producto = pr.ID_Producto
INNER JOIN CATEGORIA AS c
	ON pr.ID_Categoria = c.ID_Categoria
INNER JOIN MARCA AS m
	ON pr.ID_Marca = m.ID_Marca
LEFT JOIN PEDIDO AS p
	ON dv.ID_Venta = p.ID_Venta
WHERE p.ID_Venta IS NULL OR p.Estado_Pedido <> N'Cancelado'
GROUP BY c.ID_Categoria, c.Nombre_Categoria, m.ID_Marca, m.Nombre_Marca,
         pr.ID_Producto, pr.Nombre_Producto
ORDER BY c.Nombre_Categoria, Unidades_Vendidas DESC, m.Nombre_Marca, pr.ID_Producto;


	-- Consulta 9:
		-- Necesidad: Consultar las compras por proveedor en un período determinado, incluyendo productos, cantidades y precios históricos.
		-- Período de octubre a diciembre de 2026; se utilizan precios históricos de compra.

SELECT pr.Razon_Social, c.ID_Compra, c.Fecha_Compra, p.Nombre_Producto,
       dc.Cantidad, dc.Precio_Unitario_Compra,
       dc.Cantidad * dc.Precio_Unitario_Compra AS Subtotal_Linea
FROM COMPRA AS c
INNER JOIN PROVEEDOR AS pr
	ON c.RUC_Proveedor = pr.RUC
INNER JOIN DETALLE_COMPRA AS dc
	ON c.ID_Compra = dc.ID_Compra
INNER JOIN PRODUCTO AS p
	ON dc.ID_Producto = p.ID_Producto
WHERE c.Fecha_Compra >= '2026-10-01'
    AND c.Fecha_Compra < '2027-01-01'
ORDER BY pr.Razon_Social, c.Fecha_Compra, c.ID_Compra, dc.Nro_Linea;


	-- Consulta 10:
		-- Necesidad: Consultar las facturas de un cliente, con sus subtotales, IVA y totales, tanto de pedidos online como de ventas presenciales.
		-- Se conserva la factura histórica aunque el pago haya sido reembolsado.

WITH Subtotales AS (
    SELECT ID_Venta,
           CAST(SUM(Cantidad * Precio_Unitario_Venta) AS DECIMAL(18,2)) AS Subtotal
    FROM DETALLE_VENTA
    GROUP BY ID_Venta
)
SELECT f.ID_Factura, v.ID_Venta, f.Fecha_Emision,
       per.Nombres, per.Apellidos,
       CASE WHEN pe.ID_Venta IS NOT NULL THEN N'Online'
            ELSE N'Presencial' END AS Modalidad,
       s.Subtotal, t.Porcentaje AS Porcentaje_IVA,
       CAST(ROUND(s.Subtotal * t.Porcentaje / 100.0, 2) AS DECIMAL(18,2)) AS Valor_IVA,
       CAST(s.Subtotal + ROUND(s.Subtotal * t.Porcentaje / 100.0, 2)
            AS DECIMAL(18,2)) AS Total_Factura,
       pa.Estado_Pago
FROM FACTURA AS f
INNER JOIN VENTA AS v
	ON f.ID_Venta = v.ID_Venta
INNER JOIN TASA_IVA AS t
	ON f.ID_IVA = t.ID_IVA
INNER JOIN Subtotales AS s
	ON v.ID_Venta = s.ID_Venta
INNER JOIN PAGO AS pa
	ON v.ID_Venta = pa.ID_Venta
LEFT JOIN PEDIDO AS pe
	ON v.ID_Venta = pe.ID_Venta
LEFT JOIN VENTA_LOCAL AS vl
	ON v.ID_Venta = vl.ID_Venta
INNER JOIN CLIENTE AS cl
	ON cl.ID_Persona = COALESCE(pe.ID_Persona_ClienteOnline, vl.ID_Persona_Cliente)
INNER JOIN PERSONA AS per
	ON cl.ID_Persona = per.ID_Persona
WHERE cl.ID_Persona = 34
ORDER BY f.Fecha_Emision, f.ID_Factura;



--																				CONSULTAS QUE PRUEBAN LAS RESTRICCIONES DE LA BDD

	-- Ejecutar después del DDL y DML.


	-- Prueba de restricción 1: PK Repetida
		-- Resultado esperado: El registro debe ser rechazado porque ID_Persona = 2 ya existe como clave primaria en CLIENTE.

INSERT INTO CLIENTE (ID_Persona)
VALUES (2);


	-- Prueba de restricción 2: FK Inexistente
		-- Resultado esperado: El registro debe ser rechazado porque ID_Persona = 999 no existe en PERSONA.

INSERT INTO CLIENTE (ID_Persona)
VALUES (999);


	-- Prueba de restricción 3: NOT NULL
		-- Resultado esperado: La actualización debe ser rechazada porque Nombre_Marca no permite valores NULL.

UPDATE MARCA
SET Nombre_Marca = NULL
WHERE ID_Marca = 1;


	-- Prueba de restricción 4: CHECK de stock
		-- Resultado esperado: La actualización debe ser rechazada porque Stock no puede ser menor que 0.

UPDATE PRODUCTO
SET Stock = -5
WHERE ID_Producto = 1;


	-- Prueba de restricción 5: UNIQUE
		-- Resultado esperado: La actualización debe ser rechazada porque el correo de la persona 58 ya existe.

UPDATE PERSONA
SET Correo_Electronico = (SELECT Correo_Electronico FROM PERSONA WHERE ID_Persona = 58)
WHERE ID_Persona = 34;


	-- Prueba de restricción 6: CHECK de estado de producto
		-- Resultado esperado: La actualización debe ser rechazada porque Agotado no es un estado permitido.

UPDATE PRODUCTO
SET Estado_Producto = N'Agotado'
WHERE ID_Producto = 1;


	-- Prueba de restricción 7: CHECK de reembolso
		-- Resultado esperado: La actualización debe ser rechazada porque un pago reembolsado debe tener fecha de reembolso.

UPDATE PAGO
SET Estado_Pago = N'Reembolsado', Fecha_Reembolso = NULL
WHERE ID_Pago = 1;