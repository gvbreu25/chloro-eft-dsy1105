package cl.duoc.chloro;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface MeasurementRepository extends JpaRepository<Measurement, Long> {
 java.util.Optional<Measurement> findByRequestId(String key);
 List<Measurement> findAllByOrderByMeasuredAtDesc();
 List<Measurement> findByFarmIgnoreCaseOrderByMeasuredAtDesc(String farm);
}

