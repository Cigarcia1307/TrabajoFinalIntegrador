COLECTAAPP / TRABAJO FINAL INTEGRADOR / 30.11.2026 

# **Guía de continuidad del equipo** 

Cintia · Pablo · Eugenia | UTN — Tecnicatura Universitaria en Programación 

## **1. Qué cambió y por qué** 

El proyecto original estaba orientado a una sola sala y una rueda de cumpleaños. Se amplió la base para que una misma cuenta pueda participar en varios grupos independientes, sin mezclar hijos, votos, colectas ni permisos. Se conservaron las funcionalidades anteriores como sistema legado, que todavía debe adaptarse al nuevo modelo. 

**Antes** → **ahora:** registro por invitación individual → cuenta independiente; grupo único → creación de grupos e ingreso mediante código reutilizable; rol global → permisos por membresía; año calendario → ciclo definido por fechas; hijos identificados por nombre/posición → identificadores únicos. 

## **Flujo esperado** 

1. Crear cuenta o iniciar sesión. 2. Crear grupo o ingresar con código. 3. Seleccionar los hijos que pertenecen a ese grupo. 4. Votar el índice de referencia. 5. Al cerrar la votación, generar la rueda. 6. Gestionar colectas, aportes y avisos dentro del grupo. 

## **Estado de entrega** 

**Disponible:** cuentas, grupos, membresías, invitaciones, ciclos, votación y pantallas de acceso/configuración. Frontend compilado correctamente. 

**Todavía no disponible de punta a punta:** rueda multigrupos, colectas, aportes, congelamiento, avisos y administración completa por grupo. No confundir las pantallas y servicios legados con funcionalidades ya adaptadas. 

**Rama compartida:** feature/multigrupos. Commit de integración del frontend: 4cb15d1. El equipo confirma el push; no se realizó una inspección independiente del repositorio remoto para este documento. main se mantiene sin integrar estos cambios hasta finalizar. 

ColectaApp | Guía interna de continuidad 

1 

# **2. Backend** 

## **Implementado** 

**Cuenta y seguridad:** registro independiente, login JWT, consulta y edición de datos personales/cobro, alta de hijos con UUID. Login inválido responde 401. Acceso legado separado de las cuentas nuevas. 

**Grupos y membresías:** creación transaccional de grupo, ciclo, opciones de votación e invitación; creador administrador; asociación de hijos propios por grupo; listado de grupos de la cuenta. 

**Invitaciones:** código reutilizable con vigencia de seis meses; regeneración invalida el anterior; ingreso con voto obligatorio si está abierto o aceptación de condiciones si está cerrado. 

**Votación:** tres índices, cantidades configuradas por el creador, voto modificable, vencimiento de diez días, cierre automático y desempate por administrador. Existen servicios y endpoints; falta probar cierre/desempate completos en integración. 

## **Pendiente — prioridad de desarrollo** 

**B1. Rueda y colectas:** generar una sola rueda por grupo/ciclo al quedar definido el índice; ordenar cumpleaños, asignar recaudadores, excluir hijos no asociados y evitar duplicados. Adaptar consultas y permisos de colectas. 

**B2. Aportes y congelamiento:** adaptar aportes, estados, visibilidad, montos y cálculo del día anterior al cumpleaños al grupo/ciclo. Mantener el importe fijo una vez informado; implementar avisos y evitar duplicados. 

**B3. Administración y ciclo:** bajas por membresía, salida y transferencia de administración, eventual administrador de apoyo, renovación e historial, ingreso tardío y cambios de hijos sin alterar colectas ya pagadas. 

**B4. Robustez:** exigir voto del creador antes de continuar con la rueda; validar cantidades enteras también en servidor; revisar concurrencia, índices únicos, aislamiento legado y migraciones; restringir el seeder de demostración antes de producción. 

Los servicios existentes de colectas, aportes, índices y congelamiento son una base para reutilizar, no una implementación multigrupos terminada. 

ColectaApp | Guía interna de continuidad 

2 

# **3. Frontend** 

## **Pantallas disponibles** 

**Acceso:** bienvenida, login, registro, rutas protegidas y conservación del destino crear/ingresar. 

**Cuenta:** Mis grupos, menú de perfil, datos personales, datos de cobro, alta y listado de hijos. 

**Grupos:** crear grupo, elegir ciclo e hijos, configurar cantidades, copiar invitación; ingresar por código, elegir hijos, votar o aceptar condiciones; consultar votación, modificar voto y regenerar invitación según permisos. 

**Formularios:** se conserva el borrador al registrar otro hijo. Las cantidades de creación se validan como enteros positivos en la interfaz. 

## **Pendiente — depende de los endpoints nuevos** 

**F1. Inicio del grupo:** dashboard del grupo seleccionado, ciclo, calendario/rueda, próximo cumpleaños y acceso a colectas. Mantener visible el contexto del grupo. 

**F2. Colectas y aportes:** adaptar pantallas existentes a grupo/ciclo, detalle de colecta, mi aporte, panel del recaudador, datos de cobro autorizados, estado y monto congelado. 

**F3. Administración:** participantes del grupo, gestión de hijos asociados, bajas, salida, transferencia, renovación e historial; mostrar acciones solo cuando correspondan. 

