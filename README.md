# Gestión de Vehículos

Programa de escritorio (Java + JavaFX, arquitectura MVC, Maven) para registrar los datos y detalles de un
vehículo en lugar de usar tarjetas físicas o papel. Guarda todo en una base de datos **SQLite local**
(¡sin instalar nada más!), permite agregar detalles adicionales y trabajos realizados, y exporta la
información en **PDF con código QR**, **QR en PNG**, **reporte PDF** y **CSV**.

## Funcionalidades

**Vista 1 — Registrar vehículo**
- Tipo de vehículo (Automóvil, Motocicleta, Camión, Maquinaria, Otro). Al cambiar el tipo aparecen
  campos específicos de ese tipo (puertas, cilindrada, ejes, etc.).
- Datos generales: marca, modelo, año, placa, VIN, color, kilometraje, cliente, teléfono,
  fecha de ingreso, observaciones.
- Detalles adicionales: el usuario puede agregar cuantos pares *detalle → valor* quiera.
- Trabajos realizados: lista con fecha, descripción y costo, con total automático.
- Validaciones y mensajes de error claros en español.

**Vista 2 — Vehículos guardados**
- Tabla con todo lo que está en la base de datos, con buscador y ordenamiento por columna.
- Ver detalles completos, editar (carga el vehículo en la Vista 1) y eliminar con confirmación.
- Exportar desde ambas vistas:
  - **Tarjeta PDF con código QR** (una hoja con todos los datos + QR + lista de trabajos y total).
  - **QR en PNG / en el PDF (texto privado):** los datos viajan dentro del propio QR y **no se publican
    en ningún sitio de internet**. Los celulares modernos los muestran al escanear.
  - **QR de página web:** desde "Ver detalles" se genera un QR que apunta a una página con la ficha
    completa del vehículo (bonita, tipo tarjeta). Esa página la sirve **el propio programa** en la red
    local: se escanea desde cualquier celular conectado al **mismo WiFi** que la computadora, mientras
    el programa esté abierto. Nada sale a internet. La primera vez, Windows puede preguntar si se
    permite el acceso a la red: hay que aceptar.
  - El PDF de la tarjeta tiene formato compacto tipo **boleta**: encabezado, datos, detalles, trabajos
    con total y el QR arriba a la derecha.
  - **Reporte PDF** de todos los vehículos filtrados.
  - **CSV** compatible con Excel.
  - **Imprimir** la tarjeta directamente (si hay impresora instalada).

## Requisitos

