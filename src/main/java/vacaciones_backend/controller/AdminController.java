package vacaciones_backend.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vacaciones_backend.entity.*;
import vacaciones_backend.repository.*;
import vacaciones_backend.service.VacacionService;
import vacaciones_backend.dto.EmpleadoResumenDTO;
import vacaciones_backend.util.JwtUtil; // SOLUCIONA EL ERROR DE SYMBOL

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
    @Autowired private SaldoVacacionRepository saldoRepo;
    @Autowired private JwtUtil jwtUtil;

    @GetMapping("/personal-vacaciones")
    public List<Map<String, Object>> listarPersonalVacaciones(@RequestHeader("Authorization") String token) {
        // 1. Extraer información del administrador desde el Token JWT
        String jwt = token.substring(7);
        String rol = jwtUtil.extractRol(jwt).trim();
        String ciaAdmin = jwtUtil.extractCia(jwt);
        String centroAdmin = jwtUtil.extractCentroCosto(jwt);

        return maestroRepo.findAll().stream()
                .filter(m -> {
                    // FILTRO DE SEGURIDAD POR ROL (Igual al backend 1)
                    if ("SUPERADMIN".equals(rol)) {
                        return m.getCoCia().equals(ciaAdmin);
                    }
                    // El ADMIN solo ve personal de su misma compañía y su mismo Centro de Costo
                    return m.getCoCia().equals(ciaAdmin) &&
                            centroAdmin != null && centroAdmin.equals(m.getCoCentroCosto());
                })
                .map(m -> {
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

                    // 2. CÁLCULO DE DÍAS APROBADOS (Historial de solicitudes)
                    List<Vacacion> solicitudes = vacacionRepo.findByMaestroCoCiaAndMaestroCoTipMaestroAndMaestroCoMaestro(
                            m.getCoCia(), m.getCoTipMaestro(), m.getCoMaestro());

                    double aprobados = solicitudes.stream()
                            .filter(v -> "APROBADO".equals(v.getEstado()))
                            .mapToDouble(v -> v.getDias() != null ? v.getDias() : 0.0)
                            .sum();

                    // 3. CÁLCULO DE DÍAS TOTALES DISPONIBLES (Sumando periodos / vacaciones atrasadas)
                    // Esto da paridad con el funcionamiento de "Años atrasados"
                    List<SaldoVacacion> saldos = saldoRepo.findByCoCiaAndCoTipMaestroAndCoMaestro(
                            m.getCoCia(), m.getCoTipMaestro(), m.getCoMaestro());

                    float totalDiasDerecho = 0f;
                    float consumidosEnSaldos = 0f;

                    for (SaldoVacacion s : saldos) {
                        totalDiasDerecho += (s.getDiasTotales() != null ? s.getDiasTotales() : 0f);
                        consumidosEnSaldos += (s.getDiasConsumidos() != null ? s.getDiasConsumidos() : 0f);
                    }

                    // Si no tiene registros en VAC_SALDOS, usamos el valor de Maestro por defecto
                    if (saldos.isEmpty()) {
                        totalDiasDerecho = m.getNu_dias_vacac() != null ? m.getNu_dias_vacac() : 0f;
                    }

                    map.put("diasAprobados", aprobados);
                    map.put("diasDisponibles", (double)(totalDiasDerecho - consumidosEnSaldos));

                    return map;
                }).collect(Collectors.toList());
    }

    @PostMapping("/actualizar-saldo")
    public ResponseEntity<?> actualizarSaldo(
            @RequestParam String cia,
            @RequestParam String tip,
            @RequestParam String mae,
            @RequestParam Integer anio,
            @RequestParam Float diasTotales) {
        try {
            vacacionService.actualizarSaldoManual(cia, tip, mae, anio, diasTotales);
            return ResponseEntity.ok().body("{\"message\": \"Saldo actualizado correctamente\"}");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(e.getMessage());
        }
    }

    @GetMapping("/personal-por-area/{coCentroCosto}")
    public List<Maestro> listarPorArea(@PathVariable String coCentroCosto) {
        return maestroRepo.findAll().stream()
                .filter(m -> coCentroCosto.equals(m.getCoCentroCosto()))
                .collect(Collectors.toList());
    }

    @GetMapping("/blackouts")
    public List<Blackout> listarBlackouts() {
        return blackoutRepo.findAll();
    }

    @PostMapping("/blackout")
    public ResponseEntity<?> crearBlackout(@RequestBody Map<String, Object> payload) {
        try {
            Blackout b = new Blackout();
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

    @GetMapping("/resumen-solicitudes")
    public List<EmpleadoResumenDTO> getResumenSolicitudes() {
        return vacacionService.getResumenSolicitudesGlobal();
    }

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