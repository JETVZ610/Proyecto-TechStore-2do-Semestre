# Bit&Byte

Aplicación de escritorio para la gestión de una tienda de productos tecnológicos, desarrollada en Java Swing y conectada a Microsoft SQL Server mediante JDBC. El sistema permite simular compras en línea y gestionar ventas presenciales, pedidos, clientes, productos, inventario, proveedores, compras de abastecimiento, empleados y operaciones financieras. El sistema constituye una prueba de concepto desarrollada con fines académicos.

**Universidad Internacional del Ecuador (UIDE)**  
Ingeniería en Sistemas de Información – Segundo semestre  
Proyecto Integrador  
Grupo 5 – Paralelo A

**Integrantes:** Paco Choez, José Estévez y Cristian Vilca.

## 1. Requisitos de ejecución

- Windows, con entorno gráfico de escritorio (entorno previsto para estas instrucciones).
- Java Development Kit (JDK) 17.
- IntelliJ IDEA, con soporte para proyectos Maven.
- Microsoft SQL Server 2025 Express (motor de base de datos) y SQL Server Management Studio (SSMS).
- Permisos administrativos para configurar SQL Server, crear la base de datos y habilitar el usuario de conexión.
- Conexión a Internet para descargar las dependencias de Maven durante la primera apertura del proyecto.

La aplicación se ejecuta desde el código fuente. No requiere instalar manualmente archivos JAR ni configurar servicios web externos. SQL Server debe estar en ejecución mientras se utiliza Bit&Byte.

## 2. Estructura del proyecto

```text
BityByte_Proyecto/
├── .idea/                Configuración del IDE
├── base_datos/           Scripts SQL
├── src/
│   └── main/
│       ├── java/         Código fuente Java
│       └── resources/    Imágenes y demás recursos de la aplicación
├── .gitignore
├── LICENSE
├── pom.xml               Configuración Maven y dependencias
└── README.md             Instrucciones de ejecución
```

## 3. Configuración de SQL Server

1. Abrir SSMS y conectarse a la instancia local de SQL Server mediante autenticación de Windows y una cuenta con permisos administrativos.
2. En el Explorador de objetos, hacer clic derecho sobre el servidor y seleccionar **Properties → Security**. Activar **SQL Server and Windows Authentication mode** (modo de autenticación mixto).
3. Abrir **SQL Server Configuration Manager**. En **SQL Server Network Configuration → Protocols for [instancia]**, habilitar el protocolo **TCP/IP** de la instancia que se utilizará. En una instalación Express, esta instancia suele denominarse `SQLEXPRESS`.
4. Abrir las propiedades de TCP/IP. En **Protocol**, comprobar que **Listen All** esté en `Yes`. En la pestaña **IP Addresses**, localizar **IPAll**, dejar vacío **TCP Dynamic Ports** y establecer **TCP Port** en `1433`.
5. En **SQL Server Services**, reiniciar el servicio de la instancia de SQL Server configurada. Volver a conectarse desde SSMS.

Si la instancia ya utiliza autenticación mixta y escucha mediante TCP/IP en el puerto 1433, no es necesario repetir la configuración. En caso de que existan varias instancias, comprobar que el puerto esté disponible y corresponda al motor que contiene la base de datos del proyecto.

## 4. Creación de la base de datos

En SSMS, abrir los archivos de la carpeta `base_datos/` y ejecutar completamente los dos primeros scripts en el siguiente orden:

| Orden | Archivo | Función |
| --- | --- | --- |
| 1 | `Fase4_BD_Grupo5_DDL.sql` | Crea la base de datos `TiendaTecnologicaByB`, las tablas y sus restricciones. |
| 2 | `Fase4_BD_Grupo5_DML.sql` | Inserta los datos de prueba necesarios para utilizar la aplicación. |
| Opcional | `Fase4_BD_Grupo5_Consultas.sql` | Contiene consultas de información y pruebas de restricciones de integridad. No es necesario ejecutarlo para iniciar Bit&Byte. |

Ejecutar cada uno de los scripts obligatorios con **F5** y comprobar que finalice sin errores antes de continuar con el siguiente. Actualizar el Explorador de objetos de SSMS para visualizar la base de datos creada.

