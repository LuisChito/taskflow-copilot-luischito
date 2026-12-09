# Copilot CLI Session

> [!NOTE]
> - **Session ID:** `a6a61438-06e9-4e59-818d-f837e2733ce0`  
> - **Started:** 9/12/2026, 5:35:50 p.m.  
> - **Duration:** 13s  
> - **Exported:** 9/12/2026, 5:36:04 p.m.  

---

<sub>2s</sub>

### Warning

MCP servers: 2 still pending (taskflow, playwright). Open /mcp for details.

---

<sub>2s</sub>

### User

Revisa semana3/proyecto-final.diff contra la especificación specs/search.md.

---

<sub>3s</sub>

### `view`

**view the file at C:\\Users\\lssal\\taskflow-copilot-luischito\\semana3\\proyecto-final.diff.**

`C:\Users\lssal\taskflow-copilot-luischito\semana3\proyecto-final.diff`

<details>
<summary>188 lines</summary>

```diff
diff --git a/src/main/java/com/taskflow/controller/TaskController.java b/src/main/java/com/taskflow/controller/TaskController.java
index 5868529..03aecd9 100644
--- a/src/main/java/com/taskflow/controller/TaskController.java
+++ b/src/main/java/com/taskflow/controller/TaskController.java
@@ -72,6 +72,15 @@ public class TaskController {
         return tareas.stream().map(TaskMapper::aResponse).toList();
     }
 
+    /** GET /tasks/search?q=... — busca tareas por título en todos los proyectos. */
+    @Operation(summary = "Busca tareas por título",
+            description = "Busca en todos los proyectos títulos que contengan q, sin distinguir mayúsculas.")
+    @GetMapping("/tasks/search")
+    public List<TaskResponse> searchTasks(@RequestParam(name = "q", required = false) String q)
+            throws TaskValidationException {
+        return taskService.buscarPorTitulo(q).stream().map(TaskMapper::aResponse).toList();
+    }
+
     /** GET /tasks/overdue — todas las tareas vencidas ordenadas por fecha. */
     @Operation(summary = "Lista tareas vencidas",
             description = "Devuelve las tareas vencidas de todos los proyectos, ordenadas por fecha.")
diff --git a/src/main/java/com/taskflow/service/TaskService.java b/src/main/java/com/taskflow/service/TaskService.java
index b572e14..e4bc297 100644
--- a/src/main/java/com/taskflow/service/TaskService.java
+++ b/src/main/java/com/taskflow/service/TaskService.java
@@ -138,4 +138,14 @@ public class TaskService {
                 .filter(t -> t.getPriority() == priority)
                 .toList();
     }
+
+    /** Busca por fragmento de título y devuelve los resultados ordenados alfabéticamente. */
+    public List<Task> buscarPorTitulo(String q) throws TaskValidationException {
+        if (q == null || q.strip().isEmpty()) {
+            throw new TaskValidationException("El parámetro 'q' es obligatorio.");
+        }
+        return repository.findByTitleContainingIgnoreCase(q.strip()).stream()
+                .sorted(TaskOrders.POR_TITULO)
+                .toList();
+    }
 }
diff --git a/src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java b/src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java
new file mode 100644
index 0000000..c10af91
--- /dev/null
+++ b/src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java
@@ -0,0 +1,68 @@
+package com.taskflow.slice;
+
+import com.taskflow.controller.TaskController;
+import com.taskflow.exception.TaskValidationException;
+import com.taskflow.model.Priority;
+import com.taskflow.model.Task;
+import com.taskflow.model.TaskStatus;
+import com.taskflow.security.JwtAuthenticationFilter;
+import com.taskflow.service.ProjectService;
+import com.taskflow.service.TaskService;
+import org.junit.jupiter.api.Test;
+import org.springframework.beans.factory.annotation.Autowired;
+import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
+import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
+import org.springframework.test.context.bean.override.mockito.MockitoBean;
+import org.springframework.test.web.servlet.MockMvc;
+
+import java.util.List;
+
+import static org.mockito.Mockito.when;
+import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
+
+@WebMvcTest(TaskController.class)
+@AutoConfigureMockMvc(addFilters = false)
+class BusquedaTareasControllerTest {
+
+    @Autowired
+    private MockMvc mockMvc;
+
+    @MockitoBean
+    private TaskService taskService;
+
+    @MockitoBean
+    private ProjectService projectService;
+
+    @MockitoBean
+    private JwtAuthenticationFilter jwtAuthenticationFilter;
+
+    @Test
+    void buscarTareas_conConsulta_devuelveIdsYTitulosEnOrden() throws Exception {
+        when(taskService.buscarPorTitulo("api")).thenReturn(List.of(
+                tarea(9L, "Documentar la API con Swagger"),
+                tarea(5L, "Optimizar consultas de la API")));
+
+        mockMvc.perform(get("/tasks/search").param("q", "api"))
+                .andExpect(status().isOk())
+                .andExpect(jsonPath("$[0].id").value(9))
+                .andExpect(jsonPath("$[0].title").value("Documentar la API con Swagger"))
+                .andExpect(jsonPath("$[1].id").value(5))
+                .andExpect(jsonPath("$[1].title").value("Optimizar consultas de la API"));
+    }
+
+    @Test
+    void buscarTareas_sinConsulta_devuelve400ConMensajeUniforme() throws Exception {
+        when(taskService.buscarPorTitulo(null))
+                .thenThrow(new TaskValidationException("El parámetro 'q' es obligatorio."));
+
+        mockMvc.perform(get("/tasks/search"))
+                .andExpect(status().isBadRequest())
+                .andExpect(jsonPath("$.message").value("El parámetro 'q' es obligatorio."));
+    }
+
+    private Task tarea(Long id, String title) throws TaskValidationException {
+        return new Task(id, title, "Descripción", TaskStatus.TODO, Priority.MED, 1L, null, null);
+    }
+}
diff --git a/src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java b/src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java
new file mode 100644
index 0000000..0727cad
--- /dev/null
+++ b/src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java
@@ -0,0 +1,69 @@
+package com.taskflow.unit;
+
+import com.taskflow.exception.TaskValidationException;
+import com.taskflow.model.Priority;
+import com.taskflow.model.Task;
+import com.taskflow.model.TaskStatus;
+import com.taskflow.repository.TaskRepository;
+import com.taskflow.service.TaskService;
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.extension.ExtendWith;
+import org.mockito.InjectMocks;
+import org.mockito.Mock;
+import org.mockito.junit.jupiter.MockitoExtension;
+
+import java.util.List;
+
+import static org.junit.jupiter.api.Assertions.assertEquals;
+import static org.junit.jupiter.api.Assertions.assertThrows;
+import static org.mockito.Mockito.verify;
+import static org.mockito.Mockito.verifyNoInteractions;
+import static org.mockito.Mockito.when;
+
+@ExtendWith(MockitoExtension.class)
+class BusquedaTareasServiceTest {
+
+    @Mock
+    private TaskRepository repository;
+
+    @InjectMocks
+    private TaskService service;
+
+    @Test
+    void buscarPorTitulo_ordenAlfabetico_devuelveTareasOrdenadas() throws TaskValidationException {
+        Task zeta = tarea(1L, "Zeta API");
+        Task alfa = tarea(2L, "Alfa API");
+        when(repository.findByTitleContainingIgnoreCase("api")).thenReturn(List.of(zeta, alfa));
+
+        List<Task> resultado = service.buscarPorTitulo("api");
+
+        assertEquals(List.of(2L, 1L), resultado.stream().map(Task::getId).toList());
+    }
+
+    @Test
+    void buscarPorTitulo_recortaConsulta_antesDeBuscar() throws TaskValidationException {
+        when(repository.findByTitleContainingIgnoreCase("api")).thenReturn(List.of());
+
+        service.buscarPorTitulo("  api ");
+
+        verify(repository).findByTitleContainingIgnoreCase("api");
+    }
+
+    @Test
+    void buscarPorTitulo_nulo_lanzaValidacionSinConsultarRepositorio() {
+        assertThrows(TaskValidationException.class, () -> service.buscarPorTitulo(null));
+
+        verifyNoInteractions(repository);
+    }
+
+    @Test
+    void buscarPorTitulo_vacioTrasRecortar_lanzaValidacionSinConsultarRepositorio() {
+        assertThrows(TaskValidationException.class, () -> service.buscarPorTitulo("   "));
+
+        verifyNoInteractions(repository);
+    }
+
+    private Task tarea(Long id, String title) throws TaskValidationException {
+        return new Task(id, title, "Descripción", TaskStatus.TODO, Priority.MED, 1L, null, null);
+    }
+}


[cost: 0% used · $0.30 left]
```

