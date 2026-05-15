package vacaciones_backend.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "VAC_NOTIFICACIONES")
public class Notificacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id_notificacion;

    @ManyToOne
    @JoinColumns({
            @JoinColumn(name = "co_cia", referencedColumnName = "co_cia"),
            @JoinColumn(name = "co_tip_maestro", referencedColumnName = "co_tip_maestro"),
            @JoinColumn(name = "co_maestro", referencedColumnName = "co_maestro")
    })
    private Maestro maestro;

    private String titulo;
    private String mensaje;
    private Boolean leido = false;
    private LocalDateTime fecha = LocalDateTime.now();
}