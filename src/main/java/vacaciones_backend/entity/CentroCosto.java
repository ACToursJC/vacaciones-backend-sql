package vacaciones_backend.entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "CENTRO_COSTO")
@IdClass(CentroCostoId.class)
public class CentroCosto {

    @Id
    @Column(name = "co_cia")
    private String co_cia;

    @Id
    @Column(name = "co_centro_costo")
    private String co_centro_costo;

    @Column(name = "de_centro_costo")
    private String de_centro_costo;

}