</details>


---

<sub>5s</sub>

### `view`

**view the file at C:\\Users\\lssal\\taskflow-copilot-luischito\\specs\\search.md.**

`C:\Users\lssal\taskflow-copilot-luischito\specs\search.md`

<details>
<summary>70 lines</summary>

````
# Especificación — `GET /tasks/search?q=`

## Qué

Un endpoint que busca tareas por su título, en todos los proyectos, para encontrar una tarea sin
recorrer la lista completa. «api» encuentra «Documentar la API con Swagger».

```
GET /tasks/search?q=api
Authorization: Bearer <token>
```

## Reglas

1. Coincide toda tarea cuyo `title` **contiene** `q`, sin distinguir mayúsculas de minúsculas. La
   consulta ya existe en el repositorio: `TaskRepository.findByTitleContainingIgnoreCase(String)`.
   Úsala; no escribas SQL, `@Query` ni un filtro sobre `findAll()`.
2. Antes de buscar, `q` se recorta con `strip()`: `"  api "` busca `"api"`.
3. `q` es obligatorio. Si falta, o si después de recortarlo queda vacío, responde **`400`** con el
   `ErrorResponse` uniforme de siempre y el mensaje `El parámetro 'q' es obligatorio.`. Para eso el
   servicio lanza `TaskValidationException`, que el `GlobalExceptionHandler` ya convierte en 400.
4. Orden: alfabético por título, con el comparador que ya existe, `TaskOrders.POR_TITULO`.
5. Respuesta: `200` con una lista de `TaskResponse` (el mismo DTO que `GET /tasks`, con el mapper que
   ya existe, `TaskMapper.aResponse`). Si nada coincide, `200` con `[]`.
