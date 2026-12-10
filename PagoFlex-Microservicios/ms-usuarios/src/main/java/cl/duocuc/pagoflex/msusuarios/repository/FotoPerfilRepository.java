package cl.duocuc.pagoflex.msusuarios.repository;

import cl.duocuc.pagoflex.msusuarios.model.FotoPerfil;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FotoPerfilRepository extends JpaRepository<FotoPerfil, Long> {
}
