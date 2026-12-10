# Proyecto final · Semana 3 · GitHub Copilot

**Alumno:** Luis Alberto Salazar Canche · **Usuario de GitHub:** LuisChito

## 1. Qué construí

| | Feature | Especificación |
|---|---|---|
| [x] | `GET /tasks/search?q=` — buscar tareas por título | [`specs/search.md`](../specs/search.md) |

## 2. El pull request

- **URL del PR (mergeado):** https://github.com/LuisChito/taskflow-copilot-luischito/pull/5
- **Commit del merge en `main`:** `76d0be3 Merge pull request #5 from LuisChito/feature/search`
- **Comentarios de Copilot code review:** 4 (1 de gravedad media y 3 bajas)

## 3. Cómo lo hice

| Paso | Qué hice | Evidencia |
|---|---|---|
| Rama y spec | `git switch -c feature/search` y copié la spec a `specs/` | `git log --oneline main..feature/search` (antes del merge) |
| Implementación | `copilot -p "/crear-endpoint-taskflow …"` con `gpt-6-luna` | `semana3/sesion-implementacion.md` (tiene la línea `Skill "crear-endpoint-taskflow" loaded successfully`) |
| Revisión | agente `revisor` sobre `semana3/proyecto-final.diff` | `semana3/revision.md` (termina con `Veredicto: APROBADO`) |
| Tests | `mvn clean test` en verde | `Tests run: 84, Failures: 0, Errors: 0, Skipped: 0` |
| Comprobación REST | `verificar.ps1` con `casos-search.ps1` | sección 5 de este documento |
| Code review | Copilot en el PR | la pestaña *Files changed* del PR #5 |

## 4. Qué hizo el agente y qué corregí yo

| # | Qué hizo mal el agente (archivo) | Quién lo detectó | Cómo quedó corregido |
|---|---|---|---|
| 1 | El smoke test aceptaba un 200 con `{}` como si fuera `[]` (`casos-search.ps1`, caso `q=zzz`) | Copilot code review (gravedad media) | Comprobé que era cierto: una lista vacía llega como `$null` y `{}` como objeto. Corregido con `copilot -p "Lee semana3/code-review.md y aplica esos comentarios…"`, commit 6a42d37; `verificar.ps1` sigue en 14/14 OK |
| 2 | El test HTTP solo verificaba `id` y `title` (`BusquedaTareasControllerTest.java`) | Copilot code review (baja) | Mismo prompt y commit: ahora comprueba los ocho campos de `TaskResponse` |
| 3 | Faltaba un test de la búsqueda sin coincidencias (`BusquedaTareasControllerTest.java`) | Copilot code review (baja) | Mismo prompt y commit: test nuevo con `q=zzz`, 200 y cuerpo `[]` |
| 4 | Copilot pidió marcar `q` como obligatorio en OpenAPI (`TaskController.java`) | Copilot code review (baja) | No lo apliqué. La spec fija `required = false` a propósito para que la falta de `q` llegue al servicio y salga el 400 uniforme, y el proyecto no usa `@Parameter` en ningún controller (`git grep -n "@Parameter" -- src/main` sin resultados) |
| 5 | El revisor señaló casos de la spec sin test HTTP: `q=API`, `q=zzz`, `q=%20%20` y sin token (`BusquedaTareasControllerTest.java`); era una sugerencia, con veredicto APROBADO | revisor | Quedaron cubiertos de punta a punta en `casos-search.ps1` con `verificar.ps1` (14/14 OK), no con más tests de slice |
| 6 | `mvn -q test` falló dos veces con 2 errores en `SecurityRulesTest` (`The given id must not be null`), también cuando el agente corrió la suite. No son tests de esta feature | test y yo | No los toqué. Con `mvn clean test` la suite pasa completa (84 tests). Causa (explicada en el grupo y comprobada en el repo): la extensión de Java de VS Code compila en `target` sin `-parameters`, y `@PreAuthorize` no resuelve `#id` en `ProjectController`; `mvn clean test` recompila con la configuración de Maven |

**Lo que el agente hizo bien a la primera:** `TaskService.buscarPorTitulo` y el endpoint en `TaskController` quedaron como pedía la spec (+19 líneas, sin borrados), sin DTO ni mapper nuevos, y no modificó ningún test que ya estaba en `main`.

## 5. Comprobaciones REST

```text
Repositorio: C:\Users\lssal\taskflow-copilot-luischito
URL de la app: http://127.0.0.1:8080
Empaquetando con Maven (mvn -q package -DskipTests), tarda unos segundos...
App arrancando (PID 32036). Esperando a que /info responda...
App lista en 6 s.
[OK]    GET /tasks/overdue devuelve solo la tarea 7
[OK]    GET /tasks/unassigned devuelve las tareas 4 y 6
[OK]    GET /projects/1/summary
[OK]    GET /projects/2/summary
[OK]    GET /projects/3/summary
[OK]    GET /projects/99/summary responde 404
[OK]    GET /projects/1/summary sin token responde 401
[OK]    GET /tasks/search?q=api devuelve 9 y 5, en ese orden
[OK]    GET /tasks/search?q=API devuelve lo mismo (no distingue mayúsculas)
[OK]    GET /tasks/search?q=zzz devuelve 200 con []
[OK]    GET /tasks/search?q=(espacios) responde 400 con el mensaje de la spec
[OK]    GET /tasks/search sin q responde 400 con el mensaje de la spec
[OK]    GET /tasks/search sin token responde 401
App detenida (PID 32036).
[OK]    App apagada: el puerto 8080 ya no responde
RESULTADO: 14/14 OK
```

## 6. Créditos de la semana

| Qué | AI credits |
|---|---|
| Usados en diciembre según github.com (incluye semanas anteriores si usaste Copilot antes) | 547 (de 1,500 del plan; 526.36 del Code Review model, 17.63 GPT-6 Luna, 2.28 Fusion GPT-6.1 Terra y 0.73 GPT-5.6 Luna) |
| Implementación con la skill (`AI Credits` del PF-2) | 1.35 (0.41 + 0.94: el primer intento no pudo correr porque la spec aún no estaba en el repo) |
| Revisión del `revisor` (`AI Credits` del PF-3) | no registrado (no anoté la línea al terminar) |
| Correcciones del PF-4 y del PF-6, si hubo (`AI Credits`) | 0.9 (solo PF-6; el PF-4 no hizo falta porque el veredicto fue APROBADO) |
