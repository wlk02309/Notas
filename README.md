# Notes / Notas (`com.notas.wlk`)

Aplicación de notas para Android inspirada en **Google Keep**, construida con **Kotlin + Jetpack Compose (Material 3)**. Almacena los datos localmente en **SQLite** (`notas.db`) de forma transparente y utiliza **JSON** como formato único para exportación, importación y respaldos opcionales.

- **Nombre visible:** `Notes` (inglés / predeterminado) y `Notas` (español), siguiendo automáticamente el idioma del sistema operativo.
- **Identificador (package name / applicationId):** `com.notas.wlk`

## Funciones principales

- **Notas de texto y listas de verificación (checklists)** convertibles entre sí.
- **12 colores** adaptados a modo claro y oscuro, más soporte **Material You** (Android 12+).
- **Fijar notas** (secciones *Fijadas* / *Pinned* y *Otras* / *Others*).
- **Etiquetas** (pantalla dedicada para crear, renombrar y eliminar).
- **Archivadas y papelera** (purga automática de la papelera cada 7 días, restaurar, vaciar y *Deshacer*).
- **Búsqueda instantánea**, búsqueda interna dentro de cada nota y filtros por tipo y color.
- **Ordenamiento** (*Personalizado*, *Fecha de creación*, *Fecha de modificación*) y reordenamiento arrastrando notas.
- **Vista de cuadrícula** o **vista de lista**, selección múltiple y compartir contenido.
- **Opciones de visualización configurables:** agregar nuevos elementos al final, mover elementos marcados al final, vistas previas de vínculos enriquecidos, tema y creación de notas de texto por defecto.
- **Copias de seguridad:**
  - **Respaldo Local:** exportar e importar archivos `.json` (retrocompatibles con respaldos anteriores) y copia automática en un único archivo (`respaldo-notas.json`).
  - **Google Drive (opcional, offline-first):** vinculación bajo demanda con el permiso privado `drive.appdata` (`wolke_backup.json`).

## Estructura del respaldo `.json`

```json
{
  "schemaVersion": 1,
  "updatedAt": "2026-12-25T17:00:00Z",
  "labels": ["Personal", "Ideas", "Trabajo"],
  "notes": [
    {
      "id": "uuid",
      "title": "Ejemplo",
      "content": "Texto de la nota",
      "type": "TEXT",
      "checklist": [],
      "color": "SAND",
      "labels": ["Ideas"],
      "isPinned": true,
      "isArchived": false,
      "isTrashed": false,
      "trashedAt": null,
      "createdAt": "2026-12-25T16:55:00Z",
      "updatedAt": "2026-12-25T17:00:00Z"
    }
  ]
}
```

## Compilar el APK

```bash
export JAVA_HOME="$HOME/.local/jdk-17"
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$HOME/.local/gradle/gradle-8.10.2/bin:$PATH"

gradle assembleRelease
```

El APK optimizado se genera en:
`app/build/outputs/apk/release/app-release.apk`
