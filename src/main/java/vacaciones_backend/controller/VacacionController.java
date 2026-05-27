package vacaciones_backend.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import vacaciones_backend.entity.Vacacion;
import vacaciones_backend.repository.VacacionRepository;
import vacaciones_backend.service.VacacionService;
import java.util.List;

@RestController
@RequestMapping("/api/vacaciones")
@CrossOrigin(origins = "*")
public class VacacionController {

    @Autowired private VacacionService vacacionService;
    @Autowired private VacacionRepository vacacionRepo;

    @PostMapping("/solicitar")
    public String solicitar(@RequestBody Vacacion solicitud) {
        return vacacionService.solicitarVacacion(solicitud);
    }

    @PostMapping("/solicitar-excepcion")
    public String solicitarExcepcion(@RequestBody Vacacion solicitud) {
        return vacacionService.solicitarExcepcion(solicitud, solicitud.getObservacion());
    }

    @GetMapping("/mis-vacaciones")
    public List<Vacacion> misVacaciones(@RequestParam String cia, @RequestParam String tip, @RequestParam String mae) {
        return vacacionRepo.findByMaestroCoCiaAndMaestroCoTipMaestroAndMaestroCoMaestro(cia, tip, mae);
    }

    @DeleteMapping("/eliminar/{id}")
    public void eliminar(@PathVariable Integer id) {
        vacacionService.eliminarSolicitud(id);
    }


}