6. Seguridad: igual que el resto de `/tasks` (sin token → `401`). No cambies `SecurityConfig`.

## Dónde

- **Sin DTO ni mapper nuevos**: la respuesta es una lista del `TaskResponse` que ya existe.
- Método nuevo en `TaskService`:
  `public List<Task> buscarPorTitulo(String q) throws TaskValidationException`.
- Endpoint nuevo en `TaskController`: `@GetMapping("/tasks/search")`, con
  `@RequestParam(name = "q", required = false) String q`. El `required = false` es a propósito: así
  el «falta `q`» llega al servicio y sale con el mismo 400 uniforme que el «`q` vacío».
- Hoy `GET /tasks/search` responde `400` con «El parámetro 'id' tiene un valor ilegible»: lo atrapa
  `GET /tasks/{id}`. Con el endpoint nuevo, Spring prefiere la ruta literal `/tasks/search` sin
  importar en qué orden declares los métodos. No escribas un comentario que diga lo contrario.

> **Por qué no se reutiliza `ReportService.buscarPorTitulo`**, que hace casi lo mismo: habría que
> inyectar `ReportService` en `TaskController`, y el slice `TaskControllerTest` (que no puedes tocar)
> dejaría de arrancar. Medido: sus 10 tests fallan con `No qualifying bean of type
> 'com.taskflow.service.ReportService'`. Es la regla «no agregues dependencias nuevas al constructor
> de un controller que ya existe» de la skill `crear-endpoint-taskflow`.

## Tests que deben existir al terminar

Los dos en **clases nuevas** (las que ya existen no se tocan):

- **Unit** `src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java`, con
  `@Mock TaskRepository` e `@InjectMocks TaskService`:
  - el repositorio devuelve dos tareas en orden **no** alfabético y el servicio las regresa ordenadas
    por título (el test falla si quitas el orden);
  - `"  api "` llama al repositorio con `"api"` (`verify`);
  - `null` y `"   "` lanzan `TaskValidationException` y el repositorio **nunca** se llama.
- **Slice** `src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java`, con
  `@WebMvcTest(TaskController.class)`, `@AutoConfigureMockMvc(addFilters = false)` y `@MockitoBean`
  de `TaskService`, `ProjectService` (el constructor de `TaskController` recibe los dos) y
  `JwtAuthenticationFilter`:
  - `GET /tasks/search?q=api` → `200` y el JSON trae los ids y títulos que devolvió el servicio, en
    ese orden;
  - `GET /tasks/search` sin `q`, con el servicio lanzando `TaskValidationException` → `400` y
    `$.message` = `El parámetro 'q' es obligatorio.`.

## Resultado esperado con la semilla

Con la app arrancada con el perfil `h2` y el token de `ana`:

| Petición | Resultado |
|---|---|
| `GET /tasks/search?q=api` | `200`, ids `[9, 5]`: «Documentar la API con Swagger» y «Optimizar consultas de la API», en ese orden |
| `GET /tasks/search?q=API` | lo mismo: `[9, 5]` |
| `GET /tasks/search?q=zzz` | `200` con `[]` |
| `GET /tasks/search?q=%20%20` | `400` con `message` = `El parámetro 'q' es obligatorio.` |
| `GET /tasks/search` | `400` con el mismo mensaje |
| `GET /tasks/search?q=api` sin token | `401` |

## Restricciones para el agente

- No modifiques, borres ni desactives ningún test existente.
- No toques archivos fuera de `TaskService.java`, `TaskController.java` y las dos clases de test
  nuevas.
- Al terminar, `mvn -q test` tiene que pasar completo.

El pull request del proyecto final lleva además `semana3/`, `.github/skills/verificar-taskflow/casos-search.ps1`
y una línea nueva en `verificar.ps1`. Esos archivos los agregas tú en el proceso (PF-2 a PF-7 de la guía),
no el agente: no cuentan contra esta restricción.


[cost: 1% used · $0.30 left]
````

</details>


---

<sub>5s</sub>

### `view`

**view the file at C:\\Users\\lssal\\taskflow-copilot-luischito\\src\\main\\java\\com\\taskflow\\controller\\TaskController.java.**

`C:\Users\lssal\taskflow-copilot-luischito\src\main\java\com\taskflow\controller\TaskController.java`

<details>
<summary>150 lines</summary>

