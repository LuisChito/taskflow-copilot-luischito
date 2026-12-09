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
