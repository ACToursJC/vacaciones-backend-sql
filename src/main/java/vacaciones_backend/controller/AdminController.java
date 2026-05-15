package vacaciones_backend.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vacaciones_backend.entity.*;
import vacaciones_backend.repository.*;
import vacaciones_backend.service.VacacionService;
import vacaciones_backend.dto.EmpleadoResumenDTO;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "http://localhost:4200")
public class AdminController {

    @Autowired private BlackoutRepository blackoutRepo;
    @Autowired private VacacionRepository vacacionRepo;
    @Autowired private VacacionService vacacionService;
    @Autowired private CentroCostoRepository centroCostoRepo;
    @Autowired private MaestroRepository maestroRepo;
    @Autowired private NotificacionRepository notiRepo;

    // 1. Listar personal (MAESTRO)
    @GetMapping("/personal-vacaciones")
    public List<Maestro> listarPersonalVacaciones() {
        return maestroRepo.findAll();
    }

    // 2. Agregar días
    @PostMapping("/agregar-dias")
    public ResponseEntity<?> agregarDias(
            @RequestParam String cia,
            @RequestParam String tip,
            @RequestParam String mae,
            @RequestParam Float diasAAgregar) {

        // Usamos los nombres de variables actualizados en MaestroId
        MaestroId id = new MaestroId(cia, tip, mae);
        Maestro m = maestroRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Empleado no encontrado"));

        float actual = m.getNu_dias_vacac() != null ? m.getNu_dias_vacac() : 0f;

        if (actual + diasAAgregar > 30) {
            return ResponseEntity.badRequest().body("La suma no puede exceder los 30 días totales");
        }

        m.setNu_dias_vacac(actual + diasAAgregar);
        maestroRepo.save(m);

        return ResponseEntity.ok().build();
    }

    // 3. Marcar notificaciones como leídas
    @PostMapping("/notificaciones/leer-todas")
    public ResponseEntity<?> marcarTodasLeidas(
            @RequestParam String cia,
            @RequestParam String tip,
            @RequestParam String mae) {

        // Nombre del método actualizado en el Repositorio
        List<Notificacion> notas = notiRepo.findByMaestro_CoCiaAndMaestro_CoTipMaestroAndMaestro_CoMaestroAndLeidoFalse(cia, tip, mae);
        notas.forEach(n -> n.setLeido(true));
        notiRepo.saveAll(notas);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/blackouts")
    public List<Blackout> listarTodos() {
        return blackoutRepo.findAll();
    }

    @GetMapping("/areas")
    public List<CentroCosto> listarAreas() {
        return centroCostoRepo.findAll();
    }

    // 4. Crear Blackout
    @PostMapping("/blackout")
    public Blackout crearBlackout(@RequestBody Map<String, Object> payload) {
        Blackout b = new Blackout();
        Map<String, String> areaData = (Map<String, String>) payload.get("area");

        // Usamos los setters
        b.setCoCia(areaData.get("co_cia"));
        b.setCoCentroCosto(areaData.get("co_area"));
        b.setFecha_inicio(LocalDate.parse(payload.get("fecha_inicio").toString()));
        b.setFecha_fin(LocalDate.parse(payload.get("fecha_fin").toString()));
        b.setMotivo(payload.get("motivo").toString());
        b.setActivo(true);

        return blackoutRepo.save(b);
    }

    @DeleteMapping("/blackout/{id}")
    public void eliminarBlackout(@PathVariable Integer id) {
        blackoutRepo.deleteById(id);
    }

    @GetMapping("/solicitudes-pendientes")
    public List<Vacacion> listarPendientes() {
        return vacacionRepo.findAll().stream()
                .filter(v -> "PENDIENTE".equals(v.getEstado()))
                .collect(Collectors.toList());
    }

    @PostMapping("/procesar-solicitud")
    public void procesar(@RequestParam Integer id,
                         @RequestParam String estado,
                         @RequestParam String adminUser,
                         @RequestParam String observacion) {
        vacacionService.responderSolicitud(id, estado, adminUser, observacion);
    }

    // 5. Resumen detallado
    @GetMapping("/resumen-solicitudes")
    public List<EmpleadoResumenDTO> getResumenSolicitudes() {
        return maestroRepo.findAll().stream().map(m -> {

            // Llamada al método del repositorio actualizado
            List<Vacacion> historial = vacacionRepo.findByMaestroCoCiaAndMaestroCoTipMaestroAndMaestroCoMaestro(
                    m.getCoCia(), m.getCoTipMaestro(), m.getCoMaestro());

            double aprobados = historial.stream()
                    .filter(v -> "APROBADO".equals(v.getEstado()))
                    .mapToDouble(Vacacion::getDias)
                    .sum();

            long pendientes = historial.stream()
                    .filter(v -> "PENDIENTE".equals(v.getEstado()))
                    .count();

            float totalDerecho = m.getNu_dias_vacac() != null ? m.getNu_dias_vacac() : 0f;
            double disponibles = (double) (totalDerecho - aprobados);

            // Enviamos los 9 argumentos requeridos por el DTO
            return new EmpleadoResumenDTO(
                    m.getCoCia(),
                    m.getCoTipMaestro(),
                    m.getCoMaestro(),
                    m.getCoRuc(),
                    m.getNombre() + " " + m.getApellido(),
                    m.getCoCentroCosto(),
                    aprobados,
                    disponibles,
                    pendientes
            );
        }).collect(Collectors.toList());
    }

    @GetMapping("/actividad-personal")
    public List<Vacacion> listarActividadPersonal() {
        return vacacionRepo.findAll();
    }
}