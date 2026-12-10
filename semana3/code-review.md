Comentarios de Copilot code review (PR #5) que se aplican:

1. (Medium) Distinguir [] de un cuerpo vacío en el smoke test.
   Archivo: .github/skills/verificar-taskflow/casos-search.ps1, caso q=zzz.
   Problema: un 200 con {} pasa como si fuera []. Una lista vacía llega como $null y {} llega como objeto: la comprobación debe fallar si el cuerpo es un objeto.

3. (Low) Verificar todos los campos de TaskResponse en el test HTTP.
   Archivo: src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java, primer test.

4. (Low) Afirmar que la búsqueda sin coincidencias devuelve una lista vacía.
   Archivo: src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java: agregar un test nuevo con q=zzz, el servicio devuelve lista vacía, respuesta 200 y cuerpo [].
