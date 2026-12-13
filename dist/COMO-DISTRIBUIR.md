# Distribución de la v1.1.0

Estos archivos están compilados y listos. Para convertirlos en un Release oficial
(y que aparezcan en la sección "Releases" con su página de descarga):

1. Descarga estos dos archivos a tu computadora.
2. En GitHub: **Releases > Draft a new release**.
3. Tag: `v1.1.0`  |  Título: `Gestión de Vehículos v1.1.0`
4. Arrastra los dos archivos y publica.

## Archivos

- `GestionVehiculos-Windows-portable.zip` (~70 MB) — **para tu cliente en Windows**:
  incluye su propio Java. Descomprimir > doble clic en `GestionVehiculos.bat`. No se instala nada.
- `gestion-vehiculos-1.1.0.jar` (~27 MB) — para Linux/macOS (requiere Java 17+):
  `java -jar gestion-vehiculos-1.1.0.jar`

## Notas

- El `.exe` con `jpackage`/instalador MSI solo se puede generar desde Windows (WiX).
  El ZIP portable es equivalente en la práctica: cero instalación, doble clic y abre.
- Verificado: el JAR incluye los drivers nativos de SQLite para Windows y el Manifiesto
  con `Main-Class: com.taller.vehiculos.Launcher`.
