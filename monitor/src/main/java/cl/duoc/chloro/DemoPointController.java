package cl.duoc.chloro;

import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/points")
public class DemoPointController {
  record MonitoringPoint(String farm, String shed, String name) {}

  @GetMapping
  public List<MonitoringPoint> all() {
    return List.of(
        new MonitoringPoint("Granja Norte (demo)", "Galpón A", "Entrada de agua"),
        new MonitoringPoint("Granja Norte (demo)", "Galpón B", "Bebederos"),
        new MonitoringPoint("Granja Sur (demo)", "Galpón 1", "Estanque"));
  }
}
