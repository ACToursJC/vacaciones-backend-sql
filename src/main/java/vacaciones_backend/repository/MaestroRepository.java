package vacaciones_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vacaciones_backend.entity.Maestro;
import vacaciones_backend.entity.MaestroId;
import java.util.Optional;

@Repository
public interface MaestroRepository extends JpaRepository<Maestro, MaestroId> {
    // Para las búsquedas dinámicas en el componente Personal
    Optional<Maestro> findByCoRuc(String coRuc);
}