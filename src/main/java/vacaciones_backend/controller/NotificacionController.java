package vacaciones_backend.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import vacaciones_backend.entity.Notificacion;
import vacaciones_backend.repository.NotificacionRepository;
import java.util.List;

@RestController
@RequestMapping("/api/notificaciones")
@CrossOrigin(origins = "*")
public class NotificacionController {

    @Autowired private NotificacionRepository notiRepo;

    @GetMapping("/pendientes")
    public List<Notificacion> getNotificaciones(
            @RequestParam String cia,
            @RequestParam String tip,
            @RequestParam String mae) {
        return notiRepo.findByMaestro_CoCiaAndMaestro_CoTipMaestroAndMaestro_CoMaestroAndLeidoFalse(cia, tip, mae);
    }

    @PostMapping("/leer/{id}")
    public void marcarLeida(@PathVariable Integer id) {
        Notificacion n = notiRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Notificación no encontrada"));
        n.setLeido(true);
        notiRepo.save(n);
    }

    @PostMapping("/leer-todas")
    public void marcarTodasLeidas(
            @RequestParam String cia,
            @RequestParam String tip,
            @RequestParam String mae) {
        List<Notificacion> notas = notiRepo.findByMaestro_CoCiaAndMaestro_CoTipMaestroAndMaestro_CoMaestroAndLeidoFalse(cia, tip, mae);
        notas.forEach(n -> n.setLeido(true));
        notiRepo.saveAll(notas);
    }
}