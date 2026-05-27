package vacaciones_backend.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "VAC_SOLICITUDES")
public class Vacacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id_vacacion;

    @ManyToOne
    @JoinColumns({
            @JoinColumn(name = "co_cia", referencedColumnName = "co_cia"),
            @JoinColumn(name = "co_tip_maestro", referencedColumnName = "co_tip_maestro"),
            @JoinColumn(name = "co_maestro", referencedColumnName = "co_maestro")
    })
    private Maestro maestro;

    private LocalDate fecha_inicio;
    private LocalDate fecha_fin;
    private Integer dias;
    private String estado;
    private LocalDateTime fecha_solicitud = LocalDateTime.now();
    private LocalDateTime fecha_aprobacion;
    private String aprobado_por;
    private String observacion;

    @Column(name = "fg_excepcion")
    private Boolean fgExcepcion = false;
}