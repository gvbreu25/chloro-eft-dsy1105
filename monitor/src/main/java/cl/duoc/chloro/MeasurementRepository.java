package cl.duoc.chloro;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasurementRepository extends JpaRepository<Measurement, Long> {
  java.util.Optional<Measurement> findByRequestId(String key);

  List<Measurement> findAllByOrderByMeasuredAtDesc();

  List<Measurement> findByFarmIgnoreCaseOrderByMeasuredAtDesc(String farm);
}