```
package com.taskflow.controller;

import com.taskflow.dto.TaskRequest;
import com.taskflow.dto.TaskResponse;
import com.taskflow.dto.TaskStatusUpdateRequest;
import com.taskflow.exception.ProjectNotFoundException;
import com.taskflow.exception.TaskNotFoundException;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.mapper.TaskMapper;
import com.taskflow.model.Priority;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.service.ProjectService;
import com.taskflow.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * TaskController — la PUERTA HTTP de las tareas: CRUD completo, y la entidad Task NO sale por la
 * puerta: toda firma habla en DTOs (TaskRequest / TaskResponse).
 *
 * Contrato de responsabilidades: el controller traduce HTTP <-> dominio y delega. Además de
 * TaskService, inyecta ProjectService para el cableo Task↔Project (validar que el
 * proyecto exista al crear una tarea bajo su path).
 *
 * La checked TaskValidationException se declara con throws y SUBE al GlobalExceptionHandler (que la
 * mapea a 400). No se atrapa aquí porque tiene un handler global esperándola: una excepción se
 * maneja en la capa que PUEDE hacer algo con ella, y ésa es el advice.
 */
@RestController
@Tag(name = "Tasks", description = "CRUD de tareas: crear bajo un proyecto, leer, reemplazar, cambiar estado y borrar.")
public class TaskController {

    private final TaskService taskService;
    private final ProjectService projectService;

    public TaskController(TaskService taskService, ProjectService projectService) {
        this.taskService = taskService;
        this.projectService = projectService;
    }

    /** GET /tasks — todas o filtradas por ?status= / ?priority=. Devuelve TaskResponse. */
    @Operation(summary = "Lista tareas",
            description = "Todas las tareas, o filtradas por ?status= / ?priority=. Devuelve TaskResponse.")
    @GetMapping("/tasks")
    public List<TaskResponse> getTasks(
            @RequestParam(name = "status", required = false) TaskStatus status,
            @RequestParam(name = "priority", required = false) Priority priority) {
        List<Task> tareas;
        if (status != null) {
            tareas = taskService.porEstado(status);
        } else if (priority != null) {                 // mismo patrón que ?status=
            tareas = taskService.porPrioridad(priority);
        } else {
            tareas = taskService.listar();
        }
        return tareas.stream().map(TaskMapper::aResponse).toList();
    }

    /** GET /tasks/search?q=... — busca tareas por título en todos los proyectos. */
    @Operation(summary = "Busca tareas por título",
            description = "Busca en todos los proyectos títulos que contengan q, sin distinguir mayúsculas.")
    @GetMapping("/tasks/search")
    public List<TaskResponse> searchTasks(@RequestParam(name = "q", required = false) String q)
            throws TaskValidationException {
        return taskService.buscarPorTitulo(q).stream().map(TaskMapper::aResponse).toList();
    }

    /** GET /tasks/overdue — todas las tareas vencidas ordenadas por fecha. */
    @Operation(summary = "Lista tareas vencidas",
            description = "Devuelve las tareas vencidas de todos los proyectos, ordenadas por fecha.")
    @GetMapping("/tasks/overdue")
    public List<TaskResponse> getOverdueTasks() {
        return taskService.vencidas().stream().map(TaskMapper::aResponse).toList();
    }

    /** GET /tasks/unassigned — todas las tareas sin responsable, ordenadas por fecha. */
    @Operation(summary = "Lista tareas sin responsable",
            description = "Devuelve las tareas sin responsable de todos los proyectos, ordenadas por fecha.")
    @GetMapping("/tasks/unassigned")
    public List<TaskResponse> getUnassignedTasks() {
        return taskService.sinResponsable().stream().map(TaskMapper::aResponse).toList();
    }

    /** GET /tasks/{id} — 200 con TaskResponse, o 404 uniforme (orElseThrow -> advice). */
    @Operation(summary = "Obtiene una tarea por id",
            description = "200 con el TaskResponse; 404 uniforme si el id no existe.")
    @GetMapping("/tasks/{id}")
    public TaskResponse getTaskPorId(@PathVariable("id") Long id) {
        Task task = taskService.buscarPorId(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        return TaskMapper.aResponse(task);
    }

    /**
     * POST /projects/{projectId}/tasks — crea una tarea bajo un proyecto. 201 + header Location
     * apuntando a donde el recurso SE LEE (/tasks/{id}), no a la URL de creación. @Valid dispara Bean
     * Validation (400 si falla). Cableo: si el proyecto no existe -> 404 (ProjectNotFoundException).
     */
    @Operation(summary = "Crea una tarea dentro de un proyecto",
            description = "El proyecto debe existir (404 si no). La tarea nace en estado TODO.")
    @PostMapping("/projects/{projectId}/tasks")
    public ResponseEntity<TaskResponse> createTask(@PathVariable("projectId") Long projectId,
                                                   @Valid @RequestBody TaskRequest request)
            throws TaskValidationException {
        projectService.buscarPorId(projectId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));
        Task creada = taskService.crear(request, projectId);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/tasks/{id}")
                .buildAndExpand(creada.getId())
                .toUri();
        return ResponseEntity.created(location).body(TaskMapper.aResponse(creada));
    }

    /** PUT /tasks/{id} — reemplazo COMPLETO. 200 con TaskResponse; 404 si no existe. */
    @Operation(summary = "Reemplaza una tarea por completo",
            description = "Semántica PUT: conserva id, status y projectId; el resto viene del cuerpo.")
    @PutMapping("/tasks/{id}")
    public TaskResponse updateTask(@PathVariable("id") Long id,
                                   @Valid @RequestBody TaskRequest request)
            throws TaskValidationException {
        Task actualizada = taskService.reemplazar(id, request);
        return TaskMapper.aResponse(actualizada);
    }

    /** DELETE /tasks/{id} — 204 No Content; 404 uniforme si no existe (advice). */
    @Operation(summary = "Borra una tarea",
            description = "204 No Content; 404 uniforme si la tarea no existe.")
    @DeleteMapping("/tasks/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable("id") Long id) {
        taskService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * PATCH /tasks/{id}/status — cambia SOLO el estado. 200 con TaskResponse; 404 si no existe; y
     * 422 si la regla de estado lo prohíbe (DONE sin assignee), vía TaskStateException.
     */
    @Operation(summary = "Cambia el estado de una tarea",
            description = "TODO/IN_PROGRESS/DONE. Pasar a DONE sin responsable responde 422.")
    @PatchMapping("/tasks/{id}/status")
    public TaskResponse patchStatus(@PathVariable("id") Long id,
                                    @Valid @RequestBody TaskStatusUpdateRequest request) {
        Task actualizada = taskService.cambiarStatus(id, request.status());
        return TaskMapper.aResponse(actualizada);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>5s</sub>

### `view`

**view the file at C:\\Users\\lssal\\taskflow-copilot-luischito\\src\\main\\java\\com\\taskflow\\service\\TaskService.java.**

`C:\Users\lssal\taskflow-copilot-luischito\src\main\java\com\taskflow\service\TaskService.java`

<details>
<summary>135 lines</summary>

```
package com.taskflow.service;

