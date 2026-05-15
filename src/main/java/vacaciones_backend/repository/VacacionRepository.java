package vacaciones_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import vacaciones_backend.entity.Vacacion;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface VacacionRepository extends JpaRepository<Vacacion, Integer> {

    // Consultas de lectura (camelCase)
    List<Vacacion> findByMaestroCoCiaAndMaestroCoTipMaestroAndMaestroCoMaestro(String coCia, String coTipMaestro, String coMaestro);

    List<Vacacion> findByMaestroCoCentroCosto(String coCentroCosto);

    // Validación de solapamiento mediante SP
    @Query(value = "EXEC SP_VALIDAR_SOLAPAMIENTO :cia, :centro, :inicio, :fin", nativeQuery = true)
    List<Object[]> validarSolapamientoSP(
            @Param("cia") String cia,
            @Param("centro") String centro,
            @Param("inicio") LocalDate inicio,
            @Param("fin") LocalDate fin
    );

    // Ejecutar SP para CREAR SOLICITUD
    @Modifying
    @Transactional
    @Query(value = "EXEC SP_CREAR_SOLICITUD_VACACIONES :cia, :tip, :mae, :inicio, :fin, :dias", nativeQuery = true)
    void registrarSolicitudSP(
            @Param("cia") String coCia,
            @Param("tip") String coTipMaestro,
            @Param("mae") String coMaestro,
            @Param("inicio") LocalDate fechaInicio,
            @Param("fin") LocalDate fechaFin,
            @Param("dias") Integer dias
    );

    // Ejecutar SP para APROBAR
    @Modifying
    @Transactional
    @Query(value = "EXEC SP_APROBAR_VACACIONES :id, :admin", nativeQuery = true)
    void aprobarVacacionSP(
            @Param("id") Integer idVacacion,
            @Param("admin") String aprobadoPor
    );

    // Ejecutar SP para RECHAZAR
    @Modifying
    @Transactional
    @Query(value = "EXEC SP_RECHAZAR_VACACIONES :id, :admin, :obs", nativeQuery = true)
    void rechazarVacacionSP(
            @Param("id") Integer idVacacion,
            @Param("admin") String aprobadoPor,
            @Param("obs") String observacion
    );
}