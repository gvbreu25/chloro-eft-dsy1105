package cl.duoc.chloro;

import jakarta.persistence.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Entity
class Limits {
  @Id public int id = 1;
  public double criticalLow = 0.1;
  public double normalLow = 0.3;
  public double normalHigh = 0.8;
  public double criticalHigh = 1.2;

  void validate() {
    if (!Double.isFinite(criticalHigh)
        || !(0 <= criticalLow
            && criticalLow < normalLow
            && normalLow < normalHigh
            && normalHigh < criticalHigh))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
  }

  void classify(Measurement m) {
    double x = m.chlorine;
    if (!Double.isFinite(x)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    m.status =
        x < criticalLow || x > criticalHigh
            ? "CRÍTICO"
            : (x < normalLow || x > normalHigh ? "ADVERTENCIA" : "NORMAL");
    m.limits = criticalLow + " / " + normalLow + " / " + normalHigh + " / " + criticalHigh;
  }
}

interface RangeRepository extends JpaRepository<Limits, Integer> {}