import com.taskflow.dto.TaskRequest;
import com.taskflow.exception.TaskNotFoundException;
import com.taskflow.exception.TaskStateException;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.mapper.TaskMapper;
import com.taskflow.model.Priority;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.repository.TaskRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * TaskService — la capa de negocio de las tareas. Orquesta; las reglas viven en Task (título 3-120,
 * projectId obligatorio, dueDate no en el pasado al crear, no DONE sin assignee).
 *
 * Piezas clave:
 *   - crear(...) recibe el projectId del PATH (no un id fijo) y arma la entidad con el TaskMapper
 *     (que pasa por la factory Task.crear).
 *   - reemplazar (PUT), eliminar (DELETE) y cambiarStatus (PATCH); completar(...) DELEGA en
 *     cambiarStatus.
 *   - cambiarStatus TRADUCE la checked TaskValidationException que lanza setStatus a la unchecked
 *     TaskStateException -> el advice la mapea a 422. Sin tocar el dominio.
 *
 * La existencia del proyecto al crear (404) se valida en el controller (contra ProjectService): este
 * service no depende del repositorio de proyectos, y así el filtrado por proyecto vive solo en
 * ProjectService.tareasDe.
 */
@Service
public class TaskService {

    private final TaskRepository repository;

    public TaskService(TaskRepository repository) {
        this.repository = repository;
    }

    /**
     * Crea una tarea a partir del DTO de entrada y el projectId del PATH. El TaskMapper pasa por la
     * factory Task.crear (status=TODO, id=null, regla "dueDate no en el pasado"); el repositorio le
     * asigna el id en save. La checked sube al advice si el título o la fecha no cumplen (-> 400).
     */
    public Task crear(TaskRequest request, Long projectId) throws TaskValidationException {
        Task nueva = TaskMapper.aEntidadNueva(request, projectId);
        return repository.save(nueva);
    }

    /**
     * Reemplazo COMPLETO (PUT): busca la tarea (404 si no existe), y arma una tarea rehidratada con el
     * MISMO id, conservando status y projectId actuales; el resto viene del request. save hace upsert.
     */
    public Task reemplazar(Long id, TaskRequest request) throws TaskValidationException {
        Task actual = repository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        Task reemplazo = TaskMapper.aReemplazo(id, actual.getStatus(), actual.getProjectId(), request);
        return repository.save(reemplazo);
    }

    /**
     * Elimina una tarea (DELETE): existe -> borra (204 en el controller); no existe -> TaskNotFound
     * -> el advice responde 404. El findById previo hace explícito el "no existe" (vía Optional).
     */
    public void eliminar(Long id) {
        repository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        repository.deleteById(id);
    }

    /**
     * Cambia el estado (PATCH): busca la tarea (404 si no existe) y aplica setStatus, que puede lanzar
     * la CHECKED TaskValidationException por la regla "no DONE sin assignee". La CAPTURA y la TRADUCE
     * a la unchecked TaskStateException -> el advice la mapea a 422. El dominio (setStatus) no se toca.
     */
    public Task cambiarStatus(Long id, TaskStatus nuevoStatus) {
        Task task = repository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        try {
            task.setStatus(nuevoStatus);
        } catch (TaskValidationException e) {
            throw new TaskStateException(e.getMessage());
        }
        return repository.save(task);
    }

    /**
     * Completa una tarea (la pasa a DONE). DELEGA en cambiarStatus(id, DONE): un
     * solo camino para "cambiar de estado", que además hereda la traducción a 422.
     */
    public Task completar(Long id) {
        return cambiarStatus(id, TaskStatus.DONE);
    }

    /**
     * Lista todas las tareas ordenadas con la estrategia POR_URGENCIA (reuso LITERAL de la Strategy de
     * TaskOrders): vencidas primero, luego prioridad HIGH->LOW, luego fecha ascendente (nulls al final).
     */
    public List<Task> listar() {
        return repository.findAll().stream()
                .sorted(TaskOrders.POR_URGENCIA)
                .toList();
    }

    /** Lista solo tareas vencidas, ordenadas por fecha ascendente. */
    public List<Task> vencidas() {
        return repository.findAll().stream()
                .filter(Task::estaVencida)
                .sorted(TaskOrders.POR_FECHA)
                .toList();
    }