1. [IntelliJ IDEA](https://www.jetbrains.com/idea/) (Community sirve).
2. **JDK 17 o superior** instalado (recomendado: [Eclipse Temurin 17](https://adoptium.net) o 21).
   En IntelliJ: `File > Project Structure > Project > SDK`.
3. Internet la primera vez (Maven descarga las dependencias automáticamente).

## Abrir y ejecutar desde IntelliJ (sin terminal)

1. `File > Open...` y selecciona la carpeta del proyecto (`gestion-vehiculos`).
2. Espera a que IntelliJ indexe y descargue las dependencias de Maven.
3. Para ejecutar: abre el panel **Maven** (borde derecho) → `Plugins > javafx > javafx:run`.
   - También puedes crear una configuración de ejecución: `Run > Edit Configurations > + > Maven`,
     y en *Run* escribir: `clean javafx:run`.
   - O simplemente ejecuta `scripts/ejecutar-app.bat`.

## Crear el ejecutable (.exe) para el cliente

El cliente no necesita instalar Java ni usar comandos: se genera una carpeta portable con su propio
`GestionVehiculos.exe`.

1. Genera el ejecutable **en Windows** con cualquiera de estas opciones:
   - Doble clic a `scripts/crear-exe.bat`, o
   - IntelliJ: panel **Maven** → pestaña *Profiles* → marca ✅ `exe` → luego `Lifecycle > package`.
2. El resultado queda en `target/jpackage/GestionVehiculos/`. Contiene `GestionVehiculos.exe`.
3. Comprime esa carpeta en un **ZIP** y entrégaselo al cliente: descomprime y doble clic. Listo.

> Si prefieres un **instalador .msi** (con icono en el menú inicio), instala
> [WiX Toolset 3.x](https://wixtoolset.org/) y en el `pom.xml`, dentro del perfil `exe`,
> cambia `<type>APP_IMAGE</type>` por `<type>MSI</type>`.
>
> El .exe solo puede generarse en Windows (para un exe de Windows, compila desde Windows).

## Dónde se guardan los datos

La base de datos SQLite se crea sola la primera vez que se abre el programa:

- **Windows:** `C:\Users\<usuario>\AppData\Roaming\GestionVehiculos\gestion.db`
- **Linux/Mac:** `~/.gestion-vehiculos/gestion.db`

Para hacer respaldo, basta copiar ese archivo. El programa muestra la ruta en la parte inferior de la
Vista 2.

## Estructura del proyecto (MVC)

```
gestion-vehiculos/
├── pom.xml                                  # Maven: dependencias y plugins (javafx, shade, jpackage)
├── scripts/
│   ├── ejecutar-app.bat                     # ejecutar en modo desarrollo
│   └── crear-exe.bat                        # genera el .exe portable para el cliente
└── src/main/
    ├── java/com/taller/vehiculos/
    │   ├── App.java                         # Application JavaFX: barra lateral + navegación entre vistas
    │   ├── Launcher.java                    # punto de entrada del JAR/ejecutable
    │   ├── excepciones/                     # EXCEPCIONES DEL DOMINIO
    │   │   ├── ValidacionException.java     # datos inválidos (con lista de errores)
    │   │   ├── PersistenciaException.java   # fallos de base de datos
    │   │   └── ExportacionException.java    # fallos al exportar/imprimir
    │   ├── controller/                      # CAPA CONTROLADOR (MVC)
    │   │   ├── AppContext.java              # comunicación y navegación entre las dos vistas
    │   │   ├── FormController.java          # Vista 1: formulario + campos por tipo
    │   │   └── ListaController.java         # Vista 2: tabla, buscador, exportaciones
    │   ├── model/                           # CAPA MODELO (MVC)
    │   │   ├── Vehiculo.java
    │   │   ├── DetalleVehiculo.java
    │   │   ├── Trabajo.java
    │   │   └── dao/
    │   │       ├── IVehiculoDAO.java        # interfaz del DAO
    │   │       ├── Database.java            # conexión y esquema SQLite (se crea sola)
    │   │       └── VehiculoDAO.java         # implementación: guardar / listar / eliminar
    │   └── service/
    │       ├── IValidadorVehiculo.java      # interfaz de validación
    │       ├── ValidadorVehiculo.java       # reglas: teléfono, año, kilometraje, placa, VIN, costos
    │       ├── IExportador.java             # interfaz de exportación
    │       ├── ExportService.java           # PDF (PDFBox), QR PNG, CSV, impresión
    │       └── QrService.java               # genera el QR (ZXing)
    └── resources/com/taller/vehiculos/
        ├── view/
        │   ├── form_view.fxml               # Vista 1 (FXML)
        │   └── lista_view.fxml              # Vista 2 (FXML)
        └── styles.css                       # tema visual (tarjetas, sidebar, tablas)
```

## Validaciones implementadas

Toda la validación está centralizada en `ValidadorVehiculo` (implementación de `IValidadorVehiculo`)
y usa la excepción `ValidacionException`, que acumula y muestra **todos** los errores de una vez:

- **Obligatorios:** tipo de vehículo, marca, **kilometraje actual** y **placa**; la fecha de ingreso
  es obligatoria y no puede ser futura.
- **Teléfono:** solo números y los símbolos `+ ( ) -` (rechaza letras). Ejemplo: `555 123 4567` ✅, `555-abc` ❌.
- Año: número entero entre 1900 y el año siguiente al actual.
- Kilometraje actual: entero positivo.
- Placa: obligatoria; solo letras, números y guiones (3–12 caracteres).
- Próximo cambio de aceite y fecha de mantención: opcionales, fechas válidas.
- VIN: solo letras y números (6–25 caracteres).
- Costo de trabajo: número positivo (acepta coma o punto decimal).
- Detalles adicionales: nombre obligatorio, longitudes máximas.
- Los fallos de base de datos lanzan `PersistenciaException` y los de exportación/impreción
  `ExportacionException`; todos se informan con diálogos claros.

## Personalización rápida

- **Tipos de vehículo y sus campos específicos:** edita el mapa `CAMPOS_POR_TIPO` al inicio de
  `FormController.java`. Cada tipo es una lista de nombres de campos; se guardan como detalles
  adicionales en la base de datos.
- **QR:** hay tres modos:
  1. **QR normal (boleta):** abre la **ficha online** en el celular del cliente
     (`QrService.urlFichaOnline(...)`). Los datos viajan **dentro del propio QR** en el fragmento
     (`#`) de la URL: esa parte nunca llega a ningún servidor, el navegador la lee localmente.
     No incluye teléfono, nombre del cliente ni VIN.
  2. **QR de texto privado:** lleva todos los datos dentro del propio código
     (`QrService.contenido(...)`). Funciona para siempre, sin internet.
  3. **QR de página web (local):** ficha servida por el programa en la red WiFi local
     (`ServidorFicha`), solo con celulares conectados al mismo WiFi.

### Activar la ficha online (una sola vez, 2 minutos)

La página vive en `docs/ficha.html` de este repositorio y se publica gratis con GitHub Pages:

1. Entra al repo en github.com → **Settings → Pages**.
2. En **Build and deployment → Source** elige **Deploy from a branch**.
3. En **Branch** elige `main` y la carpeta `/docs`, y presiona **Save**.
4. Espera 1-2 minutos. La ficha quedará en:
   `https://sajid-dev33.github.io/lubricentro-gestion/ficha.html`

Mientras Pages no esté activado, los QRs apuntan a una página que aún no existe.
Si el repo cambia de nombre o de dueño, actualiza `QrService.URL_BASE_FICHA` (o usa la
propiedad del sistema `-Dficha.url.base=...`).
- **Diseño del PDF:** `ExportService.exportarTarjetaPdf(...)`. La boleta sale en **tamaño carta**
  (la hoja se llena al imprimir, no queda un cuarto usado), con letra grande y **solo los campos
  donde se escribió algo**.
- **Logo al reverso de la boleta:** guarda el logo del lubricentro como
  `src/main/resources/com/taller/vehiculos/imagenes/logo-lubricentro.png` y reconstruye la
  aplicación; cada boleta PDF incluirá una segunda página con el logo centrado.
  Mientras el archivo no exista, la boleta queda de una sola página.
- **Estado "Pagado" de los trabajos:** es un dato interno del administrador para llevar las
  cuentas (casilla en la tabla de trabajos). Se guarda en la base de datos y **nunca** aparece en
  la boleta, el QR ni la ficha web del cliente.

### Imágenes de fondo y logo

Las imágenes viven en `src/main/resources/com/taller/vehiculos/imagenes/`:

- `fondo-lateral.png` → fondo de la barra lateral azul.
- `fondo.png` → fondo del área de contenido blanco.
- `logo.png` (opcional, si no existe simplemente no se muestra) → logo arriba de la barra lateral.

Para poner las tuyas, reemplaza esos archivos **manteniendo los mismos nombres** y reconstruye
la aplicación. Se muestran escaladas para cubrir todo el espacio (`cover`).

## Dependencias usadas

| Librería | Uso |
|---|---|
| JavaFX 17 | Interfaz gráfica |
| SQLite JDBC | Base de datos local (sin servidor) |
| ZXing | Generación del código QR |
| Apache PDFBox | Exportación a PDF |
| jpackage (JDK) | Generación del .exe portable |
