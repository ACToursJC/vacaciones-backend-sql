package vacaciones_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vacaciones_backend.entity.SaldoVacacion;
import java.util.List;
import java.util.Optional;

@Repository
public interface SaldoVacacionRepository extends JpaRepository<SaldoVacacion, Integer> {

    List<SaldoVacacion> findByCoCiaAndCoTipMaestroAndCoMaestro(String cia, String tip, String mae);

    Optional<SaldoVacacion> findByCoCiaAndCoTipMaestroAndCoMaestroAndPeriodo(String cia, String tip, String mae, Integer periodo);
}