**F4. Cierre y calidad:** estados de carga/error/vacío, cierre y desempate de votación, ingreso tardío, actualización de datos, pruebas responsive y navegación. Revisar advertencia de tamaño de bundle y diagnósticos del editor. 

## **Dónde trabajar** 

**frontend/src/features/** : auth, grupos, participantes, colectas, aportes, indices, congelamiento. **src/services/** : cuenta.ts, grupos.ts, votaciones.ts y servicios legados. **src/app/router.tsx** : rutas. Reutilizar componentes y tokens de diseño; acordar cambios compartidos antes de editarlos. 

No se verificaron aún todas las rutas de registro con destino ni la persistencia exacta de cada asociación de hijos en MongoDB. Los grupos de prueba antiguos sin ciclo/votación pueden fallar al abrirse. 

ColectaApp | Guía interna de continuidad 

3 

# **4. Reglas que debemos respetar** 

**Aislamiento:** toda operación de negocio debe validar cuenta activa, membresía activa, grupo y ciclo correspondiente en el backend. No confiar solo en ocultar botones. No usar el rol global como permiso de administrador de todos los grupos. 

**Hijos:** una cuenta puede tener varios hijos y varios grupos. Seleccionar por UUID solo los hijos de esa sala; no copiar automáticamente selecciones de otro grupo. 

**Ciclo:** fecha inicial configurable; fin inclusivo el día anterior a la renovación anual. Incluir cumpleaños de enero/febrero si corresponden al ciclo. Definir tratamiento del 29 de febrero. 

**Votación:** diez días sin cierre anticipado; cantidades fijas durante la votación; un voto por participante, modificable hasta vencer; empate resuelto por administrador. Ingreso posterior al cierre acepta condiciones vigentes. 

**Rueda:** mínimo dos familias como regla prevista. Primer recaudador: administrador, salvo que sea beneficiario; siguientes: padre beneficiario anterior, evitando autorrecaudación y contemplando hermanos consecutivos. Incluir cumpleaños del ciclo ocurridos durante la votación. Revisar cómo encaja la primera colecta voluntaria del sistema original antes de implementar. 

**Aportes:** el beneficiario no aporta a su propia colecta; cada participante ve su aporte, el recaudador ve todos los de su colecta. El importe se calcula e informa el día anterior según índice vigente y queda fijo. 

**Decisiones por cerrar:** ubicación de ingresos tardíos en la rueda, cambios de hijos, bajas con pagos pendientes, permisos del administrador de apoyo y renovación. No inventar reglas individualmente. 

## **Reparto sugerido (a acordar)** 

**Bloque A:** B1 + F1 (rueda y colectas). **Bloque B:** B2 + F2 (aportes y congelamiento). **Bloque C:** B3 + F3 (administración). B4 y F4 se distribuyen entre los tres. Primero acordar contratos de API y dependencias; no asigno responsables sin consenso del equipo. 

ColectaApp | Guía interna de continuidad 

4 

# **5. GitHub y pruebas** 

Repositorio: github.com/Cigarcia1307/TrabajoFinalIntegrador. Ejecutar desde la raíz del repositorio. Antes de cambiar de rama, guardar o respaldar cualquier trabajo local propio; no usar reset --hard ni push --force. 

## **Descargar la base y crear rama personal** 

```
git status
git fetch origin
git switch -c feature/multigrupos --track origin/feature/multigrupos
```

Si la rama local ya existe, usar en su lugar: 

```
git switch feature/multigrupos
git pull --ff-only origin feature/multigrupos
```

Cada integrante ejecuta solo su comando (nombres propuestos): 

```
git switch -c feature/multigrupos-pablo
# o: git switch -c feature/multigrupos-eugenia
# o: git switch -c feature/multigrupos-cintia
```

Trabajar en esa rama; agregar solo archivos propios, hacer commit y subir con git push -u origin NOMBRE-DE-RAMA. Abrir pull request hacia feature/multigrupos, no hacia main. Revisar conflictos juntos y actualizar la rama personal desde la base compartida antes de integrar. 

## **Antes de cada integración** 

Backend: Java 21, Gradle, MongoDB de pruebas y variables MONGODB_URI/JWT_SECRET locales. No subir secretos, .env ni archivos de diagnóstico. Confirmar la base efectiva y evitar ejecutar seeders sobre datos reales. Ejecutar desde backend: 

```
.\gradlew.bat test
```

Frontend: configurar .env.local con VITE_USAR_MOCKS=false y VITE_API_URL según config.ts (verificar nombre exacto en el repositorio), backend local activo. Desde frontend: 

```
npm ci
```

```
npm run build
```

Probar login, creación/ingreso, dos grupos con hijos distintos, permisos cruzados, voto y regresión de lo ya integrado. Para cada módulo nuevo, agregar pruebas de sus reglas y errores. 

## **Integración final** 

Solo cuando todos los módulos estén integrados, las pruebas pasen y el equipo apruebe, abrir un pull request de feature/multigrupos hacia main. Revisar migraciones, configuración y despliegue antes de aprobar. No borrar ramas hasta confirmar el resultado. 

ColectaApp | Guía interna de continuidad 

5 

