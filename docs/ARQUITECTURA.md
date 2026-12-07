# Arquitectura de TaskFlow

Esta guía presenta cómo se organiza la API y sigue el recorrido de una tarea nueva desde la petición HTTP hasta su persistencia. El código de producción está bajo `src/main/java/com/taskflow/`; los tests están bajo `src/test/java/com/taskflow/`.

## Capas y paquetes

La aplicación sigue el flujo `controller → service → repository → model/base de datos`. Los mappers convierten entre el contrato HTTP y el dominio; la seguridad envuelve las peticiones antes de que lleguen al controlador.

| Paquete | Responsabilidad |
| --- | --- |
| `com.taskflow.controller` | Endpoints REST, lectura de parámetros y cuerpos HTTP, delegación a servicios y construcción de respuestas. Entre sus clases están `TaskController`, `ProjectController` y `AuthController`. |
| `com.taskflow.dto` y `com.taskflow.dto.auth` | Contratos de entrada y salida. Los DTOs son records; evitan exponer entidades JPA directamente. Por ejemplo, `TaskRequest` y `TaskResponse`. |
| `com.taskflow.service` | Casos de uso y coordinación entre dominio y repositorios: `TaskService`, `ProjectService` y `AuthService`. |
| `com.taskflow.model` | Entidades persistidas y tipos del dominio. `Task` contiene comportamiento y reglas de tareas; `Project` y `User` representan proyectos y usuarios. |
| `com.taskflow.repository` | Interfaces Spring Data JPA, como `TaskRepository`, `ProjectRepository` y `UserRepository`. Spring crea sus implementaciones en ejecución. |
| `com.taskflow.mapper` | Conversión manual entre DTOs y entidades; por ejemplo, `TaskMapper`. |
| `com.taskflow.security` | Validación de JWT y autorización basada en datos, mediante `JwtAuthenticationFilter`, `JwtService` y `ProjectSecurity`. |
| `com.taskflow.config` | Configuración de Spring y seguridad, documentación OpenAPI y datos iniciales; incluye `SecurityConfig` y `DataSeeder`. |
| `com.taskflow.advice` | Traducción centralizada de excepciones a respuestas HTTP mediante `GlobalExceptionHandler`. |
| `com.taskflow.exception` | Excepciones específicas del dominio y de los casos de uso, como `TaskValidationException` y `TaskNotFoundException`. |

El punto de arranque es `TaskflowApiApplication`. No hay una implementación de repositorio escrita a mano: Spring Data genera los proxies a partir de las interfaces. Las entidades `Task`, `Project` y `User` son también el modelo JPA.

## Recorrido de `POST /projects/{projectId}/tasks`

La ruta está en `TaskController`, en `src/main/java/com/taskflow/controller/TaskController.java`. Se autentica antes de entrar al controlador; una vez autorizada la petición, el flujo es:

1. **Validación del cuerpo HTTP.** Spring deserializa el JSON en `TaskRequest`. El parámetro `@Valid` aplica las restricciones de forma del DTO, como título no vacío y de 3 a 120 caracteres, y prioridad obligatoria. Si falla, `GlobalExceptionHandler` devuelve un `400` con los errores de validación.
2. **Comprobación del proyecto.** `TaskController` obtiene `projectId` de la ruta y llama a `ProjectService.buscarPorId`. Si no existe, lanza `ProjectNotFoundException`; el advice responde `404`. El identificador del proyecto no lo elige el cuerpo del cliente.
3. **Caso de uso.** El controlador llama a `TaskService.crear(request, projectId)`. El servicio coordina la creación y delega la conversión a `TaskMapper.aEntidadNueva`.
4. **Creación en el dominio.** `TaskMapper` invoca `Task.crear(...)`. La fábrica crea la tarea con estado inicial `TODO` e identificador aún nulo, y aplica las reglas de dominio: título válido, proyecto requerido y fecha límite no anterior al día actual. Una tarea con fecha ya vencida puede rehidratarse desde la base de datos o editarse; la regla de fecha futura corresponde a la creación.
5. **Persistencia.** `TaskService` llama a `TaskRepository.save`. Spring Data JPA y Hibernate escriben la entidad en la tabla `tasks`; la base de datos genera el identificador. `Task` mapea `projectId` a `project_id`, que es obligatorio y referencia el proyecto.
6. **Respuesta.** El controlador convierte la entidad a `TaskResponse` con `TaskMapper.aResponse` y responde `201 Created`. La cabecera `Location` apunta a `/tasks/{id}`, la ruta desde la que se consulta la tarea; el cuerpo también contiene el DTO de respuesta.

Las reglas de forma de la petición están en `TaskRequest`; las invariantes y el comportamiento del dominio residen en `Task`. El servicio orquesta, pero no duplica esas reglas. Las excepciones conocidas se traducen en `GlobalExceptionHandler`: por ejemplo, validación de creación a `400`, recurso inexistente a `404` y transición de estado no permitida a `422`.

Archivos principales de este recorrido:

