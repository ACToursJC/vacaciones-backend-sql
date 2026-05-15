package vacaciones_backend.entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "VAC_CONFIGURACION_AREA")
public class ConfiguracionArea {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id_config;

    @Column(name = "co_cia")
    private String coCia;

    @Column(name = "co_centro_costo")
    private String coCentroCosto;

    @Column(name = "max_personas_vacaciones")
    private Integer maxPersonasVacaciones;

    @Column(name = "permite_solapamiento")
    private Boolean permiteSolapamiento;
}