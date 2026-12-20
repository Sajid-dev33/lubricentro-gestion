# 🚗 Gestión de Vehículos — Lubricentro

![Java](https://img.shields.io/badge/Java-17-orange)
![JavaFX](https://img.shields.io/badge/JavaFX-17.0.6-blue)
![SQLite](https://img.shields.io/badge/SQLite-local-green)
![Tamaño](https://img.shields.io/badge/Portable-~70_MB-informational)

**Programa de escritorio para lubricentros y talleres** que reemplaza las tarjetas físicas
y notas de papel de cada vehículo. Todo queda guardado en una base de datos **SQLite local**
(sin instalar servidores ni pagar mensualidades), con exportación a **PDF tipo boleta**,
**códigos QR** que abren una **ficha online** en el celular del cliente, reportes y CSV.

> 💡 Diseñado para el dueño del negocio: se abre con doble clic, todo está en español,
> y los mensajes de error explican qué corregir.

---

## ✨ Funcionalidades

### 📝 Vista 1 — Registrar vehículo

| | |
|---|---|
| **Tipo de vehículo** | Automóvil, Motocicleta, Camión, Maquinaria, Otro — cada tipo muestra sus propios campos (puertas, cilindrada, ejes, horas de uso…). |
| **Datos generales** | Marca\*, modelo, año, placa\*, VIN, color, **kilometraje actual**\*, cliente, teléfono, fecha de ingreso. (* obligatorios) |
| **Mantención** | 🛢️ **Próximo cambio de aceite** y 📅 **fecha de mantención** (calendario, opcionales). |
| **Detalles adicionales** | Cuantos pares *detalle → valor* quieras (llantas, filtros, alarmas…). |
| **Trabajos realizados** | Fecha + descripción + costo, con **total automático** y casilla ☑ **Pagado** (dato interno del administrador, jamás aparece en la boleta). |
| **Validaciones** | Mensajes claros en español, todos los errores de una sola vez (ver [Validaciones](#-validaciones-implementadas)). |

### 📋 Vista 2 — Vehículos guardados

- Tabla con buscador instantáneo (tipo, marca, modelo, placa, cliente, fecha) y orden por columna.
- Ver detalles, editar y eliminar con confirmación — **los IDs se renumeran solos** (1, 2, 3…).
- Exportaciones desde ambas vistas:

| Exportación | Descripción |
|---|---|
| 🧾 **Boleta PDF** | Tamaño **carta 1:1** (llena la hoja al imprimir), letra grande, **solo los campos con datos**, QR ajustado, y opcionalmente el **logo del lubricentro al reverso**. |
| 📱 **QR ficha online** | Abre una **página web con la ficha del vehículo** desde cualquier celular, **aun con datos móviles**. Los datos viajan dentro del propio QR (fragmento `#`): **nada se guarda en ningún servidor**. |
| 🔒 **QR de texto privado** | Todos los datos dentro del QR, sin internet. Funciona para siempre. |
| 📶 **QR de página web local** | Ficha servida por el propio programa en la red WiFi del taller. |
| 📄 **Reporte PDF** | Todos los vehículos filtrados en un solo documento. |
| 📊 **CSV** | Compatible con Excel, incluye el estado *pagado* de cada trabajo (para llevar cuentas). |
| 🖨️ **Imprimir** | Impresión directa de la tarjeta. |

---

## 💾 Dónde se guardan los datos

La base de datos se crea sola la primera vez:

- **Windows:** `C:\Users\<usuario>\AppData\Roaming\GestionVehiculos\gestion.db`
- **Linux/Mac:** `~/.gestion-vehiculos/gestion.db`

Para respaldar, basta copiar ese archivo a un USB. La ruta se muestra al pie de la Vista 2.
Las actualizaciones del programa **conservan los datos** (migraciones automáticas).

---

## 📦 Para el cliente (usuario final, sin conocimientos técnicos)

1. Descarga `GestionVehiculos-Windows-portable.zip` (de la sección **Releases** del repo).
2. Descomprime y haz doble clic en `GestionVehiculos.bat`.
3. Listo — **no necesita instalar Java ni nada más** (incluye su propio Java).

> El `.exe`/instalador MSI se puede generar además con `scripts/crear-exe.bat` desde Windows
> (ver [Sección para desarrolladores](#-para-desarrolladores)).

---

## 🌐 Activar la ficha online del QR (una sola vez, 2 minutos)

La página vive en [`docs/ficha.html`](docs/ficha.html) y se publica gratis con GitHub Pages:

1. Repo → **Settings → Pages**.
2. **Source:** `Deploy from a branch` → Branch `main`, carpeta **`/docs`** → **Save**.
3. La ficha queda en: `https://<usuario>.github.io/<repo>/ficha.html`

🔒 **Privacidad:** los datos del vehículo viajan en el fragmento (`#`) de la URL, que
**nunca llega a ningún servidor** — el navegador los procesa localmente. La página no
incluye teléfono, nombre del cliente ni VIN, y no carga ningún recurso externo.

🎨 Para el **logo en la ficha online**: sube `docs/logo-lubricentro.png`.
Para el **logo en el reverso de la boleta**: `src/main/resources/com/taller/vehiculos/imagenes/logo-lubricentro.png`.

---

## 👨‍💻 Para desarrolladores

### Requisitos

1. **JDK 17+** (recomendado: [Eclipse Temurin 17](https://adoptium.net)).
2. [IntelliJ IDEA](https://www.jetbrains.com/idea/) (Community sirve) o cualquier editor.
3. Internet la primera vez (Maven descarga las dependencias).

### Abrir y ejecutar desde IntelliJ (sin terminal)

1. `File > Open...` → carpeta del proyecto.
2. Panel **Maven** (borde derecho) → `Plugins > javafx > javafx:run`.
3. Alternativa: `scripts/ejecutar-app.bat`.

### Generar el ejecutable portable

- Doble clic a `scripts/crear-exe.bat` (en Windows), o
- Panel Maven → pestaña *Profiles* → ✅ `exe` → `Lifecycle > package`.
- Resultado en `target/jpackage/GestionVehiculos/` con `GestionVehiculos.exe`.

> Para **instalador .msi** instala [WiX Toolset 3.x](https://wixtoolset.org/) y cambia
> `<type>APP_IMAGE</type>` por `<type>MSI</type>` en el perfil `exe` del `pom.xml`.
> El ejecutable de Windows solo puede generarse desde Windows.

---

## ✅ Validaciones implementadas

Toda la validación vive en `ValidadorVehiculo` (implementa `IValidadorVehiculo`) y usa la
excepción `ValidacionException`, que acumula y muestra **todos** los errores de una vez:

- ✳️ **Obligatorios:** tipo de vehículo, marca, **kilometraje actual** y **placa**.
- 📅 Fecha de ingreso obligatoria y no futura.
- 📞 **Teléfono:** solo números y los símbolos `+ ( ) -` (rechaza letras). `555 123 4567` ✅ · `555-abc` ❌
- 🔢 Año: entre 1900 y el año siguiente al actual.
- 🛞 Placa: letras, números y guiones (3–12 caracteres). VIN: letras y números (6–25).
- 💰 Costo de trabajo: número positivo (acepta coma o punto decimal).
- 🗓️ Próximo cambio de aceite y fecha de mantención: fechas válidas (opcionales).
- 🗄️ Fallos de base de datos → `PersistenciaException`; exportación/impresión → `ExportacionException`.

---

## 🏗️ Estructura del proyecto (MVC)

```
lubricentro-gestion/
├── pom.xml                                  # Maven: JavaFX, SQLite, ZXing, PDFBox, shade, jpackage
├── docs/
│   └── ficha.html                           # Ficha online del QR (GitHub Pages, sin backend)
├── dist/                                    # Artefactos listos para entregar (ZIP portable + JAR)
├── scripts/
│   ├── ejecutar-app.bat                     # ejecutar en modo desarrollo
│   └── crear-exe.bat                        # genera el .exe portable para el cliente
└── src/main/
    ├── java/com/taller/vehiculos/
    │   ├── App.java                         # Application: barra lateral + navegación
    │   ├── Launcher.java                    # punto de entrada del JAR/ejecutable
    │   ├── excepciones/                     # EXCEPCIONES DEL DOMINIO
    │   │   ├── ValidacionException.java     #   datos inválidos (lista de errores)
    │   │   ├── PersistenciaException.java   #   fallos de base de datos
    │   │   └── ExportacionException.java    #   fallos al exportar/imprimir
    │   ├── controller/                      # CAPA CONTROLADOR
    │   │   ├── AppContext.java              #   navegación entre vistas
    │   │   ├── FormController.java          #   Vista 1: formulario + campos por tipo
    │   │   └── ListaController.java         #   Vista 2: tabla, buscador, exportaciones
    │   ├── model/                           # CAPA MODELO
    │   │   ├── Vehiculo.java
    │   │   ├── DetalleVehiculo.java
    │   │   ├── Trabajo.java                 #   incluye estado "pagado" (solo admin)
    │   │   └── dao/
    │   │       ├── IVehiculoDAO.java        #   interfaz del DAO
    │   │       ├── Database.java            #   SQLite + migraciones automáticas
    │   │       └── VehiculoDAO.java         #   guardar / listar / eliminar / actualizarPagado
    │   └── service/
    │       ├── IValidadorVehiculo.java      # interfaz de validación
    │       ├── ValidadorVehiculo.java       # reglas de negocio
    │       ├── IExportador.java             # interfaz de exportación
    │       ├── ExportService.java           # boleta PDF, QR PNG, CSV, impresión
    │       ├── QrService.java               # QR (ZXing): texto privado y URL de ficha online
    │       └── ServidorFicha.java           # ficha HTML por WiFi local (JDK httpserver)
    └── resources/com/taller/vehiculos/
        ├── view/form_view.fxml              # Vista 1
        ├── view/lista_view.fxml             # Vista 2
        ├── styles.css                       # tema visual (fondos, tarjetas, sidebar)
        └── imagenes/                        # fondo-lateral.png, fondo.png, logo.png (opcional)
```

---

## 🎨 Personalización rápida

- **Imágenes de fondo y logo:** en `src/main/resources/com/taller/vehiculos/imagenes/`
  reemplaza `fondo-lateral.png` (barra lateral), `fondo.png` (contenido) y `logo.png`
  (opcional) **manteniendo los nombres**. Se escalan solas (`cover`).
- **Tipos de vehículo y campos específicos:** mapa `CAMPOS_POR_TIPO` en `FormController.java`.
- **URL de la ficha online:** `QrService.URL_BASE_FICHA` (o la propiedad del sistema
  `-Dficha.url.base=...`). ⚠️ Si cambia la dirección, los QRs ya impresos dejan de abrir —
  por eso también existe el QR de texto privado.
- **Diseño de la boleta:** `ExportService.exportarTarjetaPdf(...)`.

## 🧰 Tecnologías

| Tecnología | Uso |
|---|---|
| Java 17 + JavaFX 17 | Interfaz gráfica |
| SQLite (jdbc) | Base de datos local, sin servidor |
| Apache PDFBox | Boleta y reportes PDF |
| ZXing | Generación de códigos QR |
| JDK httpserver | Ficha web local por WiFi |
| jpackage | Ejecutable portable para Windows |
