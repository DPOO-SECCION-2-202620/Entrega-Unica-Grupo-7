# Interfaz deportiva del Club Séneca

## Boceto de navegación

La ventana muestra el usuario y sus perfiles en el encabezado, los módulos permitidos en el menú lateral y una barra inferior con el resultado de la última operación. Cada módulo usa pestañas para alternar entre tablas y grupos de acciones. Los botones abren formularios con los campos de la operación.

| Pantalla | Pestañas | Flujo principal |
|---|---|---|
| Deportes | Equipos, Entrenamientos, Reportes | Consultar la tabla de equipos, identificar el equipo por su ID y abrir el formulario de inscripción. El personal autorizado también puede programar sesiones, convocar y registrar asistencia. |
| Reservas | Instalaciones, Reservas, Agenda, Disponibilidad | Ver las instalaciones, buscar disponibilidad y registrar la reserva. La agenda consulta un periodo y permite solicitar cambios sobre una actividad identificada por su tipo e ID. |
| Academia | Inscripciones y niveles, Partidos de academia | Filtrar por disciplina y consultar nivel, estado y ELO. Desde las acciones se inscribe a un jugador, se actualiza su nivel o se programa un partido o entrenamiento de grupo. |
| Torneos | Torneos internos, Cupos y clasificación, Competencias, Partidos y actas | Consultar torneos, cupos y cruces. Según el perfil, inscribirse, organizar encuentros, registrar resultados o gestionar nóminas y actas. |

## Diseño de clases

```mermaid
classDiagram
    direction TB
    class VentanaPrincipal
    class PanelModulo
    class PanelGestionDeportiva
    class PanelDeportes
    class PanelReservas
    class PanelAcademia
    class PanelTorneos
    class Formulario
    class EstadoClub
    class ServicioClub
    class ServicioBC
    class GestorTorneos

    VentanaPrincipal *-- PanelModulo : presenta
    VentanaPrincipal --> EstadoClub : mantiene
    PanelModulo <|-- PanelGestionDeportiva
    PanelGestionDeportiva <|-- PanelDeportes
    PanelGestionDeportiva <|-- PanelReservas
    PanelGestionDeportiva <|-- PanelAcademia
    PanelGestionDeportiva <|-- PanelTorneos
    PanelGestionDeportiva ..> Formulario : construye
    PanelGestionDeportiva --> EstadoClub : consulta
    EstadoClub --> ServicioClub : expone
    EstadoClub --> ServicioBC : expone
    EstadoClub --> GestorTorneos : expone
```

`VentanaPrincipal` crea los módulos al iniciar sesión. `MenuPorRol` decide cuáles puede abrir cada perfil. `PanelGestionDeportiva` reúne los campos tipados y el manejo de formularios. Cada panel define sus propias tablas, consultas y acciones. Los servicios y gestores verifican los permisos y las reglas de negocio cuando reciben la solicitud.

## Secuencia de una reserva

```mermaid
sequenceDiagram
    actor Usuario
    participant Panel as PanelReservas
    participant Servicio as ServicioClub
    participant Gestor as GestorReservas
    participant Ventana as VentanaPrincipal

    Usuario->>Panel: Completa el formulario y confirma
    Panel->>Servicio: reservar(sesión, datos)
    Servicio->>Servicio: Verifica perfil y titular
    alt Puede registrar para ese socio
        Servicio->>Gestor: registrarConMotivo(reserva)
        Gestor-->>Servicio: Resultado de disponibilidad y reglas
    end
    Servicio-->>Panel: ResultadoOperacion
    Panel->>Ventana: aplicar(resultado)
    alt Reserva creada
        Ventana->>Panel: actualizar()
        Ventana-->>Usuario: Confirmación y cambios sin guardar
    else Reserva rechazada
        Ventana-->>Usuario: Motivo del rechazo
    end
```

Guardar usa la acción general del menú lateral. En un rechazo, el formulario conserva los campos para que el usuario pueda corregirlos. El titular de las reservas o inscripciones propias se toma de la sesión.

## Integración y ejecución

El parche agrega los cuatro paneles, su clase base y el registro en `VentanaPrincipal.crearModulos()`. Si la rama del equipo ya cambió ese método, integra las llamadas a `agregarModulo` junto a las que tenga la ventana.

En Eclipse, abre `src/interfaz/VentanaPrincipal.java` y ejecútalo como **Java Application**. Usa la raíz del proyecto como directorio de trabajo. La aplicación abre `datos/demo.json` por defecto. También acepta como primer argumento la ruta de una copia del JSON para poder guardar pruebas separadas.

| Cuenta de la demo | Comprobación |
|---|---|
| `admin` | Abrir los cuatro módulos y comprobar la gestión de equipos, instalaciones y torneos. |
| `entrenador` | Abrir **Torneos → Partidos y actas** y **Deportes → Entrenamientos**. |
| `j9` | Abrir **Academia** e inscribirse en tenis. Verificar que la tabla muestre sus inscripciones. |
| `caja` | Abrir **Reservas** y comprobar que puede gestionar reservas para socios. |

La clave de las cuentas ficticias está en `pruebas.GeneradorDatosDemo`. Los datos de demostración tienen fechas de noviembre y diciembre de 2026. Para probar una reserva o un torneo nuevo, elige una fecha futura respecto al reloj de la aplicación.
