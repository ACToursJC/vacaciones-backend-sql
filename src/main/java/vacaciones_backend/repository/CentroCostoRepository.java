package vacaciones_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vacaciones_backend.entity.CentroCosto;
import vacaciones_backend.entity.CentroCostoId;

@Repository
public interface CentroCostoRepository extends JpaRepository<CentroCosto, CentroCostoId> {
}