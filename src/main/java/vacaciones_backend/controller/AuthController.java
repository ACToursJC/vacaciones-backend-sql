package vacaciones_backend.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import vacaciones_backend.dto.LoginResponse;
import vacaciones_backend.service.AuthService;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/login")
    public LoginResponse login(@RequestBody Map<String, Object> request) {
        String username = (String) request.get("username");
        String rolExt = (String) request.get("co_role");
        String cia = "01";
        String tip = (String) request.get("co_tip_maestro");
        String mae = (String) request.get("co_maestro");
        String centro = (String) request.get("co_centro_costo");
        String ruc = (String) request.get("co_ruc");
        String nombre = (String) request.get("de_nom_solicitante") + " " + (String) request.get("de_pat_solicitante");

        String token = authService.generateLocalToken(username, rolExt, cia, tip, mae, centro);

        return new LoginResponse(
                token,
                username,
                rolExt.trim(),
                cia,
                tip,
                mae,
                ruc,
                centro,
                nombre
        );
    }
}