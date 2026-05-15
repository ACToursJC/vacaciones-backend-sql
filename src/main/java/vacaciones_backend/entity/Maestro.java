package vacaciones_backend.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@Data
@Entity
@Table(name = "MAESTRO")
@IdClass(MaestroId.class)
public class Maestro {
    @Id @Column(name = "co_cia") private String coCia;
    @Id @Column(name = "co_tip_maestro") private String coTipMaestro;
    @Id @Column(name = "co_maestro") private String coMaestro;

    @Column(name = "de_nombres") private String nombre;
    @Column(name = "de_apellidos") private String apellido;
    @Column(name = "co_ruc") private String coRuc;
    @Column(name = "co_centro_costo") private String coCentroCosto;
    @Column(name = "nu_dias_vacac") private Float nu_dias_vacac;
    private java.util.Date fe_cese;
    private java.util.Date fe_ingreso;
}