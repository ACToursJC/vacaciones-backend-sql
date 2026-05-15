package vacaciones_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vacaciones_backend.entity.Blackout;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface BlackoutRepository extends JpaRepository<Blackout, Integer> {

    List<Blackout> findByCoCiaAndCoCentroCosto(String cia, String centro);

    @Query(value = "EXEC SP_VALIDAR_BLACKOUT :cia, :centro, :inicio, :fin", nativeQuery = true)
    List<Object[]> validarBlackoutSP(
            @Param("cia") String cia,
            @Param("centro") String centro,
            @Param("inicio") LocalDate inicio,
            @Param("fin") LocalDate fin
    );
}