package cl.duocuc.pagoflex.msusuarios.service;

import cl.duocuc.pagoflex.msusuarios.dto.FotoDTO;
import cl.duocuc.pagoflex.msusuarios.model.FotoPerfil;
import cl.duocuc.pagoflex.msusuarios.repository.FotoPerfilRepository;
import cl.duocuc.pagoflex.msusuarios.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Base64;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class FotoPerfilService {

    public static final int TAMANO_MAXIMO = 2_000_000;

    private final FotoPerfilRepository fotoPerfilRepository;
    private final UsuarioRepository usuarioRepository;

    public Optional<FotoDTO> obtener(Long idUsuario) {
        Optional<FotoPerfil> op = fotoPerfilRepository.findById(idUsuario);
        if (op.isPresent()) {
            return Optional.of(new FotoDTO(op.get().getImagen()));
        }
        return Optional.empty();
    }

    public void guardar(Long idUsuario, FotoDTO datos) {
        if (!usuarioRepository.existsById(idUsuario)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado");
        }
        String imagen = datos.getImagen() == null ? "" : datos.getImagen().trim();
        if (imagen.isEmpty() || imagen.length() > TAMANO_MAXIMO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La foto no es válida o es muy grande");
        }
        try {
            Base64.getDecoder().decode(imagen);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La foto no es válida o es muy grande");
        }
        fotoPerfilRepository.save(new FotoPerfil(idUsuario, imagen));
    }

    public void borrar(Long idUsuario) {
        if (fotoPerfilRepository.existsById(idUsuario)) {
            fotoPerfilRepository.deleteById(idUsuario);
        }
    }
}
