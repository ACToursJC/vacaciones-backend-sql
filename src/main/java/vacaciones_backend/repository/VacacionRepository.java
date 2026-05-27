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

    List<Vacacion> findByMaestroCoCiaAndMaestroCoTipMaestroAndMaestroCoMaestro(String coCia, String coTipMaestro, String coMaestro);

    // CAMBIO: Consulta nativa para SQL Server
    @Query(value = "SELECT COUNT(*) FROM VAC_SOLICITUDES " +
            "WHERE co_cia = :cia AND co_maestro = :mae " +
            "AND fg_excepcion = 1 " +
            "AND YEAR(fecha_inicio) = YEAR(GETDATE())",
            nativeQuery = true)
    long countExcepcionesDelAnio(@Param("cia") String cia, @Param("mae") String mae);

    @Modifying
    @Transactional
    @Query(value = "EXEC SP_CREAR_SOLICITUD_EXCEPCION :cia, :tip, :mae, :inicio, :fin, :dias, :obs", nativeQuery = true)
    void registrarExcepcionSP(@Param("cia") String cia, @Param("tip") String tip, @Param("mae") String mae,
                              @Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin,
                              @Param("dias") Integer dias, @Param("obs") String obs);

    // Mantén el resto de métodos igual...
    @Query(value = "EXEC SP_VALIDAR_SOLAPAMIENTO :cia, :centro, :inicio, :fin", nativeQuery = true)
    List<Object[]> validarSolapamientoSP(@Param("cia") String cia, @Param("centro") String centro, @Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);

    @Modifying
    @Transactional
    @Query(value = "EXEC SP_CREAR_SOLICITUD_VACACIONES :cia, :tip, :mae, :inicio, :fin, :dias", nativeQuery = true)
    void registrarSolicitudSP(@Param("cia") String coCia, @Param("tip") String coTipMaestro, @Param("mae") String coMaestro, @Param("inicio") LocalDate fechaInicio, @Param("fin") LocalDate fechaFin, @Param("dias") Integer dias);

    @Modifying
    @Transactional
    @Query(value = "EXEC SP_APROBAR_VACACIONES :id, :admin", nativeQuery = true)
    void aprobarVacacionSP(@Param("id") Integer idVacacion, @Param("admin") String aprobadoPor);

    @Modifying
    @Transactional
    @Query(value = "EXEC SP_RECHAZAR_VACACIONES :id, :admin, :obs", nativeQuery = true)
    void rechazarVacacionSP(@Param("id") Integer idVacacion, @Param("admin") String aprobadoPor, @Param("obs") String observacion);
}