package vacaciones_backend.entity;

import java.io.Serializable;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaestroId implements Serializable {
    private String coCia;
    private String coTipMaestro;
    private String coMaestro;
}