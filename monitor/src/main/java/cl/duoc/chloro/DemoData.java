package cl.duoc.chloro;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class DemoData implements ApplicationRunner {
  private final MeasurementRepository repo;
  private final RangeRepository ranges;
  private final DemoPointController points;

  DemoData(MeasurementRepository repo, RangeRepository ranges, DemoPointController points) {
    this.repo = repo;
    this.ranges = ranges;
    this.points = points;
  }

  // La fila de configuración distingue una instalación nueva de un historial vacío.
  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (ranges.existsById(1)) return;
    var limits = ranges.save(new Limits());
    if (repo.count() > 0) return;
    double[] levels = {0.52, 0.22, 1.36};
    var time = LocalDateTime.now(ZoneId.of("America/Santiago"));
    int i = 0;
    for (var point : points.all()) {
      var row = new Measurement();
      row.farm = point.farm();
      row.shed = point.shed();
      row.point = point.name();
      row.chlorine = levels[i];
      row.source = "Simulación";
      row.requestId = "demo-" + i;
      row.measuredAt =
          time.minusMinutes(6 + 14L * i).format(DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm"));
      limits.classify(row);
      repo.save(row);
      i++;
    }
  }
}
