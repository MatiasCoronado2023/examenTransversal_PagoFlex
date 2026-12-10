package cl.duocuc.pagoflex.msusuarios.service;

import cl.duocuc.pagoflex.msusuarios.dto.FotoDTO;
import cl.duocuc.pagoflex.msusuarios.model.FotoPerfil;
import cl.duocuc.pagoflex.msusuarios.repository.FotoPerfilRepository;
import cl.duocuc.pagoflex.msusuarios.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FotoPerfilServiceTest {

    @Mock
    private FotoPerfilRepository fotoPerfilRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private FotoPerfilService fotoPerfilService;

    @Test
    void guardar_fotoValida_laGuardaConElIdDelUsuario() {
        when(usuarioRepository.existsById(1L)).thenReturn(true);

        fotoPerfilService.guardar(1L, new FotoDTO("aG9sYQ=="));

        verify(fotoPerfilRepository).save(new FotoPerfil(1L, "aG9sYQ=="));
    }

    @Test
    void guardar_textoQueNoEsImagen_responde400() {
        when(usuarioRepository.existsById(1L)).thenReturn(true);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> fotoPerfilService.guardar(1L, new FotoDTO("esto no es base64!!")));

        assertEquals(400, error.getStatusCode().value());
        verify(fotoPerfilRepository, never()).save(any());
    }

    @Test
    void guardar_usuarioQueNoExiste_responde404() {
        when(usuarioRepository.existsById(99L)).thenReturn(false);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> fotoPerfilService.guardar(99L, new FotoDTO("aG9sYQ==")));

        assertEquals(404, error.getStatusCode().value());
    }

    @Test
    void obtener_sinFoto_devuelveVacio() {
        when(fotoPerfilRepository.findById(1L)).thenReturn(Optional.empty());

        assertTrue(fotoPerfilService.obtener(1L).isEmpty());
    }
}
