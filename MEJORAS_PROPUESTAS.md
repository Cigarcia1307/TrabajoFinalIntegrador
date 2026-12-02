# Propuesta de evolución y mejoras – ColectaApp

## Motivación

La propuesta inicial de ColectaApp contempla la gestión de colectas de cumpleaños para un único grupo escolar.

Durante el desarrollo surgieron nuevas ideas al pensar en el funcionamiento de la aplicación en un contexto real: ¿cómo ingresa el primer usuario?, ¿quién administra el grupo?, ¿qué sucede si una familia tiene dos o más hijos que pertenecen a distintas salas o colegios?

Estas situaciones nos llevaron a desarrollar una versión más amplia, pensando en una aplicación escalable, autónoma y adaptable a las necesidades de cada familia.

## Mejoras desarrolladas

- Registro independiente de usuarios.
- Creación de grupos e ingreso mediante códigos de invitación.
- Asignación automática del administrador al creador del grupo.
- Posibilidad de participar en varios grupos desde una misma cuenta, asociando los hijos correspondientes a cada uno.
- Gestión independiente de ciclos lectivos, votaciones, colectas y aportes por grupo.
- Administración de participantes y gestión de permisos dentro de cada grupo.
- Votación inicial para establecer las condiciones económicas de cada colecta.

## Decisión del equipo

Esta versión creció considerablemente durante su desarrollo y abrió nuevas posibilidades de evolución. Sin embargo, decidimos mantener en la rama principal el alcance de la propuesta inicial, respetando los objetivos planteados para el trabajo integrador.

El desarrollo adicional se conserva en una rama independiente, ya que consideramos que representa una evolución importante del proyecto, con potencial para seguir creciendo, aunque todavía requiere pruebas integrales, ajustes y mejoras.

## Acceso a la versión ampliada

La versión multigrupos se encuentra disponible en la rama [feature/multigrupos-final](https://github.com/Cigarcia1307/TrabajoFinalIntegrador/tree/feature/multigrupos-final).

Para su ejecución se utiliza una base de datos independiente, `gestion_cumpleanos_multigrupos_test`, evitando interferir con la versión original.

Esta propuesta refleja nuestra intención de llevar ColectaApp más allá del alcance académico inicial, pensando en su posible implementación y utilización en un entorno real.