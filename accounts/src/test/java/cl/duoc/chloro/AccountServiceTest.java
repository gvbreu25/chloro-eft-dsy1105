package cl.duoc.chloro;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:auth")
class AccountServiceTest {
  @Autowired AccountService accounts;
  @Autowired Accounts users;

  @Test
  void registrationProtectsCredentialsAndRejectsDuplicateEmail() {
    String password = UUID.randomUUID().toString();
    var session = accounts.create("ana@test.cl", "Ana", password, "OPERARIO");
    var stored = users.findById(session.email()).orElseThrow();
    assertNotEquals(password, stored.passwordHash);
    assertNotEquals(session.code(), stored.recoveryHash);
    assertThrows(ResponseStatusException.class,
        () -> accounts.create("ANA@test.cl", "Ana", password, "OPERARIO"));
    assertEquals("Ana", accounts.login("ANA@test.cl", password).name());
    assertThrows(ResponseStatusException.class, () -> accounts.login("ana@test.cl", password + "x"));
  }

  @Test
  void recoveryRotatesCodeAndInvalidatesPreviousSessions() {
    String password = UUID.randomUUID().toString();
    var old = accounts.create("prueba@test.cl", "Beto", password, "OPERARIO");
    var changed = accounts.recover(old.email(), password + "a", old.code());
    assertNotEquals(old.code(), changed.code());
    assertThrows(ResponseStatusException.class, () -> accounts.current(old.token()));
    assertThrows(ResponseStatusException.class,
        () -> accounts.recover(old.email(), password, old.code()));
    assertEquals("Usuario", accounts.rename(changed.token(), "Usuario").name());
    accounts.logout(changed.token());
    assertThrows(ResponseStatusException.class, () -> accounts.current(changed.token()));
  }
}
