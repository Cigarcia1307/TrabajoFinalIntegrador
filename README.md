# ColectaApp

**Plataforma de colectas indexadas y circulares para cumpleaños escolares**

> **Proyecto Final (Trabajo Final Integrador)** · Tecnicatura Universitaria en Programación a Distancia · UTN · 2026
> **Grupo 138:** Cintia García, Pablo De La Puente y Eugenia Demarchi
> **Tutora:** Sofía Carnevale
> **Estado:** versión final entregada

| | |
|---|---|
| 🌐 **Sistema desplegado** | <https://colectaapp-frontend.onrender.com/> |
| 📄 **Informe final (PDF)** | [`docs/Informe_Final_ColectaApp.pdf`](docs/Informe_Final_ColectaApp.pdf) |
| 🎬 **Video de presentación** | <https://youtu.be/iISROcrc9Wk> |
| 🔑 **Usuarios de prueba** | Ver [Dos formas de arrancar](#dos-formas-de-arrancar-principio-de-año-o-mitad-de-año) |

El servidor gratuito de Render se apaga cuando no se usa: el primer ingreso puede tardar alrededor de un minuto. Entrada rápida: organizadora `juan.perez@gmail.com` / `Admin123!`; familias `maria.gomez@gmail.com`, `carlos.fernandez@gmail.com`, `laura.paz@gmail.com`, `diego.rios@gmail.com` y `ana.suarez@gmail.com`, todas con `Participante123!`.

---

## 📌 Descripción del Proyecto

En los grados de primaria las familias juntan dinero para el regalo de cumpleaños de cada chico. Hoy se resuelve con un grupo de WhatsApp, una planilla y transferencias, y se repiten cuatro problemas: el monto pierde valor con la inflación, nadie sabe con certeza quién pagó, los recordatorios en el grupo exponen a quien todavía no pagó y la tarea de recaudar recae siempre en las mismas familias.

**ColectaApp** organiza todas las colectas del año de un grado: arma la rueda de cumpleaños, asigna quién recauda cada uno, fija el monto en unidades de un índice que el grupo elige una vez por año (nafta, dólar MEP o Cajita Feliz) y lo congela en pesos el día hábil anterior a cada cumpleaños. Cada familia ve solo su propio aporte, y el recaudador confirma los pagos desde un panel.

**Alcance:** la aplicación no mueve dinero. Las transferencias se hacen por fuera, entre cuentas; la aplicación registra el aviso de la familia y la confirmación del recaudador.

### Usuarios

* **Familia (participante):** carga a sus hijos, decide si participa en cada colecta, avisa cuando transfirió y ve solo su propio aporte.
* **Recaudador:** no es un rol fijo, sino una condición que rota con cada colecta. Ve los aportes de todos, confirma los pagos, copia recordatorios y cierra la colecta.
* **Organizadora (administradora):** invita a las familias, abre y cierra la votación del índice, carga precios sin fuente automática, arma la rueda del año y es la única que puede anular un pago confirmado.

---

## 🎯 Objetivos del Proyecto

**Objetivo general:** desarrollar una aplicación web que permita a un grupo de familias organizar las colectas de cumpleaños de un ciclo lectivo, con montos que se actualizan según un índice de referencia y un registro claro de aportes y pagos.

**Objetivos específicos:**

* Registrar a las familias por invitación y autenticarlas con roles de administradora y participante.
* Generar las colectas del ciclo a partir de los cumpleaños y asignar recaudadores de forma rotativa y equitativa.
* Permitir que el grupo vote una vez por ciclo el índice de referencia y la cantidad de unidades.
* Obtener la cotización del índice desde fuentes automáticas cuando existan y congelar el monto el día hábil anterior al cumpleaños.
* Registrar la participación y los pagos respetando la privacidad de cada aporte, sin que una sola persona pueda alterar un pago confirmado.

---

## ✨ Características Principales

* **Ingreso por invitación:** la organizadora genera un código por familia (uso único, vence a los 7 días) y cada familia crea su cuenta.
* **Hijos con validación:** cada familia carga a sus hijos (de 6 a 18 años). Una corrección de fecha queda pendiente hasta que la aprueba la organizadora.
* **Rueda del año:** una colecta por cada hijo, en orden de cumpleaños. La organizadora ve una vista previa con quién recauda cada uno antes de confirmarla.
* **Recaudador rotativo con rotación justa:** el primer cumpleaños lo recauda una familia voluntaria (titular o suplente); cada colecta siguiente, la familia del cumpleaños anterior. El turno que le volvería a tocar a la voluntaria pasa a la familia del último cumpleaños, así nadie recauda dos veces.
* **Índice votado una vez por año:** nafta súper YPF, dólar MEP o Cajita Feliz, con la cantidad de unidades. El resultado queda fijo todo el ciclo.
* **Congelamiento automático:** el monto en pesos se fija el día hábil anterior al cumpleaños (unidades × valor del índice). Antes se muestra un monto estimado.
* **Pago en tres pasos:** la familia decide si participa, avisa "Ya transferí" (con número de operación opcional) y el recaudador confirma. Un pago confirmado queda trabado: solo la organizadora puede anularlo, y queda registrado.
* **Cierre de colectas:** automático cuando todas decidieron y las que participan pagaron, o a los 30 días del cumpleaños; el recaudador también puede cerrarla antes.
* **Privacidad:** cada familia ve solo su aporte y no ve mails, teléfonos ni aportes de las demás. El alias del recaudador lo ve quien tiene un aporte en esa colecta.
* **Recordatorios sin exponer:** avisos dentro de la aplicación que suben de tono con los días, y mensajes para WhatsApp listos para copiar (uno general sin nombres y uno individual).
* **Ayuda al primer ingreso:** bienvenida que explica la idea, los roles y el año (se muestra una sola vez por cuenta) y lista de "Primeros pasos" para la organizadora.

---

## 🛠️ Arquitectura y Aspectos Técnicos

Cliente web (SPA) en React que consume una API REST en Spring Boot. El backend concentra todas las reglas de negocio y de autorización, y es el único que accede a MongoDB y a las fuentes externas de cotizaciones. Detalle en [`docs/arquitectura.md`](docs/arquitectura.md) y en la sección 4 del [informe](docs/Informe_Final_ColectaApp.pdf).

* **Patrón Strategy:** una implementación de `CotizacionStrategy` por índice (`NaftaYpfStrategy`, `DolarMepStrategy`, `CajitaFelizStrategy`). Si una fuente falla, se usa el último precio cargado por la organizadora.
* **Tareas programadas:** archivo diario de la cotización del índice vigente y congelamiento de las colectas del día (con recuperación de las atrasadas), y cierre automático de colectas.
* **Seguridad:** JWT firmado (24 h), contraseñas con BCrypt, registro solo por invitación, autorización por rol en Spring Security y por recurso en los servicios.
* **Concurrencia:** un índice único por colecta en `precio_referencia` impide congelar dos veces si el congelamiento manual y el automático corren a la vez.

---

## 🗂️ Esquema de la Base de Datos

Modelo documental en MongoDB Atlas. Partió del esquema aprobado en Bases de Datos II — `padres` (con `hijos` embebidos), `colecta_cumpleanos` (con `aportes` embebidos) y `precio_referencia` — y se amplió de forma aditiva con `ciclos_lectivos`, `votacion_indice`, `postulaciones_voluntarios`, `cotizacion_cargada`, `cotizacion_historica` e `invitaciones`. No hay migraciones: el backend crea las colecciones y los datos al arrancar (ver los dos modos más abajo). Detalle completo de campos, justificación de embedding/linking y datos de ejemplo en [`database/esquema_base_datos.md`](database/esquema_base_datos.md).

```mermaid
erDiagram
    PADRES {
        ObjectId _id
        string nombre
        string apellido
        string email
        string telefono
        string cbu_alias
        boolean activo
    }
    HIJOS {
        string nombre
        date fecha_nacimiento
    }
    COLECTA_CUMPLEANOS {
        ObjectId _id
        number ciclo_lectivo
        date fecha_cumpleanos
        string beneficiario_nombre
        ObjectId padre_id
        ObjectId recaudador_id
        number monto_individual_pesos
        number monto_total_objetivo
        string estado_colecta
        number orden_en_la_rueda
        boolean es_primera_voluntaria
        string indice_referencia
        number cantidad_unidades "se fija al congelar"
        boolean activo
    }
    APORTES {
        ObjectId padre_id
        boolean participa "true, false o null (sin definir)"
        number monto_pagado
        date fecha_pago
        boolean pagado
    }
    PRECIO_REFERENCIA {
        string indice
        date fecha
        number valor_unitario_ars
    }
    COTIZACION_CARGADA {
        ObjectId _id
        string indice
        date fecha
        number valor_unitario_ars
        string cargada_por
    }
    VOTACION_INDICE {
        ObjectId _id
        number ciclo_lectivo
        string estado "abierta o cerrada"
        ObjectId creada_por
        date fecha_apertura
        date fecha_cierre
        string indice_elegido
        number cantidad_unidades
    }
    OPCIONES {
        string indice
        number cantidad_unidades
    }
    VOTOS {
        ObjectId padre_id
        string indice
        date fecha
    }

    PADRES ||--o{ HIJOS : "embebe (array hijos)"
    PADRES ||--o{ COLECTA_CUMPLEANOS : "beneficiario (padre_id)"
    PADRES ||--o{ COLECTA_CUMPLEANOS : "recaudador (recaudador_id)"
    COLECTA_CUMPLEANOS ||--o{ APORTES : "embebe (array aportes)"
    PADRES ||--o{ APORTES : "aporta (padre_id)"
    VOTACION_INDICE ||--|{ OPCIONES : "embebe (array opciones)"
    VOTACION_INDICE ||--o{ VOTOS : "embebe (array votos)"
    PADRES ||--o{ VOTOS : "vota (padre_id)"
```

> La relación entre `precio_referencia.indice` y `colecta_cumpleanos.indice_referencia` es lógica (por string), no por ObjectId, y no se representa arriba por no ser una referencia formal de la base.

> `votacion_indice` y `colecta_cumpleanos.cantidad_unidades` también son extensiones aditivas: guardan cuántas unidades del índice aporta cada participante (ej. 5 litros de nafta). Se vota una sola vez por ciclo lectivo y el resultado no cambia durante el año. El índice y la cantidad se copian a cada colecta al congelar su monto, para que cada colecta conserve con qué valores se cobró. Detalle en [`database/esquema_base_datos.md`](database/esquema_base_datos.md) (secciones 2.4 y 4).

> El campo `participa` en `aportes[]` es una extensión aditiva sobre el esquema ya aprobado en Bases de Datos II (no modifica ni elimina campos existentes): permite distinguir "decidió no participar" de "todavía no respondió", algo que antes solo se infería de la ausencia de la entrada.

---

## 📦 Módulos del Backend

El backend se organiza en seis módulos funcionales, uno por paquete. Cada uno se detalla con su objetivo, clases principales y endpoints REST.

### Módulo 1 · Autenticación y Roles
Gestiona el acceso y diferencia permisos. Roles de sistema: `ADMINISTRADOR` y `PARTICIPANTE` ("Recaudador" no es un rol de acceso, es una condición rotativa determinada por `recaudador_id`). Alta por invitación: la organizadora genera un código de uso único que vence a los 7 días, y la familia se registra con él. La marca de bienvenida vista se guarda en la cuenta.
**Clases:** `AuthController`, `JwtService`, `SecurityConfig`, `Rol` (enum), `InvitacionService`.
```
POST   /api/auth/invitaciones
POST   /api/auth/registro
POST   /api/auth/login
GET    /api/auth/me
PATCH  /api/auth/me/bienvenida
```

### Módulo 2 · Participantes
Administra padres e hijos (beneficiarios) embebidos. Cada participante puede editar su propio perfil y agregar beneficiarios; los cambios de fecha de nacimiento solicitados por un padre quedan pendientes hasta que un administrador los apruebe o rechace. Solo un administrador puede modificar directamente beneficiarios de otros participantes, crear participantes o darles de baja. Baja lógica vía `activo`.
**Clases:** `Participante`, `Beneficiario`, `ParticipanteController`, `ParticipanteService`, `ParticipanteRepository`.
```
POST   /api/participantes (solo administrador)
GET    /api/participantes
GET    /api/participantes/{id}
PUT    /api/participantes/{id} (propio o administrador)
PATCH  /api/participantes/{id}/baja (solo administrador)
POST   /api/participantes/{id}/beneficiarios (propio o administrador)
PATCH  /api/participantes/{id}/beneficiarios/{indice}/solicitud-fecha (propio o administrador)
PATCH  /api/participantes/{id}/beneficiarios/{indice}/aviso-visto (propio o administrador)
PATCH  /api/participantes/{id}/beneficiarios/{indice}/aprobar-fecha (solo administrador)
PATCH  /api/participantes/{id}/beneficiarios/{indice}/rechazar-fecha (solo administrador)
```
La fecha solicitada se guarda en `fecha_nacimiento_solicitada`; no reemplaza la fecha vigente hasta la aprobación. Al aprobar, si la colecta del ciclo activo sigue abierta y no tiene aportes pagados, se actualiza su fecha y se invalida cualquier congelamiento previo para que el scheduler vuelva a congelar en la fecha prevista. Si ya hay al menos un aporte pagado, se conserva sin cambios la fecha y el monto congelado de esa colecta; el nuevo cumpleaños queda vigente para los ciclos siguientes. Los pagos se entienden como pagos registrados en la aplicación por el recaudador.

### Módulo 3 · Colectas
Ciclos lectivos, postulación de voluntarios y armado de la rueda del año: una colecta por cada hijo de las familias activas, en orden de cumpleaños. La asignación de recaudadores (con la rotación justa) está aislada en `AsignacionRecaudadorService`.
**Clases:** `Colecta`, `CicloLectivo`, `PostulacionVoluntario`, `ColectaController`, `CicloLectivoController`, `PostulacionVoluntarioController`, `ColectaService`, `AsignacionRecaudadorService`, `PostulacionVoluntarioService`.
```
GET    /api/ciclos
GET    /api/ciclos/{anio}/rueda                 # solo ADMINISTRADOR: vista previa o rueda armada
POST   /api/ciclos/{anio}?primerVoluntarioId=…  # solo ADMINISTRADOR: arma la rueda (una vez por ciclo)
PUT    /api/ciclos/{anio}/rueda/voluntario      # solo ADMINISTRADOR: cambia quién recauda el primer cumple (sin cobros)
GET    /api/colectas?ciclo=2026
GET    /api/colectas/{id}
GET    /api/colectas/{id}/recaudador
POST   /api/voluntarios/{anio}                  # la familia se postula (1.ª titular, 2.ª suplente)
GET    /api/voluntarios/{anio}/mi-postulacion
DELETE /api/voluntarios/{anio}/mi-postulacion   # cancela; el suplente pasa a titular
```

> El `recaudador_id` que asigna este módulo es la base del chequeo de autorización del Módulo 6: quién puede ver el estado de todos los aportes de una colecta se resuelve comparando el usuario logueado contra este campo, no con el rol genérico de JWT.

### Módulo 4 · Índices de Referencia (patrón Strategy)
Resuelve la cotización de cada índice sin acoplar el servicio de colectas a uno en particular. El índice **y la cantidad de unidades** por participante (ej. 5 litros de nafta) se fijan por **una única votación** de todos los participantes al inicio del ciclo lectivo y **no se modifican durante el año**, para que todos los cumpleañeros reciban lo mismo en unidades.
**Clases:** `Indice` (enum), `CotizacionStrategy` (interfaz), `NaftaYpfStrategy`, `DolarMepStrategy`, `CajitaFelizStrategy`, `CotizacionService`, `CotizacionCargada`, `VotacionIndice`, `VotacionIndiceService`, `IndiceController` (paquete `backend/.../indices`).

**De dónde sale cada cotización (una Strategy por índice):** lo que se puede obtener solo, se obtiene solo; lo que no tiene fuente pública, lo carga un administrador.

| Índice | Fuente | Strategy |
|---|---|---|
| Dólar MEP | **Automática:** API pública (`app.cotizaciones.dolar-mep-url`, por defecto dolarapi.com, dólar bolsa) | `DolarMepStrategy` |
| Nafta súper YPF | **Automática:** datos abiertos oficiales "Precios vigentes en surtidor" (Resolución 314/2016, Secretaría de Energía). Descarga el CSV (`app.cotizaciones.nafta-csv-url`, ya configurado por defecto), filtra YPF + nafta súper + horario diurno + provincia (`app.cotizaciones.nafta-provincia`), descarta las estaciones que no actualizan su precio (más de 30 días antes del dato más reciente) y toma la mediana. Guarda el resultado 6 horas. El dato es tan reciente como lo publique Energía: la fecha que se muestra es la del precio más nuevo del archivo. | `NaftaYpfStrategy` |
| Cajita Feliz | **Manual:** no hay fuente pública; un administrador carga el precio en la pantalla de Índice | `CajitaFelizStrategy` |

Si una fuente automática falla (o la URL no está configurada), su Strategy usa el último precio cargado por un administrador (colección `cotizacion_cargada`). Agregar o cambiar la fuente de un índice es cambiar solo su Strategy: el resto del sistema usa `CotizacionService` sin saber de dónde sale el valor.

Las fuentes automáticas configuradas exponen cotizaciones actuales, no una consulta histórica por fecha. Por eso el backend archiva diariamente el valor que efectivamente devuelve cada fuente, conservando la fecha informada por ella (`cotizacion_historica`); no le asigna una fecha distinta. Si falta la fecha prevista, un administrador puede cargar el dato histórico real con esa fecha. Sin un valor exacto archivado o cargado, el congelamiento queda pendiente y no usa una cotización actual como reemplazo.
```
GET    /api/indices                            # catálogo de índices (nombre y unidad)
GET    /api/indices/vigente                    # índice y cantidad elegidos para el ciclo actual (404 si todavía no se votó)
GET    /api/indices/votacion                   # votación abierta del ciclo: opciones, resultados y mi voto (204 si no hay)
POST   /api/indices/votacion                   # solo ADMINISTRADOR: abre la votación del ciclo (409 si el ciclo ya tiene una)
POST   /api/indices/votar                      # un voto por participante (409 si ya votó)
POST   /api/indices/votacion/cerrar            # solo ADMINISTRADOR: la más votada queda fija para todo el ciclo
GET    /api/indices/{indice}/cotizacion-actual # valor de hoy de 1 unidad, según su Strategy (503 si no hay ninguno)
POST   /api/indices/{indice}/cotizaciones      # solo ADMINISTRADOR: carga un precio a mano (fuente de la Cajita Feliz y respaldo de los automáticos)
```

> Para el Módulo 5: la votación cerrada devuelve el índice y la cantidad elegidos para un ciclo; `CotizacionService.obtenerCotizacionHistorica(indice, fechaPrevista)` exige el dato exacto para calcular `monto_individual_pesos = cantidad_unidades × valor_unitario_ars`.

### Módulo 5 · Congelamiento de Montos
El scheduler archiva la cotización disponible cada día y procesa colectas pendientes cuya fecha prevista ya llegó, incluso si quedó atrás. Para congelar exige una cotización archivada o cargada manualmente con fecha exactamente igual al día hábil previsto; guarda fecha prevista, fecha real de ejecución y fecha/valor de la cotización en `precio_referencia`. En ese mismo momento copia a la colecta el `indice_referencia` y la `cantidad_unidades` de la votación cerrada del ciclo (Módulo 4): `monto_individual_pesos = cantidad_unidades × valor_unitario_ars`. El calendario vigente considera días laborables de lunes a viernes; no hay una fuente/calendario de feriados configurada.
**Clases:** `CongelamientoScheduler`, `PrecioReferencia`, `CongelamientoService`, `CotizacionHistorica`.
```
GET    /api/precios-referencia?indice=nafta_ypf&fecha=2026-06-29
POST   /api/precios-referencia/congelar/{colectaId}
```

### Módulo 6 · Aportes y Pagos
Registra la decisión de participación (`participa`) y el estado de pago de cada participante por colecta, resolviendo el problema de transparencia planteado en la propuesta original. Aplica una regla de visibilidad por autorización a nivel de recurso: cada participante ve únicamente su propia entrada; el recaudador de esa colecta puntual (`recaudador_id`, Módulo 3) ve el estado de todos y el resumen agregado, y la organizadora ve todos los aportes para poder intervenir ante un conflicto. Este filtro se resuelve siempre en el backend — nunca alcanza con ocultarlo en el frontend, porque la respuesta completa quedaría expuesta a cualquiera que inspeccione la llamada a la API.
**Clases:** `Aporte` (embebido, con campo `participa`), `AporteController`, `AporteService` (paquete `backend/.../aportes`). La deuda pendiente la resuelve `AporteService`; no hizo falta un `ReporteDeudaService` aparte.
```
GET    /api/colectas/{id}/aportes                         # recaudador y organizadora: todos · familia: solo el suyo
PATCH  /api/colectas/{id}/aportes/{padreId}               # participación (familia), confirmación del pago (recaudador) o anulación (organizadora)
POST   /api/colectas/{id}/aportes/{padreId}/transferencia # la familia avisa que transfirió (número de operación opcional)
GET    /api/colectas/{id}/resumen                         # solo recaudador
GET    /api/colectas/{id}/deuda-pendiente                 # solo recaudador
POST   /api/colectas/{id}/cerrar                          # solo recaudador, con el monto fijado
```

**Reglas que aplica el backend:** cada familia responde por sí misma; solo el recaudador confirma pagos y solo con el monto congelado; un pago confirmado queda trabado (el recaudador no lo deshace y la familia no cambia su participación); solo la organizadora lo anula y queda registrado cuándo; en una colecta cerrada no se modifica nada. Una tarea programada cierra las colectas cuando todas decidieron y las que participan pagaron, o a los 30 días del cumpleaños.

**Aportes de cada colecta:** las colectas que genera el Módulo 3 nacen sin aportes. La primera vez que se consultan, `AporteService` crea uno por cada participante activo, menos el padre del cumpleañero, con `participa: null` y `pagado: false`. Si después se suma un participante, también se le agrega su aporte (solo en colectas abiertas).

**Privacidad:** en `Colecta` el campo `aportes` lleva `@JsonIgnore`, así `GET /api/colectas` no expone el estado de todos; los aportes solo se consultan por estos endpoints, que aplican la regla de visibilidad.

**Recordatorios de pago (dentro del MVP, sin mails):** se resuelven en el frontend con los datos que ya devuelven estos endpoints, sin campos ni endpoints nuevos. Al participante que todavía no pagó le aparece un aviso desde que el monto se congela, que sube de tono según los días que pasaron desde el cumpleaños (el festejo y la entrega del regalo suelen ser posteriores). El recaudador tiene dos botones para copiar texto: un recordatorio para el grupo de WhatsApp **sin nombres** (respeta la regla de visibilidad) y uno individual junto a cada pendiente, para mandar por privado.

### Fuera de alcance

**Módulo 7 · Notificaciones** — enviar automáticamente por mail/push los recordatorios de pago que en el MVP se muestran dentro de la aplicación (Módulo 6), disparados tras el congelamiento (Módulo 5). Documentado como ampliación futura incremental; no requiere cambios en el esquema de datos.

### Responsables por módulo


- **Cintia:** Participantes y Colectas; privacidad de los datos de las familias, página del grupo y menú de navegación.
- **Pablo:** Autenticación y Roles, Congelamiento de Montos, pulido de la interfaz y despliegue en Render.
- **Eugenia:** Arquitectura del frontend y sistema de diseño, Índices de Referencia y Aportes y Pagos; revisión del flujo completo y sus correcciones (rueda del año y voluntarios, rotación justa, circuito de pago, cierre de colectas, ayuda al primer ingreso, datos de demostración).


---

## 🏗️ Tecnologías Utilizadas

| Componente | Tecnología | Para qué / por qué |
|---|---|---|
| **Frontend** | React 19 + TypeScript + Vite | Interfaz modular por componentes; los tipos detectan errores contra el contrato de la API; Vite para desarrollo y build. |
| **Estilos** | Tailwind CSS v4 (sistema de diseño "Confeti") | Tokens propios de color, tipografía y espaciado compartidos por todo el equipo. Ver [`docs/diseno.md`](docs/diseno.md). |
| **Navegación e íconos** | React Router · Lucide | Rutas protegidas por sesión y rol; un set único de íconos. |
| **Calidad (frontend)** | ESLint · Prettier | Reglas de React Hooks y formato consistente. |
| **Backend** | Java 21 + Spring Boot 4 | Java de la cursada, POO, seguridad y tareas programadas. |
| **Seguridad** | Spring Security + OAuth2 Resource Server (JWT) + BCrypt | Autenticación sin estado y autorización por rol y por recurso. |
| **Persistencia** | Spring Data MongoDB + MongoDB Atlas | Modelo documental aprobado en Bases de Datos II, sin administrar un servidor. |
| **Construcción y pruebas** | Gradle · JUnit 5 · Mockito · AssertJ | Dependencias, build y 93 pruebas automáticas. |
| **Servicios externos** | DolarApi · Datos abiertos de la Secretaría de Energía | Cotización del dólar MEP y de la nafta súper YPF. |
| **Despliegue** | Render (frontend como Static Site, backend como Web Service con Docker) | Despliegue desde el repositorio sin administrar servidores. |
| **Control de versiones** | Git + GitHub | Repositorio único, Issues y Pull Requests. |

---

## 🚀 Cómo correr el proyecto en local

**Requisitos:** Java 21, Node 22 y MongoDB, ya sea local (`mongodb://localhost:27017`) o un cluster de Atlas. El backend usa el Gradle Wrapper del repo, así que no hace falta instalar Gradle.

### Variables de entorno del backend

Los valores reales **nunca** se escriben en archivos del repo. Se exportan en la terminal antes de arrancar. Todas están listadas en [`backend/.env.example`](backend/.env.example).

| Variable | Obligatoria | Qué es |
|---|---|---|
| `MONGODB_URI` | Sí | Conexión a MongoDB. Local: `mongodb://localhost:27017`. Atlas: `mongodb+srv://usuario:contraseña@cluster...` |
| `JWT_SECRET` | Sí | Clave para firmar las sesiones, de al menos 32 caracteres. Se puede generar con `openssl rand -base64 48`. |
| `SPRING_MONGODB_DATABASE` | No | Nombre de la base. Por defecto es `gestion_cumpleanos`. Conviene usar una base distinta para cada modo (ver abajo). |
| `SPRING_PROFILES_ACTIVE` | No | `desde-cero` para arrancar a principio de año. Si no se define, arranca la demo. |
| `CICLO_ANIO` | No | Solo para desde cero: el año del ciclo lectivo. Por defecto, el año actual. |
| `ORGANIZADORA_EMAIL` / `ORGANIZADORA_PASSWORD` | No | Solo para desde cero: la cuenta de la organizadora. Por defecto, `organizadora@colectaapp.com` / `Organizadora123!`. |

Los comandos de esta sección son para **Git Bash**. En CMD, cada `export X=valor` se escribe `set X=valor` y `./gradlew` se escribe `gradlew`.

### Dos formas de arrancar: principio de año o mitad de año

ColectaApp acompaña un ciclo lectivo completo. El grupo se arma a principio de año y las colectas se cobran y se cierran durante el año. Para poder mostrar las dos etapas, el backend arranca de dos formas, y cada una usa su propia base de datos para que los datos no se mezclen.

| | **A. Mitad de año (demo)** | **B. Principio de año (desde cero)** |
|---|---|---|
| Para qué sirve | Ver la app en uso: colectas cerradas, una cobrándose y otras por venir | Ver cómo la organizadora arma el grupo, la votación y la rueda del año |
| Perfil | Ninguno | `SPRING_PROFILES_ACTIVE=desde-cero` |
| Base sugerida | `colectaapp_demo` | `colectaapp_desde_cero` |
| Qué carga al arrancar | Seis familias con sus hijos, la rueda armada, la votación cerrada, los voluntarios y los precios | Solo el ciclo lectivo y la cuenta de la organizadora |
| Al reiniciar el backend | Las seis familias y sus colectas vuelven al estado inicial | Se conserva todo lo que se cargó |

#### A. Mitad de año: datos de demostración

```bash
cd backend
export MONGODB_URI="mongodb://localhost:27017"
export SPRING_MONGODB_DATABASE=colectaapp_demo
export JWT_SECRET=$(openssl rand -base64 48)
unset SPRING_PROFILES_ACTIVE CICLO_ANIO
./gradlew bootRun
```

Las fechas de la demo se calculan a partir del día en que se arranca, así que siempre se ve el mismo momento del año:

- **Tres colectas cerradas:** Tomás, Sofía y Valentina.
- **Una colecta cobrándose:** Martina. El monto ya está fijado y el plazo de pago está vencido: algunas familias pagaron, una participa pero todavía no pagó, otra no participa y otra no respondió.
- **Dos próximas:** Benjamín y Camila, con el monto todavía estimado.
- **Votación del índice cerrada:** se eligieron 5 litros de nafta súper YPF.

| Usuario | Contraseña | Rol en la demo | Qué conviene mirar |
|---|---|---|---|
| `juan.perez@gmail.com` | `Admin123!` | Organizadora (administradora), papá de Tomás | La Rueda del año, el Grupo con los datos de todos, los pagos de cada colecta y cómo se anula un pago, el Índice y la carga de precios |
| `maria.gomez@gmail.com` | `Participante123!` | Voluntaria titular: recaudó el primer cumple (Tomás) | En Aportes, la colecta de Martina sin pagar: el aviso de pago vencido y el botón "Ya transferí" |
| `carlos.fernandez@gmail.com` | `Participante123!` | Recaudador de la colecta de Martina | En Aportes, el panel del recaudador: confirmar pagos, copiar recordatorios y cerrar la colecta |
| `laura.paz@gmail.com` | `Participante123!` | Mamá de Martina | No aporta en la colecta de su hija |
| `diego.rios@gmail.com` | `Participante123!` | Voluntario suplente | No participa en la colecta de Martina |
| `ana.suarez@gmail.com` | `Participante123!` | Recaudó la colecta de Valentina por la rotación justa | Todavía no respondió si participa en la de Martina |

#### B. Principio de año: desde cero

```bash
cd backend
export MONGODB_URI="mongodb://localhost:27017"
export SPRING_MONGODB_DATABASE=colectaapp_desde_cero
export JWT_SECRET=$(openssl rand -base64 48)
export SPRING_PROFILES_ACTIVE=desde-cero
export CICLO_ANIO=2027
./gradlew bootRun
```

`CICLO_ANIO` es opcional. Si se prueba hacia fin de año, conviene poner el año siguiente: así todos los cumpleaños quedan por delante, como en marzo.

Al arrancar se crea solo la cuenta de la organizadora, `organizadora@colectaapp.com` / `Organizadora123!`. El recorrido del año es este:

1. **La organizadora entra.** La bienvenida explica la idea y los roles, y en Inicio aparece la lista "Primeros pasos", que se va tildando sola.
2. **Carga a su hijo o hija** en Mis hijos. La organizadora también es una familia del grado.
3. **Invita a las familias.** En Perfil genera un código de invitación para cada familia y se lo manda, por ejemplo por WhatsApp.
4. **Cada familia crea su cuenta.** En la pantalla de ingreso elige "¿Tenés una invitación? Crear cuenta" y usa el código. Después carga a sus hijos (de 6 a 18 años) y, si quiere, se postula como voluntaria desde Inicio. La primera que se postula queda como titular y la segunda como suplente.
5. **Votación del índice.** La organizadora la abre en Índice, cada familia vota y la organizadora la cierra.
6. **Rueda del año.** En Rueda, la organizadora ve la vista previa con quién recauda cada cumpleaños, elige qué familia recauda el primero y arma la rueda. Desde ese momento, Colectas muestra el año completo.

Cada usuario tiene que entrar en un navegador distinto, o en ventanas de perfiles distintos. Si no, las sesiones se pisan.

**Para volver a empezar de cero**, alcanza con cambiar `SPRING_MONGODB_DATABASE` por un nombre nuevo, o con borrar la base. Por ejemplo, desde MongoDB Compass, o con `mongosh colectaapp_desde_cero --eval "db.dropDatabase()"`.

### Frontend

```bash
cd frontend
npm install
cp .env.example .env.local
npm run dev
```

En `frontend/.env.local` hay que poner `VITE_USAR_MOCKS=false` y `VITE_API_URL=http://localhost:8080` para usar el backend. Con `VITE_USAR_MOCKS=true` el frontend funciona sin backend, con datos de prueba propios. Más detalle en [`frontend/README.md`](frontend/README.md).

### Pruebas automáticas

Las pruebas usan JUnit 5, Mockito y AssertJ. Se corren desde la carpeta `backend`, con las variables de entorno cargadas:

```bash
./gradlew test
```

Las pruebas de los módulos reemplazan los repositorios por *mocks*, así que no necesitan base de datos. Solo `BackendApplicationTests`, que levanta la aplicación completa, necesita MongoDB y las variables `MONGODB_URI` y `JWT_SECRET`. El reporte queda en `backend/build/reports/tests/test/index.html`.

| Prueba | Qué comprueba |
|---|---|
| `aportes/AporteServiceTest` | Regla de visibilidad (participante, recaudador y organizadora); creación de aportes sin la familia del cumpleañero y sin duplicados; aviso de transferencia; confirmación del pago solo por el recaudador y con el monto fijado; el pago confirmado queda trabado y solo la organizadora lo anula; resumen; cierre automático y manual de la colecta. |
| `colectas/AsignacionRecaudadorServiceTest` | Rotación del recaudador: la familia del cumple anterior recauda el siguiente, y la rotación justa del turno de la familia voluntaria. |
| `colectas/ColectaServiceTest` | Armado de la rueda del año (una sola vez por ciclo) y cambio de la familia que recauda el primer cumple mientras no empezó el cobro. |
| `colectas/PostulacionVoluntarioServiceTest` | Cancelación de una postulación: el suplente pasa a titular; con la rueda armada, el primer cumple pasa al suplente; no se puede cancelar sin suplente que reemplace ni con cobros registrados. |
| `participantes/ParticipanteServiceTest` | Permisos sobre los datos propios y ajenos, carga de hijos, pedidos de cambio de fecha que aprueba la organizadora y validación de la edad (de 6 a 18 años). |
| `congelamiento/CongelamientoServiceTest` | Cálculo del día hábil anterior al cumpleaños, congelamiento con la cotización de esa fecha, recuperación de colectas vencidas, no congelar con la votación abierta ni dos veces la misma colecta. |
| `indices/votacion/VotacionIndiceServiceTest` | Una sola votación por ciclo, voto único, gana la más votada y el empate lo decide la organizadora. |
| `indices/cotizaciones/NaftaYpfStrategyTest` y `CotizacionServiceTest` | Lectura del CSV de la nafta, mediana y descarte de precios viejos; uso de cotizaciones guardadas y del precio cargado a mano. |

---

## ☁️ Despliegue

| Componente | Dónde |
|---|---|
| Frontend | Render (Static Site): <https://colectaapp-frontend.onrender.com/> |
| Backend | Render (Web Service, con el [`Dockerfile`](Dockerfile) del repositorio), consumido por el frontend |
| Base de datos | MongoDB Atlas (cluster M0) |

En el sistema desplegado está cargada la **demo de mitad de año** (ver arriba). El plan gratuito de Render apaga el servidor cuando no se usa: el primer ingreso tarda y, al volver a arrancar, los datos de demostración vuelven a su estado inicial.

---

## ⚠️ Limitaciones

* Maneja un solo grupo (un grado) con una organizadora fija.
* La rueda se arma una vez por año: una familia que se suma después no entra en la rueda ya armada.
* No hay una fecha límite para cargar a los hijos: la organizadora decide cuándo armar la rueda, y la aplicación le avisa qué familias todavía no cargaron.
* El día hábil anterior al cumpleaños contempla fines de semana, no feriados.
* La fuente pública de la nafta no estaba disponible al cierre del proyecto (error 404, verificado el 7/12/2026): el índice funciona con el precio cargado por la organizadora. La Cajita Feliz también depende de la carga manual.
* La aplicación no mueve dinero ni puede verificar que una transferencia se haya hecho: registra lo que avisa la familia y lo que confirma el recaudador.
* Los recordatorios funcionan dentro de la aplicación y por mensajes copiados a WhatsApp; no hay envío automático por correo o push.
* El problema se validó con la experiencia del equipo, sin encuestas ni pruebas con usuarios externos.

---

## 🔭 Evolución futura

* **Varios grupos por instalación**, cada uno con su organizadora. Se desarrolló como propuesta en las ramas `feature/multigrupos*`; el equipo decidió entregar la versión de un solo grupo, completa y probada. Detalle en [`MEJORAS_PROPUESTAS.md`](MEJORAS_PROPUESTAS.md).
* **Integración con un medio de pago**, para que cada familia pague desde la aplicación y el pago quede confirmado de forma automática, sin depender del recaudador.
* **Notificaciones automáticas** por correo o push (Módulo 7).
* **Feriados** en el cálculo del día hábil e **incorporación de familias** a una rueda ya armada.
* **Prueba piloto** con un grado real y encuesta a familias y organizadoras.
* **Otros tipos de colecta** (por ejemplo, regalos en una empresa), separando un núcleo común de las reglas de cada tipo.

---

## 📚 Documentación

| Documento | Contenido |
|---|---|
| [`docs/Informe_Final_ColectaApp.pdf`](docs/Informe_Final_ColectaApp.pdf) | Informe final: problema, objetivos, modelo, arquitectura, implementación, pruebas, resultados y cómo probar el sistema |
| [Video de presentación](https://youtu.be/iISROcrc9Wk) | Explicación y demo del sistema |
| [`database/esquema_base_datos.md`](database/esquema_base_datos.md) | Colecciones, campos, relaciones e índices de MongoDB |
| [`database/`](database) | Exportaciones JSON de ejemplo del esquema original |
| [`docs/arquitectura.md`](docs/arquitectura.md) | Arquitectura y despliegue |
| [`docs/diseno.md`](docs/diseno.md) | Sistema de diseño "Confeti" y uso de Tailwind |
| [`docs/listado-modulos.md`](docs/listado-modulos.md) | Listado de módulos (2.ª entrega) |
| [`docs/evidencias/`](docs/evidencias) | Capturas de pantalla y de pruebas |
| [`frontend/README.md`](frontend/README.md) | Detalle del frontend y del modo con datos de prueba |
| [`MEJORAS_PROPUESTAS.md`](MEJORAS_PROPUESTAS.md) | Propuesta de varios grupos por instalación |
| [`backend/.env.example`](backend/.env.example) · [`frontend/.env.example`](frontend/.env.example) | Variables de entorno, sin valores reales |

---

## 📂 Estructura del Repositorio

```text
TrabajoFinalIntegrador/
├── frontend/                 # React + TypeScript + Vite + Tailwind CSS
│   ├── src/
│   │   ├── app/              # Router y layout principal
│   │   ├── components/ui/    # Componentes base del sistema de diseño
│   │   ├── features/         # Un módulo por carpeta (auth, colectas, aportes, índices…)
│   │   ├── services/         # Cliente de la API y datos de prueba (mocks)
│   │   └── styles/           # Tokens de diseño
│   └── .env.example
├── backend/                  # Java 21 + Spring Boot
│   ├── src/main/java/...     # Un paquete por módulo: auth, participantes, colectas, indices, congelamiento, aportes
│   ├── src/test/java/...     # 93 pruebas automáticas
│   ├── build.gradle
│   └── .env.example
├── database/                 # Esquema documental y exportaciones de ejemplo
├── docs/                     # Informe final, arquitectura, diseño, módulos y evidencias
├── Dockerfile                # Imagen del backend para Render
├── MEJORAS_PROPUESTAS.md
└── README.md
```

---

## 🗓️ Historia del Proyecto

| Entrega | Fecha | Alcance |
|---|---|---|
| **1.ª Entrega** | 30/08/2026 | Propuesta, alcance (caso escolar), stack y repositorio único. |
| **2.ª Entrega** | 27/09/2026 | Esquema de base de datos, listado de módulos y decisiones de diseño. |
| **Entrega final** | Diciembre 2026 | Sistema desplegado, informe final, video y documentación. |

### Decisiones de diseño principales

* **Recaudador por colecta:** el primer cumpleaños lo recauda una familia voluntaria (titular, o suplente si el titular no puede); cada colecta siguiente, la familia del cumpleaños anterior. En la versión final se agregó la **rotación justa**: el turno que le volvería a tocar a la voluntaria pasa a la familia del último cumpleaños. La familia del cumpleañero no aporta en la colecta de su hijo.
* **Índice fijo durante el ciclo:** se vota una sola vez al inicio del año, para que todos los cumpleañeros reciban lo mismo en unidades.
* **Congelamiento el día hábil anterior:** el cumpleañero recibe el valor más actualizado posible; el período de pago continúa después, acompañado por los recordatorios.
* **Visibilidad de los aportes:** cada familia ve solo su estado; el recaudador de esa colecta ve el de todas, y la organizadora todo. Es una regla de autorización por recurso que se aplica en el backend.
* **Pagos trabados:** surgió de probar el flujo completo: el recaudador ya no puede deshacer un pago confirmado; solo la organizadora puede anularlo.
* **Notificaciones fuera del MVP:** los recordatorios se resuelven dentro de la aplicación y por WhatsApp, sin depender de un servicio externo.

---

## 👥 Integrantes

| Nombre | Usuario de GitHub |
|---|---|
| Cintia García | https://github.com/Cigarcia1307 |
| Pablo De La Puente | https://github.com/JohnTheMano |
| Eugenia Demarchi | https://github.com/EugeniaDemarchi |
