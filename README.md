<div align="center">

# 💰 MyWallet

**Control de gastos personales para Android**

Registra tus gastos con su ubicación, fotografía la boleta y mantén tus datos seguros en la nube.

![Java](https://img.shields.io/badge/Java-11-ED8B00?logo=openjdk&logoColor=white)
![Android](https://img.shields.io/badge/Android-12%2B%20(API%2031)-3DDC84?logo=android&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%7C%20Firestore-FFCA28?logo=firebase&logoColor=black)
![Estado](https://img.shields.io/badge/estado-prototipo-orange)

[![Ver video de demostración](https://img.shields.io/badge/▶%20Ver%20video-demostración-red?style=for-the-badge&logo=youtube)](https://youtu.be/FrIo5zCKtKU)

</div>

---

## 📌 Problemática y objetivo

Muchas personas no saben en qué se les va el dinero: anotan sus gastos en papel o en notas sueltas y olvidan dónde y cuándo compraron.

**MyWallet** busca resolverlo con una app simple que permite:

- Registrar cada gasto con **monto, categoría, fecha, método de pago y ubicación GPS**.
- Revisar el detalle de cada gasto en un **mapa** y adjuntar una **foto de la boleta**.
- Compartir un gasto o consultarlo en la web con un toque.
- Mantener los gastos **privados por usuario** y disponibles desde cualquier dispositivo.

> Proyecto académico — Programación Android, Santo Tomás. Es un **prototipo**: prioriza la funcionalidad y la seguridad de los datos.

---

## ✨ Funcionalidades

| Módulo | Qué hace |
|---|---|
| 🔐 **Autenticación** | Registro, inicio y cierre de sesión con correo y contraseña (Firebase Authentication). La sesión se recuerda al reabrir la app. |
| 🧾 **Gastos (Firestore)** | CRUD completo: crear, buscar, listar en tiempo real, actualizar y eliminar con confirmación. |
| 📍 **GPS y mapa** | Al crear un gasto se guarda la latitud y longitud del dispositivo, y el detalle lo muestra en un mapa (OpenStreetMap). |
| 📷 **Multimedia** | Fotografía de la boleta con la cámara y mapa interactivo en el detalle del gasto. |
| ⚙️ **Segundo plano** | El total gastado se calcula en un hilo aparte (`ExecutorService`) sin bloquear la interfaz. |
| ✅ **Validaciones** | Campos obligatorios, formato de correo, contraseña mínima, montos numéricos y mayores a 0, fechas válidas e IDs duplicados. |

---

## 🗺️ Mapa de navegación

```mermaid
flowchart LR
    L[🔐 LoginActivity] -->|explícito| R[📝 RegistroActivity]
    L -->|explícito| M[🧾 MainActivity]
    R -->|explícito| M
    M -->|explícito + putExtra| D[📍 DetalleGastoActivity]
    D -->|resultado: editar| M
    M -->|cerrar sesión| L
    D -.->|implícitos| X[📷 Cámara · 🗺️ Maps · 📤 Compartir · 🔎 Web · ✉️ Correo]
```

---

## 🔗 Listado de Intents

### Explícitos

| # | Origen → Destino | Datos transferidos |
|---|---|---|
| 1 | `LoginActivity` → `RegistroActivity` | — |
| 2 | `LoginActivity` / `RegistroActivity` → `MainActivity` | Sesión iniciada |
| 3 | `MainActivity` → `DetalleGastoActivity` | ID, descripción, monto, categoría, fecha, método de pago, latitud y longitud (`putExtra`) |
| 4 | `DetalleGastoActivity` → `MainActivity` | ID del gasto a editar (`setResult`) |
| 5 | `MainActivity` → `LoginActivity` | Cierre de sesión (limpia la pila de Activities) |

### Implícitos (en `DetalleGastoActivity`)

| # | Acción | Intent |
|---|---|---|
| 1 | 📷 Fotografiar la boleta | `MediaStore.ACTION_IMAGE_CAPTURE` |
| 2 | 🗺️ Ver la ubicación en Google Maps | `ACTION_VIEW` con `geo:lat,lng` |
| 3 | 📤 Compartir el gasto | `ACTION_SEND` (`text/plain`) |
| 4 | 🔎 Buscar el comercio en la web | `ACTION_VIEW` con `https://` |
| 5 | ✉️ Contactar a soporte | `ACTION_SENDTO` con `mailto:` |

---

## 💾 Almacenamiento: Cloud Firestore

Cada usuario tiene sus propios gastos, relacionados mediante su **UID** de Firebase Authentication:

```
usuarios/{uid}/gastos/{idGasto}
```

| Campo | Tipo |
|---|---|
| `id` | String (ej: G001) |
| `descripcion` | String |
| `monto` | Entero (CLP), mayor a 0 |
| `categoria` | String |
| `fecha` | String `dd/MM/aaaa` |
| `metodoPago` | String |
| `latitud`, `longitud` | Número (opcional) |

La lista se actualiza en **tiempo real** con un `SnapshotListener`, y Firestore mantiene una caché local para seguir mostrando los datos ya cargados.

---

## 🔒 Seguridad

- Las contraseñas las administra **Firebase Authentication**; nunca se guardan en Firestore.
- **Reglas de Firestore** ([`firestore.rules`](firestore.rules)):
  - Solo un usuario autenticado puede acceder a datos.
  - Cada usuario solo lee y modifica su propia ruta (`request.auth.uid == uid`).
  - Solo se aceptan los campos permitidos, con descripción no vacía y monto entero mayor a 0.
  - Cualquier otra ruta está bloqueada.
- Permiso de ubicación solicitado en tiempo de ejecución; si se niega, la app sigue funcionando sin ubicación.
- Confirmación antes de eliminar y validación de que el gasto exista antes de actualizarlo o borrarlo.

---

## 🏗️ Arquitectura (MVVM)

```
com.devst.misgastos
├── model/          Gasto
├── repositorio/    AuthRepositorio (Authentication) · GastoRepositorio (Firestore)
├── viewmodel/      AuthViewModel · MainViewModel
└── ui/             LoginActivity · RegistroActivity · MainActivity · DetalleGastoActivity
```

- **Model:** representa los datos.
- **Repositorio:** único lugar que se comunica con Firebase.
- **ViewModel:** valida y expone el estado a la vista con `LiveData`.
- **UI (Activities):** muestra la información y observa los cambios.

**Componentes de interfaz:** LinearLayout, ScrollView, CardView, ListView, TextView, EditText, Button, Spinner, ImageView, DatePicker y MapView.

---

## 🛠️ Requisitos y versiones

| Elemento | Versión |
|---|---|
| Android Studio | Reciente, compatible con AGP 9 |
| Android Gradle Plugin (AGP) | 9.0.1 |
| Gradle | 9.2.1 |
| Java | 11 |
| `compileSdk` / `targetSdk` | 36 |
| `minSdk` | 31 (Android 12) |
| Firebase BoM | 34.4.0 |
| Play Services Location | 21.3.0 |
| osmdroid (mapa) | 6.1.20 |

---

## 🚀 Instalación y ejecución

1. Clonar el repositorio:
   ```bash
   git clone https://github.com/FNRVNGDNR/Wallet.git
   ```
2. Crear un proyecto en [Firebase Console](https://console.firebase.google.com) y registrar una app Android con el paquete `com.devst.misgastos`.
3. Descargar `google-services.json` y copiarlo en `app/` (no se incluye en el repositorio).
4. En Firebase Console:
   - **Authentication** → habilitar *Correo electrónico/contraseña*.
   - **Firestore Database** → crear la base y publicar el contenido de `firestore.rules`.
5. Abrir el proyecto en Android Studio, sincronizar Gradle y ejecutar en un dispositivo o emulador con **Android 12 o superior**.
6. En el emulador, definir una ubicación en *Extended Controls → Location* para probar el GPS.

**APK:** descarga directa en [`apk/MyWallet.apk`](apk/MyWallet.apk) (versión debug, Android 12 o superior). También se puede generar con *Build → Build APK(s)*.

---

## 🧪 Pasos de prueba

| # | Prueba | Pasos | Resultado esperado |
|---|---|---|---|
| 1 | Navegación | Login → Registro → Main → Detalle → Editar → Cerrar sesión | Cada pantalla abre con sus datos y vuelve correctamente |
| 2 | Validaciones | Guardar un gasto con monto vacío, `0` o letras; registrar un correo inválido o una contraseña corta | La app muestra un mensaje de error y no guarda |
| 3 | CRUD Firestore | Crear, buscar, actualizar y eliminar un gasto; repetir un ID | Los cambios se ven en la lista y en Firebase Console; el ID repetido se rechaza |
| 4 | GPS e intents | Crear un gasto con ubicación, abrir el detalle y usar los 5 botones | El mapa muestra el punto y cada botón abre la app correspondiente |
| 5 | Seguridad y permisos | Negar el permiso de ubicación; entrar con otro usuario | Guarda sin ubicación; el segundo usuario no ve los gastos del primero |

---

## 🚧 Próximas mejoras

- Guardar la foto de la boleta y leer sus productos con reconocimiento de texto.
- Presupuestos por categoría con alertas.
- Modo sin conexión con base de datos local.
- Gráficos de gastos por categoría y por mes.
- Recuperación de contraseña.
- Rediseño de la interfaz con Material 3: lista con tarjetas (RecyclerView), colores propios, modo oscuro y pantallas más intuitivas.

---

## 👤 Autor

**Luis** — Estudiante de Informática, Santo Tomás.
