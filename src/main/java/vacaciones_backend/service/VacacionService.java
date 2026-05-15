package vacaciones_backend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vacaciones_backend.entity.*;
import vacaciones_backend.repository.*;
import vacaciones_backend.dto.DashboardDTO;
import vacaciones_backend.dto.EmpleadoResumenDTO;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class VacacionService {

    @Autowired private VacacionRepository vacacionRepo;
    @Autowired private BlackoutRepository blackoutRepo;
    @Autowired private NotificacionRepository notiRepo;
    @Autowired private MaestroRepository maestroRepo;
    @Autowired private ConfiguracionAreaRepository configRepo;
    @Autowired private NotificationService pushService;

    @Transactional
    public String solicitarVacacion(Vacacion solicitud) {
        Maestro empleado = solicitud.getMaestro();
        String centro = empleado.getCoCentroCosto();

        // --- VALIDACIÓN 1: BLACKOUT  ---
        List<Object[]> resultadoBlackout = blackoutRepo.validarBlackoutSP(
                empleado.getCoCia(), centro, solicitud.getFecha_inicio(), solicitud.getFecha_fin());

        if (!resultadoBlackout.isEmpty()) {
            // El SP devolvió filas, significa que hay un bloqueo
            return "BLOQUEO: La fecha seleccionada coincide con una restricción de área.";
        }

        // --- VALIDACIÓN 2: SOLAPAMIENTO ---
        List<Object[]> resultadoCruce = vacacionRepo.validarSolapamientoSP(
                empleado.getCoCia(), centro, solicitud.getFecha_inicio(), solicitud.getFecha_fin());

        if (!resultadoCruce.isEmpty()) {
            // El SP devuelve: [conteo, limite]
            int actuales = ((Number) resultadoCruce.get(0)[0]).intValue();
            int limite = ((Number) resultadoCruce.get(0)[1]).intValue();

            if (actuales >= limite) {
                return "ÁREA LLENA: Ya hay " + actuales + " personas fuera. El límite es " + limite + ".";
            }
        }

        vacacionRepo.registrarSolicitudSP(
                empleado.getCoCia(), empleado.getCoTipMaestro(), empleado.getCoMaestro(),
                solicitud.getFecha_inicio(), solicitud.getFecha_fin(), solicitud.getDias()
        );

        return "OK";
    }

    @Transactional
    public void responderSolicitud(Integer id, String estado, String adminUser, String obs) {
        Vacacion v = vacacionRepo.findById(id).orElseThrow();

        if ("APROBADO".equals(estado)) {
            vacacionRepo.aprobarVacacionSP(id, adminUser);
        } else {
            vacacionRepo.rechazarVacacionSP(id, adminUser, obs);
        }

        // Notificación física
        Notificacion n = new Notificacion();
        n.setMaestro(v.getMaestro());
        n.setTitulo("Vacaciones " + estado);
        n.setMensaje("Tu solicitud ha sido " + estado);
        n.setLeido(false);
        notiRepo.save(n);

        // Notificación PUSH
        pushService.notifyUser(
                v.getMaestro().getCoCia(),
                v.getMaestro().getCoTipMaestro(),
                v.getMaestro().getCoMaestro(),
                "SOLICITUD_PROCESADA"
        );
    }

    public DashboardDTO obtenerResumenDashboard(String cia, String tip, String mae) {
        MaestroId id = new MaestroId(cia, tip, mae);
        Maestro p = maestroRepo.findById(id).orElseThrow();

        DashboardDTO dto = new DashboardDTO();
        dto.setNombreEmpleado(p.getNombre() + " " + p.getApellido());
        dto.setAreaNombre(p.getCoCentroCosto());

        List<Vacacion> lista = vacacionRepo.findByMaestroCoCiaAndMaestroCoTipMaestroAndMaestroCoMaestro(cia, tip, mae);
        double usados = lista.stream().filter(v -> "APROBADO".equals(v.getEstado())).mapToDouble(Vacacion::getDias).sum();

        dto.setDiasDisponibles((float)((p.getNu_dias_vacac() != null ? p.getNu_dias_vacac() : 0) - usados));
        dto.setBlackoutsArea(blackoutRepo.findByCoCiaAndCoCentroCosto(cia, p.getCoCentroCosto()));

        return dto;
    }

    public List<EmpleadoResumenDTO> getResumenSolicitudesGlobal() {
        return maestroRepo.findAll().stream().map(m -> {
            List<Vacacion> h = vacacionRepo.findByMaestroCoCiaAndMaestroCoTipMaestroAndMaestroCoMaestro(
                    m.getCoCia(), m.getCoTipMaestro(), m.getCoMaestro());

            double apr = h.stream().filter(v -> "APROBADO".equals(v.getEstado())).mapToDouble(Vacacion::getDias).sum();
            long pen = h.stream().filter(v -> "PENDIENTE".equals(v.getEstado())).count();
            float der = m.getNu_dias_vacac() != null ? m.getNu_dias_vacac() : 0f;

            return new EmpleadoResumenDTO(
                    m.getCoCia(), m.getCoTipMaestro(), m.getCoMaestro(),
                    m.getCoRuc(), m.getNombre() + " " + m.getApellido(),
                    m.getCoCentroCosto(), apr, (double)(der - apr), pen
            );
        }).collect(Collectors.toList());
    }

    public void eliminarSolicitud(Integer id) {
        Vacacion v = vacacionRepo.findById(id).orElseThrow();
        if ("PENDIENTE".equals(v.getEstado())) {
            vacacionRepo.delete(v);
            pushService.notifyAdmins("SOLICITUD_ELIMINADA");
        }
    }
}