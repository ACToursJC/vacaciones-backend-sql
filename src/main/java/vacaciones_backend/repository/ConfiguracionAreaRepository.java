package vacaciones_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vacaciones_backend.entity.ConfiguracionArea;
import java.util.Optional;

@Repository
public interface ConfiguracionAreaRepository extends JpaRepository<ConfiguracionArea, Integer> {

    Optional<ConfiguracionArea> findByCoCiaAndCoCentroCosto(String coCia, String coCentroCosto);
}