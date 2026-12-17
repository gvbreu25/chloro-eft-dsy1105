package cl.duoc.chloro;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:tests")
@AutoConfigureMockMvc
class MeasurementControllerTest {
  @Autowired MockMvc mvc;
  @MockitoBean Access access;

  @Test
  void listaMediciones() throws Exception {
    mvc.perform(get("/api/measurements").header("Authorization", "test"))
        .andExpect(status().isOk());
  }

  @Test
  void rechazaCloroNegativo() throws Exception {
    String body =
        """
        {"farm":"Granja Norte (demo)","shed":"Galpón A","point":"Entrada de agua","chlorine":-1,
        "measuredAt":"2025-12-03 10:30","requestId":"a","source":"Demo"}
        """;
    mvc.perform(
            post("/api/measurements")
                .header("Authorization", "test")
                .contentType("application/json")
                .content(body))
        .andExpect(status().isBadRequest());
  }

  @Test
  void puntoInexistente() throws Exception {
    mvc.perform(get("/api/measurements/999999999").header("Authorization", "test"))
        .andExpect(status().isNotFound());
  }
}
