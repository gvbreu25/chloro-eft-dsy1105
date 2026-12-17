package cl.duoc.chloro;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
class FollowUp {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  public long measurementId;

  @NotBlank
  @Size(min = 5, max = 500)
  @Column(length = 500)
  public String description;

  public String createdAt;
  public boolean resolved;

  @Column(unique = true)
  @NotBlank
  @Size(max = 64)
  public String requestId;
}

interface FollowUps extends JpaRepository<FollowUp, Long> {
  void deleteByMeasurementId(long id);

  boolean existsByMeasurementIdAndResolvedTrue(long id);

  java.util.Optional<FollowUp> findByRequestId(String key);
}