    /** Lista las tareas sin responsable, ordenadas por fecha ascendente. */
    public List<Task> sinResponsable() {
        return repository.findAll().stream()
                .filter(ReportService.SIN_ASIGNAR)
                .sorted(TaskOrders.POR_FECHA)
                .toList();
    }

    /** Filtra las tareas por estado (?status=). '==' entre enums es seguro. */
    public List<Task> porEstado(TaskStatus status) {
        return repository.findAll().stream()
                .filter(t -> t.getStatus() == status)
                .toList();
    }

    /** Busca una tarea por id: delega en el repositorio y deja subir el Optional TAL CUAL. */
    public Optional<Task> buscarPorId(Long id) {
        return repository.findById(id);
    }

    /** Filtro por prioridad (?priority=): MISMO patrón que porEstado. */
    public List<Task> porPrioridad(Priority priority) {
        return repository.findAll().stream()
                .filter(t -> t.getPriority() == priority)
                .toList();
    }

    /** Busca por fragmento de título y devuelve los resultados ordenados alfabéticamente. */
    public List<Task> buscarPorTitulo(String q) throws TaskValidationException {
        if (q == null || q.strip().isEmpty()) {
            throw new TaskValidationException("El parámetro 'q' es obligatorio.");
        }
        return repository.findByTitleContainingIgnoreCase(q.strip()).stream()
                .sorted(TaskOrders.POR_TITULO)
                .toList();
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>5s</sub>

### `rg`

**findByTitleContainingIgnoreCase|POR\_TITULO|TaskValidationException|class GlobalExceptionHandler**

`"findByTitleContainingIgnoreCase|POR_TITULO|TaskValidationException|class GlobalExceptionHandler" (src)`

<details>
<summary>118 matches</summary>

```
[grep content: 96 matches across 22 file(s) under C:/Users/lssal/taskflow-copilot-luischito/src; delimited groups]

main/java/com/taskflow/advice/GlobalExceptionHandler.java (7 match(es)):
  7: import com.taskflow.exception.TaskValidationException;
  24:  * y la TaskValidationException dando 500.
  42: public class GlobalExceptionHandler {
  52:      * dueDate en el pasado al crear). Es la checked TaskValidationException subiendo desde
  55:     @ExceptionHandler(TaskValidationException.class)
  56:     public ResponseEntity<ErrorResponse> handleTaskValidation(TaskValidationException ex) {
  85:      * operación ("no DONE sin assignee"). TaskService.cambiarStatus tradujo la TaskValidationException

main/java/com/taskflow/exception/TaskNotFoundException.java:6:  * A diferencia de TaskValidationException (checked, para reglas de negocio del input),

main/java/com/taskflow/repository/TaskRepository.java:35:     List<Task> findByTitleContainingIgnoreCase(String fragment);

main/java/com/taskflow/exception/TaskValidationException.java (3 match(es)):
  4:  * TaskValidationException — excepción CHECKED (extiende Exception) para reglas de
  12: public class TaskValidationException extends Exception {
  14:     public TaskValidationException(String mensaje) {

main/java/com/taskflow/exception/TaskStateException.java (2 match(es)):
  13:  * regla de negocio sigue viviendo en Task.setStatus (que lanza la CHECKED TaskValidationException);
  14:  * TaskService.cambiarStatus la CAPTURA y la TRADUCE a esta excepción. Así TaskValidationException

main/java/com/taskflow/controller/TaskController.java (5 match(es)):
  8: import com.taskflow.exception.TaskValidationException;
  41:  * La checked TaskValidationException se declara con throws y SUBE al GlobalExceptionHandler (que la
  80:             throws TaskValidationException {
  120:             throws TaskValidationException {
  137:             throws TaskValidationException {

main/java/com/taskflow/config/DataSeeder.java (3 match(es)):
  3: import com.taskflow.exception.TaskValidationException;
  67:         } catch (TaskValidationException e) {
  103:     private void sembrarTareas() throws TaskValidationException {

main/java/com/taskflow/service/TaskService.java (10 match(es)):
  6: import com.taskflow.exception.TaskValidationException;
  26:  *   - cambiarStatus TRADUCE la checked TaskValidationException que lanza setStatus a la unchecked
  47:     public Task crear(TaskRequest request, Long projectId) throws TaskValidationException {
  56:     public Task reemplazar(Long id, TaskRequest request) throws TaskValidationException {
  75:      * la CHECKED TaskValidationException por la regla "no DONE sin assignee". La CAPTURA y la TRADUCE
  83:         } catch (TaskValidationException e) {
  143:     public List<Task> buscarPorTitulo(String q) throws TaskValidationException {
  145:             throw new TaskValidationException("El parámetro 'q' es obligatorio.");
  147:         return repository.findByTitleContainingIgnoreCase(q.strip()).stream()
  148:                 .sorted(TaskOrders.POR_TITULO)

main/java/com/taskflow/service/TaskOrders.java (2 match(es)):
  33:     /** POR_TITULO — orden alfabético por título, sin distinguir mayúsculas/minúsculas. */
  34:     public static final Comparator<Task> POR_TITULO =

main/java/com/taskflow/model/Task.java (9 match(es)):
  3: import com.taskflow.exception.TaskValidationException;
  109:             throws TaskValidationException {
  112:             throw new TaskValidationException("El título es obligatorio (no puede ir vacío).");
  115:             throw new TaskValidationException(
  121:             throw new TaskValidationException(
  141:             throws TaskValidationException {
  143:             throw new TaskValidationException(
  210:     public void setStatus(TaskStatus status) throws TaskValidationException {
  212:             throw new TaskValidationException(

main/java/com/taskflow/service/ReportService.java (2 match(es)):
  78:      * derived: el LIKE lo hace la BD (findByTitleContainingIgnoreCase); viajan menos filas que traer todo y filtrar en memoria.
  81:         return repo.findByTitleContainingIgnoreCase(q);

test/java/com/taskflow/unit/BusquedaTareasServiceTest.java (9 match(es)):
  3: import com.taskflow.exception.TaskValidationException;
  33:     void buscarPorTitulo_ordenAlfabetico_devuelveTareasOrdenadas() throws TaskValidationException {
  36:         when(repository.findByTitleContainingIgnoreCase("api")).thenReturn(List.of(zeta, alfa));
  44:     void buscarPorTitulo_recortaConsulta_antesDeBuscar() throws TaskValidationException {
  45:         when(repository.findByTitleContainingIgnoreCase("api")).thenReturn(List.of());
  49:         verify(repository).findByTitleContainingIgnoreCase("api");
  54:         assertThrows(TaskValidationException.class, () -> service.buscarPorTitulo(null));
  61:         assertThrows(TaskValidationException.class, () -> service.buscarPorTitulo("   "));
  66:     private Task tarea(Long id, String title) throws TaskValidationException {

test/java/com/taskflow/unit/ProjectSummaryServiceTest.java (3 match(es)):
  4: import com.taskflow.exception.TaskValidationException;
  45:     void resumen_cuentaEstadosYVencidas() throws TaskValidationException {
  72:     private Task tarea(Long id, TaskStatus status, LocalDate dueDate) throws TaskValidationException {

main/java/com/taskflow/mapper/TaskMapper.java (3 match(es)):
  5: import com.taskflow.exception.TaskValidationException;
  32:     public static Task aEntidadNueva(TaskRequest req, Long projectId) throws TaskValidationException {
  44:             throws TaskValidationException {

test/java/com/taskflow/slice/TaskControllerTest.java (3 match(es)):
  6: import com.taskflow.exception.TaskValidationException;
  212:         } catch (TaskValidationException e) {
  220:         } catch (TaskValidationException e) {

test/java/com/taskflow/slice/ProjectControllerTest.java (2 match(es)):
  4: import com.taskflow.exception.TaskValidationException;
  138:         } catch (TaskValidationException e) {

test/java/com/taskflow/slice/BusquedaTareasControllerTest.java (3 match(es)):
  4: import com.taskflow.exception.TaskValidationException;
  58:                 .thenThrow(new TaskValidationException("El parámetro 'q' es obligatorio."));
  65:     private Task tarea(Long id, String title) throws TaskValidationException {

test/java/com/taskflow/unit/ReportServiceTest.java (3 match(es)):
  3: import com.taskflow.exception.TaskValidationException;
  66:         when(repo.findByTitleContainingIgnoreCase("api")).thenReturn(esperado);
  140:         } catch (TaskValidationException e) {

test/java/com/taskflow/unit/TaskServiceTest.java (5 match(es)):
  6: import com.taskflow.exception.TaskValidationException;
  64:         void crear_valida_delegaEnSaveYDevuelveTareaConId() throws TaskValidationException {
  160:         void sinResponsable_filtraYOrdenaPorFechaConNulosAlFinal() throws TaskValidationException {
  216:         } catch (TaskValidationException e) {
  224:         } catch (TaskValidationException e) {

test/java/com/taskflow/unit/TaskValidationTest.java (6 match(es)):
  3: import com.taskflow.exception.TaskValidationException;
  50:             assertThrows(TaskValidationException.class,
  60:     @DisplayName("título null → lanza TaskValidationException")
  61:     void titulo_null_lanzaTaskValidationException() {
  62:         assertThrows(TaskValidationException.class,
  74:         assertThrows(TaskValidationException.class,

test/java/com/taskflow/integration/TaskRepositoryPostgresIT.java (4 match(es)):
  3: import com.taskflow.exception.TaskValidationException;
  85:     void save_asignaId_generadoPorPostgres() throws TaskValidationException {
  96:     void findByStatus_filtraCorrecto_enPostgres() throws TaskValidationException {
  113:     void mapeoDeStatus_sobreviveFlushYClear_enPostgres() throws TaskValidationException {

test/java/com/taskflow/slice/TaskRepositoryTest.java (10 match(es)):
  3: import com.taskflow.exception.TaskValidationException;
  54:                                 Long projectId, Long assigneeId, LocalDate due) throws TaskValidationException {
  62:     void save_asignaIdDesdeLaBaseDeDatos() throws TaskValidationException {
  77:     void findByStatus_filtraCorrecto() throws TaskValidationException {
  90:     void findByProjectId_soloLasDelProyecto() throws TaskValidationException {
  104:     void findByAssigneeIdAndStatus_combinaCriterios() throws TaskValidationException {
  117:     void countByStatus_yTituloContaining() throws TaskValidationException {
  124:         assertThat(taskRepository.findByTitleContainingIgnoreCase("api")).hasSize(2);
  136:     void mapeoDeStatus_sobreviveFlushYClear() throws TaskValidationException {
  168:     void findByStatus_paraCadaEstado_devuelveSoloEseEstado(TaskStatus status) throws TaskValidationException {

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>5s</sub>

### `view`

**view the file at C:\\Users\\lssal\\taskflow-copilot-luischito\\src\\test\\java\\com\\taskflow\\slice\\BusquedaTareasControllerTest.java.**

`C:\Users\lssal\taskflow-copilot-luischito\src\test\java\com\taskflow\slice\BusquedaTareasControllerTest.java`

<details>
<summary>56 lines</summary>

```
package com.taskflow.slice;

import com.taskflow.controller.TaskController;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.model.Priority;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.security.JwtAuthenticationFilter;
import com.taskflow.service.ProjectService;
import com.taskflow.service.TaskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
@AutoConfigureMockMvc(addFilters = false)
class BusquedaTareasControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void buscarTareas_conConsulta_devuelveIdsYTitulosEnOrden() throws Exception {
        when(taskService.buscarPorTitulo("api")).thenReturn(List.of(
                tarea(9L, "Documentar la API con Swagger"),
                tarea(5L, "Optimizar consultas de la API")));

        mockMvc.perform(get("/tasks/search").param("q", "api"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(9))
                .andExpect(jsonPath("$[0].title").value("Documentar la API con Swagger"))
                .andExpect(jsonPath("$[1].id").value(5))
                .andExpect(jsonPath("$[1].title").value("Optimizar consultas de la API"));
    }

    @Test
    void buscarTareas_sinConsulta_devuelve400ConMensajeUniforme() throws Exception {
        when(taskService.buscarPorTitulo(null))
                .thenThrow(new TaskValidationException("El parámetro 'q' es obligatorio."));

        mockMvc.perform(get("/tasks/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El parámetro 'q' es obligatorio."));
    }

    private Task tarea(Long id, String title) throws TaskValidationException {
        return new Task(id, title, "Descripción", TaskStatus.TODO, Priority.MED, 1L, null, null);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>5s</sub>

### `view`

**view the file at C:\\Users\\lssal\\taskflow-copilot-luischito\\src\\test\\java\\com\\taskflow\\unit\\BusquedaTareasServiceTest.java.**

`C:\Users\lssal\taskflow-copilot-luischito\src\test\java\com\taskflow\unit\BusquedaTareasServiceTest.java`

<details>
<summary>53 lines</summary>

```
package com.taskflow.unit;

import com.taskflow.exception.TaskValidationException;
import com.taskflow.model.Priority;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.repository.TaskRepository;
import com.taskflow.service.TaskService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BusquedaTareasServiceTest {

    @Mock
    private TaskRepository repository;

    @InjectMocks
    private TaskService service;

    @Test
    void buscarPorTitulo_ordenAlfabetico_devuelveTareasOrdenadas() throws TaskValidationException {
        Task zeta = tarea(1L, "Zeta API");
        Task alfa = tarea(2L, "Alfa API");
        when(repository.findByTitleContainingIgnoreCase("api")).thenReturn(List.of(zeta, alfa));

        List<Task> resultado = service.buscarPorTitulo("api");

        assertEquals(List.of(2L, 1L), resultado.stream().map(Task::getId).toList());
    }

    @Test
    void buscarPorTitulo_recortaConsulta_antesDeBuscar() throws TaskValidationException {
        when(repository.findByTitleContainingIgnoreCase("api")).thenReturn(List.of());

        service.buscarPorTitulo("  api ");

        verify(repository).findByTitleContainingIgnoreCase("api");
    }

    @Test
    void buscarPorTitulo_nulo_lanzaValidacionSinConsultarRepositorio() {
        assertThrows(TaskValidationException.class, () -> service.buscarPorTitulo(null));

        verifyNoInteractions(repository);
    }

    @Test
    void buscarPorTitulo_vacioTrasRecortar_lanzaValidacionSinConsultarRepositorio() {
        assertThrows(TaskValidationException.class, () -> service.buscarPorTitulo("   "));

        verifyNoInteractions(repository);
    }

    private Task tarea(Long id, String title) throws TaskValidationException {
        return new Task(id, title, "Descripción", TaskStatus.TODO, Priority.MED, 1L, null, null);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>13s</sub>

### Copilot

| # | Gravedad | Archivo:línea | Punto de la checklist | Qué pasa | Qué harías |
|---|---|---|---|---|---|
| 1 | Sugerencia | `src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java:42` | Tests que prueban algo | Los tests nuevos cubren la búsqueda con `api` y la ausencia de `q`, pero no todos los casos de la tabla de resultados esperados. | Añadir cobertura para consulta sin coincidencias (`200` con `[]`), `API`, espacios en blanco a través del endpoint y petición sin token (`401`). |

**Casos sin test:** `q=API`, `q=zzz`, `q=%20%20` a nivel HTTP y búsqueda sin token. El test unitario sí cubre la validación de una consulta en blanco en el servicio.

Veredicto: APROBADO

---

<sub>Generated by [GitHub Copilot CLI](https://github.com/features/copilot/cli)</sub>
