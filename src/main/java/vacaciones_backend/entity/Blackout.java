package vacaciones_backend.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;

@Data
@Entity
@Table(name = "VAC_BLACKOUT")
public class Blackout {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id_blackout;

    @Column(name = "co_cia")
    private String coCia;

    @Column(name = "co_centro_costo")
    private String coCentroCosto;

    private LocalDate fecha_inicio;
    private LocalDate fecha_fin;
    private String motivo;
    private Boolean activo;
}