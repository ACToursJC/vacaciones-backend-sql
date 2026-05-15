package vacaciones_backend.entity;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CentroCostoId implements Serializable {
    private String co_cia;
    private String co_centro_costo;
}