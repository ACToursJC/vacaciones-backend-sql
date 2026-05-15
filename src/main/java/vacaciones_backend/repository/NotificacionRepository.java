package vacaciones_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vacaciones_backend.entity.Notificacion;
import java.util.List;

@Repository
public interface NotificacionRepository extends JpaRepository<Notificacion, Integer> {
    List<Notificacion> findByMaestro_CoCiaAndMaestro_CoTipMaestroAndMaestro_CoMaestroAndLeidoFalse(
            String coCia, String coTipMaestro, String coMaestro
    );
}