- `src/main/java/com/taskflow/controller/TaskController.java`
- `src/main/java/com/taskflow/dto/TaskRequest.java`
- `src/main/java/com/taskflow/dto/TaskResponse.java`
- `src/main/java/com/taskflow/service/ProjectService.java`
- `src/main/java/com/taskflow/service/TaskService.java`
- `src/main/java/com/taskflow/mapper/TaskMapper.java`
- `src/main/java/com/taskflow/model/Task.java`
- `src/main/java/com/taskflow/repository/TaskRepository.java`
- `src/main/java/com/taskflow/advice/GlobalExceptionHandler.java`

## Reglas de negocio

Las reglas propias de una tarea viven junto a sus datos, en `Task` (`src/main/java/com/taskflow/model/Task.java`):

- `Task.crear(...)` establece el estado inicial y rechaza fechas límite pasadas.
- La creación y el constructor de rehidratación exigen título de 3–120 caracteres y un `projectId`.
- `setStatus(...)` impide pasar a `DONE` si no hay responsable.
- `estaVencida()` determina si una tarea con fecha pasada sigue sin completar.

`TaskService` coordina esas operaciones. Al cambiar el estado, traduce la excepción de validación del dominio a `TaskStateException`, que `GlobalExceptionHandler` expone como `422`. Los DTOs también validan la forma del JSON en la frontera HTTP, pero no reemplazan las reglas del dominio.

## Seguridad con JWT

`SecurityConfig` (`src/main/java/com/taskflow/config/SecurityConfig.java`) configura Spring Security como stateless e incorpora `JwtAuthenticationFilter` antes del filtro de autenticación de usuario y contraseña. El filtro lee `Authorization: Bearer <token>` en cada petición:

1. `AuthController` expone registro e inicio de sesión bajo `/auth`. `AuthService` guarda contraseñas con BCrypt y delega la verificación del login al `AuthenticationManager`.
2. Durante el login, `JpaUserDetailsService` carga el usuario y sus roles desde la base de datos. `JwtService` emite un token firmado con el nombre de usuario como subject y una fecha de expiración. El claim de rol del token es informativo; los permisos se construyen con los roles cargados del usuario.
3. En las siguientes peticiones, `JwtAuthenticationFilter` pide a `JwtService` que verifique firma y vigencia, vuelve a cargar el usuario y coloca la autenticación y sus authorities en el `SecurityContext`. Así, controladores y reglas de método reciben la identidad autenticada.
4. Las rutas públicas incluyen `/auth/**`, `/info`, Swagger, la consola H2 y los recursos estáticos permitidos; las demás requieren autenticación. Una ruta protegida sin token válido responde `401`. Un usuario autenticado sin permiso responde `403`.

El acceso a tareas requiere autenticación. La regla de propiedad específica se aplica al borrado de proyectos: `ProjectController` combina el rol `ADMIN` con `ProjectSecurity.esOwner(...)` mediante `@PreAuthorize`. Esa comprobación consulta el propietario en la base de datos, no confía en un identificador enviado por el cliente.

Archivos de seguridad y autenticación:

- `src/main/java/com/taskflow/config/SecurityConfig.java`
- `src/main/java/com/taskflow/security/JwtAuthenticationFilter.java`
- `src/main/java/com/taskflow/security/JwtService.java`
- `src/main/java/com/taskflow/security/ProjectSecurity.java`
- `src/main/java/com/taskflow/service/JpaUserDetailsService.java`
- `src/main/java/com/taskflow/controller/AuthController.java`
- `src/main/java/com/taskflow/service/AuthService.java`
- `src/main/java/com/taskflow/model/User.java`

## Organización de los tests

Los tests se agrupan por el alcance de lo que verifican:

- **Unit (`src/test/java/com/taskflow/unit/`)**: JUnit y Mockito sin contexto Spring. `TaskValidationTest` comprueba reglas de `Task`; `TaskServiceTest` prueba la orquestación del servicio con el repositorio simulado; también está `ReportServiceTest`.
- **Slice (`src/test/java/com/taskflow/slice/`)**: carga solo la parte necesaria. `TaskControllerTest` y `ProjectControllerTest` prueban contratos HTTP con `MockMvc` y servicios simulados; `TaskRepositoryTest` usa `@DataJpaTest` con H2 para consultas y mapeo JPA.
- **Integration (`src/test/java/com/taskflow/integration/`)**: `@SpringBootTest` comprueba componentes conectados. `FlujoCompletoE2ETest` recorre registro, login, proyecto y tarea; `SecurityRulesTest` verifica el filtro JWT y permisos con tokens reales; también hay pruebas de autenticación, `/info` y arranque de aplicación.

La ejecución habitual es `mvn -q test`. `TaskRepositoryPostgresIT` es una prueba adicional de repositorio contra PostgreSQL con Testcontainers; se excluye de la ejecución normal y requiere Docker y la activación explícita de `-Ddocker.tests=true`.
Las fechas límite de creación se validan en `Task.crear` (`src/main/java/com/taskflow/model/Task.java`).
