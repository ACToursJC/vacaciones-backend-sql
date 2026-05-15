package vacaciones_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class LoginResponse {
    private String token;
    private String username;
    private String rol;
    private String co_cia;
    private String co_tip_maestro;
    private String co_maestro;
    private String co_ruc;
    private String co_centro_costo;
    private String nombreCompleto;
}