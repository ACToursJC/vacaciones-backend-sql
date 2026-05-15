package vacaciones_backend.entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "AREA")
@IdClass(AreaId.class)
public class Area {

    @Id
    private String co_cia;

    @Id
    private String co_area;

    private String de_area;

    private String fg_vigente;
}