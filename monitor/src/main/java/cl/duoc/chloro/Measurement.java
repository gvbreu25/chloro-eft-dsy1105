package cl.duoc.chloro;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "measurements")
public class Measurement {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @NotBlank public String farm;
  @NotBlank public String shed;
  @NotBlank public String point;

  @NotNull
  @DecimalMin("0.0")
  public Double chlorine;

  @NotBlank public String measuredAt;
  public String status;
  public String limits;

  @Column(unique = true)
  @NotBlank
  @Size(max = 64)
  public String requestId;

  @NotBlank
  @Size(max = 50)
  public String source;
}
