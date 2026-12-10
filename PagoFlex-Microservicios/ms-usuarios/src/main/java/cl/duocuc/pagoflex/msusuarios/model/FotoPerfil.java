package cl.duocuc.pagoflex.msusuarios.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "fotos_perfil")
public class FotoPerfil {

    @Id
    private Long idUsuario;

    @Lob
    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String imagen;
}
