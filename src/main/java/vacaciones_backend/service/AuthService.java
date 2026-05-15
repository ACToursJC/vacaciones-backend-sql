package vacaciones_backend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import vacaciones_backend.util.JwtUtil;

@Service
public class AuthService {

    @Autowired
    private JwtUtil jwtUtil;

    public String generateLocalToken(String username, String rol, String cia, String tip, String mae, String centro) {
        return jwtUtil.generateToken(
                username,
                rol.trim(),
                cia,
                tip,
                mae,
                centro
        );
    }
}