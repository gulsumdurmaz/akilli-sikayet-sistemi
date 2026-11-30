package tr.edu.gazi.akillisikayet.service;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import tr.edu.gazi.akillisikayet.domain.Birim;
import tr.edu.gazi.akillisikayet.domain.BirimRequest;
import tr.edu.gazi.akillisikayet.repository.BirimRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BirimServiceTest {

    @Mock
    private BirimRepository repository;

    @InjectMocks
    private BirimService service;

    @Test
    void updateRejectsParentThatWouldCreateACycle() {
        when(repository.findById(4L)).thenReturn(Optional.of(new Birim(4L, "Alt", 2L, "Ust")));
        when(repository.isDescendant(4L, 2L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.update(4L, new BirimRequest("Alt", 2L))
        );

        assertEquals(400, exception.getStatusCode().value());
        verify(repository, org.mockito.Mockito.never()).update(4L, "Alt", 2L);
    }
}