**Importante:** el DDL está preparado para crear una base de datos nueva y el DML para cargar sus datos iniciales. Si `TiendaTecnologicaByB` ya existe y contiene los datos definitivos de la Fase 4, no volver a ejecutar los scripts sobre ella. Si se necesita una instalación limpia, respaldar primero cualquier información existente y preparar una base nueva con el mismo nombre en un entorno de prueba. El script de consultas incluye pruebas que intencionalmente pueden producir errores de integridad; ejecutarlas por separado únicamente en una base de demostración.

## 5. Creación del usuario de conexión JDBC

En el Explorador de objetos de SSMS, acceder a **Security → Logins** a nivel del servidor. Hacer clic derecho y seleccionar **New Login**. Configurar lo siguiente:

- **Login name:** `tiendatech`.
- **Authentication:** SQL Server authentication.
- **Password:** establecer y confirmar una contraseña propia para la conexión. Desmarcar la opción que obliga a cambiar la contraseña en el siguiente inicio de sesión, si aparece habilitada.
- **Default database:** `TiendaTecnologicaByB`.
- **User Mapping:** marcar la base de datos `TiendaTecnologicaByB` y asignar los roles `db_datareader` y `db_datawriter` (además del rol `public`).

Guardar los cambios. Si el inicio de sesión ya existe, comprobar que esté habilitado, que tenga acceso a la base de datos indicada y que posea los permisos anteriores. Utilizar su contraseña vigente.

Los parámetros de conexión definidos en `src/main/java/bitybyte/database/Conexion.java` son:

| Parámetro | Valor |
| --- | --- |
| Servidor | `localhost` |
| Puerto TCP | `1433` |
| Base de datos | `TiendaTecnologicaByB` |
| Usuario SQL Server | `tiendatech` |
| Contraseña | Variable de entorno `DB_PASSWORD` |

Para comprobar la configuración antes de iniciar Java, abrir una nueva conexión en SSMS, indicar `tcp:localhost,1433` como servidor, seleccionar autenticación de SQL Server e ingresar con `tiendatech` y la contraseña establecida. Si el entorno local utiliza un certificado no confiable, seleccionar la opción de confiar en el certificado del servidor para esta conexión de prueba. La conexión JDBC del proyecto utiliza cifrado con `encrypt=true` y `trustServerCertificate=true`, configuración destinada al entorno local de demostración.

El usuario `tiendatech` se utiliza exclusivamente para la comunicación con SQL Server. No corresponde a una cuenta de cliente ni de empleado de Bit&Byte.

## 6. Apertura y configuración del proyecto en IntelliJ IDEA

1. Descomprimir completamente el ZIP en una carpeta local.
2. Abrir IntelliJ IDEA y seleccionar **File → Open**. Elegir la carpeta que contiene `pom.xml`, no la carpeta `src` ni el archivo ZIP. Si el IDE solicita importar el proyecto Maven o confiar en el proyecto, aceptar.
3. En **File → Project Structure → Project**, seleccionar JDK 17 como **Project SDK**. Si no está instalado o registrado en el IDE, agregarlo o descargarlo desde el selector de JDK. Comprobar que el nivel del lenguaje sea compatible con Java 17.
4. Abrir la ventana de herramientas **Maven** y seleccionar **Reload All Maven Projects**. Esperar a que termine la sincronización y descarga de dependencias. Si fuera necesario, seleccionar el JDK 17 también para el importador y el ejecutor de Maven.
5. Para comprobar la compilación, ejecutar `clean` y `compile` desde los objetivos de Maven, o ejecutar `mvn clean compile` desde la carpeta del `pom.xml` si Maven está disponible en la terminal.

### Dependencias

Todas las bibliotecas externas necesarias para la ejecución del proyecto se encuentran declaradas en `pom.xml` y son gestionadas automáticamente por Maven:

| Dependencia | Versión | Utilización |
| --- | --- | --- |
| Microsoft JDBC Driver for SQL Server (`mssql-jdbc`) | `13.6.0.jre11` | Conexión JDBC con SQL Server. |
| FlatLaf | `3.6.2` | Apariencia de la interfaz gráfica. |
| FlatLaf Fonts Inter | `4.1` | Tipografía de la interfaz. |
| MigLayout Swing | `11.4.2` | Distribución de componentes gráficos. |
| Password4j | `1.8.4` | Hash de contraseñas mediante Argon2id. |
| Apache PDFBox | `3.0.8` | Generación de comprobantes PDF. |

No es necesario agregar manualmente el controlador JDBC ni las demás bibliotecas. Los recursos gráficos utilizados por la aplicación se encuentran en `src/main/resources/`.

### Instalación de la tipografía Technoma

Para conservar la identidad visual de Bit&Byte, se recomienda instalar la tipografía Technoma antes de ejecutar la aplicación.

1. Acceder a [Technoma - DaFont](https://www.dafont.com/es/technoma.font).
2. Descargar y descomprimir el archivo ZIP de la tipografía.
3. Abrir el archivo de la fuente y seleccionar la opción **Instalar**.
4. Reiniciar la aplicación si se encontraba abierta durante la instalación.

La instalación de esta tipografía es opcional y no condiciona el funcionamiento del sistema. Sin embargo, se recomienda realizarla para mantener la apariencia gráfica original del proyecto.


## 7. Configuración de DB_PASSWORD y ejecución

1. En IntelliJ IDEA, acceder a **Run → Edit Configurations**.
2. Crear una configuración de tipo **Application** (botón `+`), o editar la configuración existente correspondiente a la clase principal "Main".
3. Asignar un nombre a la configuración, por ejemplo, `Bit&Byte`.
4. Seleccionar JDK 17, el módulo Maven del proyecto y `bitybyte.Main` en **Main class**. Si aparece **Working directory**, utilizar la carpeta raíz del proyecto.
5. En **Environment variables** (disponible en **Modify options** si no se muestra), agregar la variable `DB_PASSWORD` y asignarle exactamente la contraseña del inicio de sesión `tiendatech` creado en SQL Server.
6. Guardar la configuración mediante **Apply → OK**.
7. Seleccionar la configuración `Bit&Byte` y ejecutar mediante **Run**. El punto de entrada se encuentra en `src/main/java/bitybyte/Main.java`.

La contraseña de conexión no se incluye en el código fuente ni en el ZIP. No es necesario modificar `Conexion.java` si se utiliza la configuración de SQL Server indicada anteriormente. No guardar ni compartir la contraseña en archivos versionados.

Al iniciar la aplicación debe aparecer la ventana de acceso de Bit&Byte, desde la cual se puede seleccionar **Cliente** o **Empleado**. La conexión con la base de datos se comprueba al realizar operaciones como el inicio de sesión.


## 8. Acceso y comprobación inicial

El inicio de sesión requiere seleccionar el tipo de acceso (Empleado o Cliente) e introducir el correo electrónico y la contraseña correspondientes. Las contraseñas se almacenan en la base de datos mediante hashes generados con el algoritmo Argon2id.

### 8.1. Credenciales de prueba para empleados

Para facilitar la revisión de la aplicación, se proporcionan las siguientes cuentas de demostración, correspondientes a los cinco roles de empleado disponibles en el sistema:

| Rol | Cuenta | Correo electrónico | Contraseña | Cédula |
| --- | --- | --- | --- | --- |
| Administrador | Administrador General | `admin@gmail.com` | `admin123` | `1799999999` |
| Ventas y Pedidos | Ventas Empleado | `ventas@gmail.com` | `ventasemp` | `1700001017` |
| Inventario y Compras | Inventario Empleado | `inventario@gmail.com` | `inventarioemp` | `1700001025` |
| Personal | Personal Empleado | `personal@gmail.com` | `personalemp` | `1700001033` |
| Finanzas | Finanzas Empleado | `finanzas@gmail.com` | `finanzasemp` | `1700001041` |

La cuenta de administrador permite acceder a todos los módulos internos de la aplicación. Las demás cuentas permiten comprobar las funcionalidades y restricciones de acceso correspondientes a cada rol.

### 8.2. Credenciales de prueba para clientes

Para comprobar las funcionalidades destinadas al cliente en línea, se proporciona la siguiente cuenta de demostración:

| Rol | Cuenta | Correo electrónico | Contraseña | Cédula |
| --- | --- | --- | --- | --- |
| Cliente | José Estévez | `estevez@gmail.com` | `jose` | `1726262626` |

Esta cuenta permite consultar el catálogo, gestionar el carrito de compras, realizar pedidos mediante pagos simulados, consultar el historial de compras y acceder a las demás funcionalidades disponibles para los clientes en línea.

Las credenciales proporcionadas están destinadas exclusivamente a la instalación local de demostración y a la evaluación académica del proyecto. No deben utilizarse en un entorno de producción.

### 8.3. Recuperación de contraseña

Si no se dispone de la contraseña de alguna cuenta o se requiere establecer una nueva, se puede utilizar la opción **Olvidé mi contraseña** de la pantalla de acceso:

1. Seleccionar **Empleado** o **Cliente**, según la cuenta que se vaya a utilizar.
2. Pulsar **Olvidé mi contraseña** e introducir el correo y la cédula de prueba indicados en la tabla.
3. Ingresar una nueva contraseña, confirmarla y pulsar **Guardar Contraseña**.
4. Volver a la pantalla de acceso e iniciar sesión con el correo y la contraseña recién establecida.

Este procedimiento modifica la contraseña de la cuenta seleccionada en la base local. Utilizarlo únicamente en la instalación de demostración del proyecto. También es posible registrar un nuevo cliente mediante **Crear cuenta** desde el acceso de cliente.

Una vez iniciada la sesión, se recomienda efectuar las siguientes comprobaciones iniciales:

- **Cliente:** consultar el catálogo, abrir el detalle de un producto, agregar una cantidad disponible al carrito y comprobar que su contenido se conserve al cerrar y volver a iniciar sesión.
- **Empleado Admin:** consultar el inventario y los módulos administrativos; realizar una operación de registro o actualización con datos de prueba y verificar su persistencia en la base de datos.
- **Validaciones:** intentar ingresar con credenciales incorrectas o introducir datos no válidos en un formulario y comprobar que se muestre un mensaje de error controlado.

Las operaciones de compra y pago son simuladas con fines académicos. No se realizan cobros reales ni se necesita una plataforma de pagos externa. Las pruebas detalladas y sus evidencias se documentan en la entrega de la Fase 4A.

## 9. Solución de problemas frecuentes

| Problema | Comprobación recomendada |
| --- | --- |
| Error de conexión TCP/IP o tiempo de espera agotado. | Verificar que el servicio de SQL Server esté iniciado, que TCP/IP esté habilitado y que la instancia escuche en el puerto 1433. |
| `Login failed for user 'tiendatech'`. | Comprobar la autenticación mixta, que el usuario esté habilitado y que `DB_PASSWORD` contenga la contraseña correcta. |
| No se puede abrir `TiendaTecnologicaByB`. | Verificar que la base de datos se haya creado correctamente y que el usuario SQL tenga acceso y los roles indicados. |
| No aparecen los datos de prueba. | Confirmar que el DML de la Fase 4 se haya ejecutado por completo en la instancia correcta. |
| No se encuentran dependencias o clases externas. | Revisar la conexión a Internet, la configuración del JDK y recargar el proyecto Maven. |
| No se encuentra la clase principal. | Confirmar que se abrió la carpeta raíz con `pom.xml` y que la configuración de ejecución utiliza `bitybyte.Main` y el módulo correcto. |
| Credenciales de Bit&Byte incorrectas. | Verificar el tipo de acceso, el correo electrónico, la contraseña y que la cuenta esté activa. No utilizar las credenciales del usuario SQL Server. |

Las carpetas de compilación que genere el IDE o Maven (`target/`, `out/` o `bin/`) no forman parte del ZIP de entrega; pueden reconstruirse a partir del proyecto y sus dependencias.

## 10. Licencia

El código del proyecto se distribuye bajo la licencia MIT. Consultar el archivo `LICENSE` para conocer sus términos.
