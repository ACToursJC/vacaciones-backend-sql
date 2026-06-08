package vacaciones_backend.entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "VAC_SALDOS")
public class SaldoVacacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id_saldo;

    @Column(name = "co_cia")
    private String coCia;

    @Column(name = "co_tip_maestro")
    private String coTipMaestro;

    @Column(name = "co_maestro")
    private String coMaestro;

    private Integer periodo;

    @Column(name = "dias_totales")
    private Float diasTotales;

    @Column(name = "dias_consumidos")
    private Float diasConsumidos;
}