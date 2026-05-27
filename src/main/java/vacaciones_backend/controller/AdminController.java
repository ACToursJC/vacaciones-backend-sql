package vacaciones_backend.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vacaciones_backend.entity.*;
import vacaciones_backend.repository.*;
import vacaciones_backend.service.VacacionService;
import vacaciones_backend.dto.EmpleadoResumenDTO;

import java.time.LocalDate;
import java.util.*;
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

    /**
     * 1. Listar personal con cálculos detallados (Para PersonalComponent y Dashboard Admin)
     * Combina datos del Maestro con cálculos de días aprobados y disponibles en tiempo real.
     */
    @GetMapping("/personal-vacaciones")
    public List<Map<String, Object>> listarPersonalVacaciones() {
        return maestroRepo.findAll().stream().map(m -> {
            Map<String, Object> map = new HashMap<>();

            // Campos de identidad
            map.put("coCia", m.getCoCia());
            map.put("coTipMaestro", m.getCoTipMaestro());
            map.put("coMaestro", m.getCoMaestro());

            // Campos de información
            map.put("nombre", m.getNombre());
            map.put("apellido", m.getApellido());
            map.put("nombreCompleto", (m.getNombre() + " " + m.getApellido()).trim());
            map.put("coRuc", m.getCoRuc());
            map.put("coCentroCosto", m.getCoCentroCosto());
            map.put("feIngreso", m.getFe_ingreso());

            // Cálculos de días (Historial)
            List<Vacacion> solicitudes = vacacionRepo.findByMaestroCoCiaAndMaestroCoTipMaestroAndMaestroCoMaestro(
                    m.getCoCia(), m.getCoTipMaestro(), m.getCoMaestro());

            double aprobados = solicitudes.stream()
                    .filter(v -> "APROBADO".equals(v.getEstado()))
                    .mapToDouble(v -> v.getDias() != null ? v.getDias() : 0.0)
                    .sum();

            float totalBase = m.getNu_dias_vacac() != null ? m.getNu_dias_vacac() : 0f;

            map.put("diasAprobados", aprobados);
            map.put("diasDisponibles", (double)(totalBase - aprobados));

            return map;
        }).collect(Collectors.toList());
    }

    /**
     * 2. Actualizar saldo manual (Lógica de negocio del backend 1)
     * No solo suma, sino que establece cuántos días LIBRES debe tener el usuario.
     */
    @PostMapping("/actualizar-saldo")
    public ResponseEntity<?> actualizarSaldo(
            @RequestParam String cia,
            @RequestParam String tip,
            @RequestParam String mae,
            @RequestParam Float diasDisponiblesDeseados) {
        try {
            vacacionService.actualizarSaldoManual(cia, tip, mae, diasDisponiblesDeseados);
            return ResponseEntity.ok().body("{\"message\": \"Saldo actualizado y notificación enviada\"}");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(e.getMessage());
        }
    }

    /**
     * 3. Listado de personal por Centro de Costo (Área)
     */
    @GetMapping("/personal-por-area/{coCentroCosto}")
    public List<Maestro> listarPorArea(@PathVariable String coCentroCosto) {
        return maestroRepo.findAll().stream()
                .filter(m -> coCentroCosto.equals(m.getCoCentroCosto()))
                .collect(Collectors.toList());
    }

    /**
     * 4. Gestión de Blackouts (Restricciones)
     */
    @GetMapping("/blackouts")
    public List<Blackout> listarBlackouts() {
        return blackoutRepo.findAll();
    }

    @PostMapping("/blackout")
    public ResponseEntity<?> crearBlackout(@RequestBody Map<String, Object> payload) {
        try {
            Blackout b = new Blackout();
            // Soporta el objeto anidado 'area' que suele enviar el frontend
            Map<String, String> areaData = (Map<String, String>) payload.get("area");

            b.setCoCia(areaData.get("co_cia"));
            b.setCoCentroCosto(areaData.get("co_centro_costo") != null ?
                    areaData.get("co_centro_costo") : areaData.get("co_area"));

            b.setFecha_inicio(LocalDate.parse(payload.get("fecha_inicio").toString()));
            b.setFecha_fin(LocalDate.parse(payload.get("fecha_fin").toString()));
            b.setMotivo(payload.get("motivo").toString());
            b.setActivo(true);

            blackoutRepo.save(b);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error: " + e.getMessage());
        }
    }

    @DeleteMapping("/blackout/{id}")
    public void eliminarBlackout(@PathVariable Integer id) {
        blackoutRepo.deleteById(id);
    }

    /**
     * 5. Gestión de Solicitudes (Filtros de estado)
     */
    @GetMapping("/solicitudes-pendientes")
    public List<Vacacion> listarPendientes() {
        return vacacionRepo.findAll().stream()
                .filter(v -> "PENDIENTE".equals(v.getEstado()))
                .collect(Collectors.toList());
    }

    @GetMapping("/solicitudes-revision")
    public List<Vacacion> listarRevision() {
        return vacacionRepo.findAll().stream()
                .filter(v -> "REVISIÓN".equals(v.getEstado()))
                .collect(Collectors.toList());
    }

    @PostMapping("/procesar-solicitud")
    public void procesar(@RequestParam Integer id,
                         @RequestParam String estado,
                         @RequestParam String adminUser,
                         @RequestParam String observacion) {
        vacacionService.responderSolicitud(id, estado, adminUser, observacion);
    }

    /**
     * 6. Resumen de Solicitudes (DTO para reportes)
     */
    @GetMapping("/resumen-solicitudes")
    public List<EmpleadoResumenDTO> getResumenSolicitudes() {
        return vacacionService.getResumenSolicitudesGlobal();
    }

    /**
     * 7. Utilidades de Áreas y Notificaciones
     */
    @GetMapping("/areas")
    public List<CentroCosto> listarAreas() {
        return centroCostoRepo.findAll();
    }

    @PostMapping("/notificaciones/leer-todas")
    public ResponseEntity<?> marcarTodasLeidas(
            @RequestParam String cia, @RequestParam String tip, @RequestParam String mae) {
        List<Notificacion> notas = notiRepo.findByMaestro_CoCiaAndMaestro_CoTipMaestroAndMaestro_CoMaestroAndLeidoFalse(cia, tip, mae);
        notas.forEach(n -> n.setLeido(true));
        notiRepo.saveAll(notas);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/actividad-personal")
    public List<Vacacion> listarActividadPersonal() {
        return vacacionRepo.findAll();
    }
}