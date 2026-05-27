package vacaciones_backend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vacaciones_backend.entity.*;
import vacaciones_backend.repository.*;
import vacaciones_backend.dto.DashboardDTO;
import vacaciones_backend.dto.EmpleadoResumenDTO;

import java.time.LocalDate;
import java.time.LocalDateTime;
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

    /**
     * Solicitar vacación normal validando Blackouts y Solapamientos vía SP
     */
    @Transactional
    public String solicitarVacacion(Vacacion solicitud) {
        // Obtenemos los datos completos del maestro para tener el centro de costo
        MaestroId id = new MaestroId(
                solicitud.getMaestro().getCoCia(),
                solicitud.getMaestro().getCoTipMaestro(),
                solicitud.getMaestro().getCoMaestro()
        );
        Maestro empleado = maestroRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Empleado no encontrado"));

        String centro = empleado.getCoCentroCosto();

        // --- VALIDACIÓN 1: BLACKOUT (SP) ---
        List<Object[]> resultadoBlackout = blackoutRepo.validarBlackoutSP(
                empleado.getCoCia(), centro, solicitud.getFecha_inicio(), solicitud.getFecha_fin());

        if (!resultadoBlackout.isEmpty()) {
            return "BLOQUEO: La fecha seleccionada coincide con una restricción de área.";
        }

        // --- VALIDACIÓN 2: SOLAPAMIENTO (SP) ---
        List<Object[]> resultadoCruce = vacacionRepo.validarSolapamientoSP(
                empleado.getCoCia(), centro, solicitud.getFecha_inicio(), solicitud.getFecha_fin());

        if (!resultadoCruce.isEmpty()) {
            int actuales = ((Number) resultadoCruce.get(0)[0]).intValue();
            int limite = ((Number) resultadoCruce.get(0)[1]).intValue();

            if (actuales >= limite) {
                return "ÁREA LLENA: Ya hay " + actuales + " personas fuera. El límite es " + limite + ".";
            }
        }

        // Registro de solicitud normal
        vacacionRepo.registrarSolicitudSP(
                empleado.getCoCia(), empleado.getCoTipMaestro(), empleado.getCoMaestro(),
                solicitud.getFecha_inicio(), solicitud.getFecha_fin(), solicitud.getDias()
        );

        pushService.notifyAdmins("REFRESH");
        return "OK";
    }

    /**
     * Solicitar vacación por excepción (Máximo 3 al año)
     */
    @Transactional
    public String solicitarExcepcion(Vacacion solicitud, String motivo) {
        String cia = solicitud.getMaestro().getCoCia();
        String tip = solicitud.getMaestro().getCoTipMaestro();
        String mae = solicitud.getMaestro().getCoMaestro();

        // Validar límite de excepciones del año actual (SQL Server YEAR(GETDATE()))
        if (vacacionRepo.countExcepcionesDelAnio(cia, mae) >= 3) {
            return "LIMITE ALCANZADO: Solo se permiten 3 excepciones por año.";
        }

        // Llamada al SP de excepción
        vacacionRepo.registrarExcepcionSP(
                cia, tip, mae,
                solicitud.getFecha_inicio(), solicitud.getFecha_fin(),
                solicitud.getDias(), motivo
        );

        pushService.notifyAdmins("REFRESH");
        return "OK";
    }

    /**
     * Actualización manual de saldo siguiendo la regla de negocio:
     * Nuevo Total = Días Disponibles Deseados + Días ya aprobados
     */
    @Transactional
    public void actualizarSaldoManual(String cia, String tip, String mae, Float diasDisponiblesDeseados) {
        MaestroId id = new MaestroId(cia, tip, mae);
        Maestro empleado = maestroRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("No se encontró el maestro"));

        // 1. Calculamos los días que ya tiene aprobados en el sistema
        List<Vacacion> solicitudes = vacacionRepo.findByMaestroCoCiaAndMaestroCoTipMaestroAndMaestroCoMaestro(cia, tip, mae);
        double aprobados = solicitudes.stream()
                .filter(v -> "APROBADO".equals(v.getEstado()))
                .mapToDouble(v -> v.getDias() != null ? v.getDias() : 0.0)
                .sum();

        // 2. Ajustamos el saldo total (nu_dias_vacac)
        float nuevoSaldoTotal = diasDisponiblesDeseados + (float)aprobados;
        empleado.setNu_dias_vacac(nuevoSaldoTotal);
        maestroRepo.save(empleado);

        // 3. Generar notificación en tabla para el usuario
        Notificacion n = new Notificacion();
        n.setMaestro(empleado);
        n.setTitulo("Ajuste de Vacaciones");
        n.setMensaje("Se han actualizado tus días disponibles a: " + diasDisponiblesDeseados.intValue());
        n.setFecha(LocalDateTime.now());
        n.setLeido(false);
        notiRepo.save(n);

        // 4. Notificación en tiempo real (SSE)
        pushService.notifyUser(cia, tip, mae, "REFRESH");
    }

    @Transactional
    public void responderSolicitud(Integer id, String estado, String adminUser, String obs) {
        Vacacion v = vacacionRepo.findById(id).orElseThrow();

        if ("APROBADO".equals(estado)) {
            vacacionRepo.aprobarVacacionSP(id, adminUser);
        } else {
            vacacionRepo.rechazarVacacionSP(id, adminUser, obs);
        }

        // Notificación persistente
        Notificacion n = new Notificacion();
        n.setMaestro(v.getMaestro());
        n.setTitulo("Solicitud de Vacaciones");
        n.setMensaje("Tu solicitud ha sido " + estado + (obs != null && !obs.isEmpty() ? ". Obs: " + obs : ""));
        n.setLeido(false);
        notiRepo.save(n);

        // Notificación PUSH al usuario específico
        pushService.notifyUser(
                v.getMaestro().getCoCia(),
                v.getMaestro().getCoTipMaestro(),
                v.getMaestro().getCoMaestro(),
                "REFRESH"
        );

        // Notificación PUSH a los admins para actualizar sus listas
        pushService.notifyAdmins("REFRESH");
    }

    public DashboardDTO obtenerResumenDashboard(String cia, String tip, String mae) {
        MaestroId id = new MaestroId(cia, tip, mae);
        Maestro p = maestroRepo.findById(id).orElseThrow();

        DashboardDTO dto = new DashboardDTO();
        dto.setNombreEmpleado(p.getNombre() + " " + p.getApellido());
        dto.setAreaNombre(p.getCoCentroCosto());

        List<Vacacion> lista = vacacionRepo.findByMaestroCoCiaAndMaestroCoTipMaestroAndMaestroCoMaestro(cia, tip, mae);
        double usados = lista.stream()
                .filter(v -> "APROBADO".equals(v.getEstado()))
                .mapToDouble(v -> v.getDias() != null ? v.getDias() : 0.0)
                .sum();

        float totalDerecho = p.getNu_dias_vacac() != null ? p.getNu_dias_vacac() : 0f;
        dto.setDiasDisponibles(totalDerecho - (float)usados);

        dto.setBlackoutsArea(blackoutRepo.findByCoCiaAndCoCentroCosto(cia, p.getCoCentroCosto()));

        return dto;
    }

    public List<EmpleadoResumenDTO> getResumenSolicitudesGlobal() {
        return maestroRepo.findAll().stream().map(m -> {
            List<Vacacion> h = vacacionRepo.findByMaestroCoCiaAndMaestroCoTipMaestroAndMaestroCoMaestro(
                    m.getCoCia(), m.getCoTipMaestro(), m.getCoMaestro());

            double apr = h.stream().filter(v -> "APROBADO".equals(v.getEstado())).mapToDouble(v -> v.getDias() != null ? v.getDias() : 0.0).sum();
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
        // Solo permitir eliminar si está pendiente o en revisión (lógica de seguridad)
        if ("PENDIENTE".equals(v.getEstado()) || "REVISIÓN".equals(v.getEstado())) {
            vacacionRepo.delete(v);
            pushService.notifyAdmins("REFRESH");
        }
    }
}