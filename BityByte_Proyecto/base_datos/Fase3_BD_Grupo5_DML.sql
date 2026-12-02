-- Integrantes: José Estévez, Paco Choez, Cristian Vilca

	--Utilizamos la base de datos creada en el DDL:
USE TiendaTecnologicaByB;
Go

--Inserción de datos de pruebas en las 25 tablas de la base de datos (Generación de datos ficticios con apoyo de Inteligencia Artificial para ahorrar tiempo):

INSERT INTO CIUDAD (Nombre_Ciudad, Provincia) VALUES
	('Quito', 'Pichincha'),
	('Guayaquil', 'Guayas'),
	('Cuenca', 'Azuay'),
	('Ambato', 'Tungurahua'),
	('Manta', 'Manabí');

INSERT INTO PERSONA (Cedula, Nombres, Apellidos, Correo_Electronico, ID_Ciudad, Calle_Principal, Calle_Secundaria, Referencia) VALUES
	('1726332669', 'José', 'Estévez', 'jose.estevez@gmail.com',
		1, 'Av. Las Casas', 'Av. Pedro Coudrin', 'Frente a la iglesia'),

	('0912345678', 'Paco', 'Choez', 'paco.choez@gmail.com',
		2, 'Av. Francisco de Orellana', 'Av. Plaza Dañín', 'Cerca del centro comercial'),

	('0105678901', 'Cristian', 'Vilca', 'cristian.vilca@gmail.com',
		3, 'Av. Solano', 'Av. Remigio Crespo', NULL),

	('1844444444', 'Katalina', 'Jaramillo', 'kata.jaramillo@gmail.com',
		4, 'Av. Atahualpa', 'Calle Quiz Quiz', NULL),

	('1804567890', 'Daniela', 'López', 'daniela.lopez@hotmail.com',
		4, 'Av. Cevallos', 'Calle Mera', 'A una cuadra del parque'),

	('1309876543', 'Andrés', 'Zambrano', 'andres.zambrano@gmail.com',
		5, 'Av. Flavio Reyes', 'Calle 23', NULL),

	('1711111111', 'Sofía', 'Ramírez', 'sofia.ramirez@gmail.com',
		1, 'Av. Amazonas', 'Av. Colón', 'Edificio gris'),

	('0922222222', 'Mateo', 'García', 'mateo.garcia@hotmail.com',
		2, 'Av. 9 de Octubre', 'Calle Rumichaca', NULL),

	('0133333333', 'Valentina', 'Mora', 'valentina.mora@gmail.com',
		3, 'Calle Gran Colombia', 'Calle Benigno Malo', 'Casa esquinera'),

	('1355555555', 'Camila', 'Cedeño', 'camila.cedeno@gmail.com',
		5, 'Av. 4 de Noviembre', 'Calle 15', 'Junto a la farmacia');

INSERT INTO TELEFONO_PERSONA (ID_Persona, Telefono) VALUES
	(1, '0998158733'),
	(2, '0982222222'),
	(3, '0973333333'),
	(4, '0964444444'),
	(5, '0955555555'),
	(6, '0996666666'),
	(7, '0987777777'),
	(8, '0978888888'),
	(9, '0969999999'),
	(10, '0951234567');

INSERT INTO CLIENTE (ID_Persona) VALUES
	(6),
	(7),
	(8),
	(9),
	(10);

INSERT INTO CLIENTE_ONLINE (ID_Persona, Contrasena, Activo) VALUES
	(6, '$argon2id$v=19$m=19456,t=2,p=1$mFgKMoGbBhQcpqrpxfLWMA$j38il3Ya8c6uKh04rEYgvCjYojMEAMI0k186r6RFgFA', 1),
	(7, '$argon2id$v=19$m=19456,t=2,p=1$jAbPVcQws7PMg41LGl/LZA$nMjkqDrdYXefw65xuh1g+49cSp+ufs65U00k1mVaYnc', 1),
	(8, '$argon2id$v=19$m=19456,t=2,p=1$yp73yq9vRjlca9mLibpd8A$mUN4sude24E8d44C6uEadFWLy1vZZYBOhiZGLY7ktns', 1),
	(9, '$argon2id$v=19$m=19456,t=2,p=1$3loeY1OnPjgcg/X+cQPJDA$RfNvgWHgsx2P4rHpL7ya2o7o5IOXTckOVcsxB/Uvx0M', 1),
	(10, '$argon2id$v=19$m=19456,t=2,p=1$VsvMrYBhQeoshMa6MQRdgw$DmgTagwUgiBR1pBJWw6WzZKLc2cyQUjFN+ec74vstrU', 1);

INSERT INTO ROL_EMPLEADO (Nombre_Rol, Descripcion) VALUES
	('Ventas y Pedidos', 'Gestiona ventas, pedidos y atención al cliente.'),
	('Inventario y Compras', 'Gestiona productos, existencias, proveedores y compras.'),
	('Personal', 'Gestiona información relacionada con empleados.'),
	('Finanzas', 'Gestiona pagos, facturas y operaciones financieras.'),
	('Empleado Admin', 'Acceso administrativo general y total al sistema.');

INSERT INTO EMPLEADO (ID_Persona, Cod_Empleado, Contrasena, Activo, ID_Rol) VALUES
	(1, 'EMP001', '$argon2id$v=19$m=19456,t=2,p=1$IipQsP38wu6dcFN8ITvyEA$2odtz9xytcG3LvOP74U4iJMB/ELiQONF5leeMI5WWBQ', 1, 1),
	(2, 'EMP002', '$argon2id$v=19$m=19456,t=2,p=1$A3jMZO2c0jC8uE33AAccfQ$pkkrxgL4GVnXQrl52Dd/fsL/+i6MqpgFUn1pDHzRqXw', 1, 2),
	(3, 'EMP003', '$argon2id$v=19$m=19456,t=2,p=1$nST7OsFXaYl8GaibUbY47Q$XE3OsPRN6sshMsV5dlIZzI8VUvbIK/iK64GZ0SfGlOw', 1, 3),
	(4, 'EMP004', '$argon2id$v=19$m=19456,t=2,p=1$T4dmHj0CQT0ANp8+b2u5Nw$+Dn15neTQngPBEQ/EfFKIWFRMy+G7W2O7AX0T4sY6t8', 1, 4),
	(5, 'EMP005', '$argon2id$v=19$m=19456,t=2,p=1$srEJuEClgS9EmGMt1ewuJg$T4SHZzzbD7hkfMKKR2XaBuTNsIOo/cSE2vD+iUMiawc', 1, 5);

INSERT INTO CATEGORIA (Nombre_Categoria, Activo) VALUES
	('Laptops', 1),
	('Periféricos', 1),
	('Monitores', 1),
	('Componentes', 1),
	('Almacenamiento', 1);

INSERT INTO MARCA (Nombre_Marca, Activo) VALUES
	('Lenovo', 1),
	('HP', 1),