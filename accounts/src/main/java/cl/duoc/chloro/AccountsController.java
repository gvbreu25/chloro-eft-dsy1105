package cl.duoc.chloro;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
class AccountsController {
    private final AccountService service;
    AccountsController(AccountService service) { this.service = service; }

    record Login(@NotBlank @Email @Size(max=120) String email,
                 @NotBlank @Size(min=8,max=100) String password) {}
    record Signup(@NotBlank @Email @Size(max=120) String email,
                  @NotBlank @Size(min=8,max=100) String password,
                  @NotBlank @Size(max=60) String name) {}
    record Reset(@NotBlank @Email @Size(max=120) String email,
                 @NotBlank @Size(min=8,max=100) String password,
                 @NotBlank @Size(max=80) String code) {}
    record Profile(@NotBlank @Size(max=60) String name) {}
    record Session(String email,String name,String role,String token,String code) {}

    @PostMapping("/register")
    Session register(@Valid @RequestBody Signup form) {
        return service.create(form.email(), form.name(), form.password(), "OPERARIO");
    }
    @PostMapping("/login")
    Session login(@Valid @RequestBody Login form) {
        return service.login(form.email(),form.password());
    }
    @PostMapping("/recover")
    Session reset(@Valid @RequestBody Reset form) {
        return service.recover(form.email(),form.password(),form.code());
    }
    @GetMapping("/me")
    Session me(@RequestHeader("Authorization") String token) { return service.current(token); }
    @PutMapping("/me")
    Session profile(@RequestHeader("Authorization") String token,@Valid @RequestBody Profile profile) {
        return service.rename(token,profile.name());
    }
    @DeleteMapping("/session")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@RequestHeader("Authorization") String token) { service.logout(token); }
}
