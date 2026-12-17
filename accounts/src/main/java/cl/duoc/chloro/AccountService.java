package cl.duoc.chloro;

import java.security.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import cl.duoc.chloro.AccountsController.Session;

@Service
class AccountService {
    private final Accounts users;
    private record Ticket(String email, Instant expires) {}
    private final Map<String,Ticket> tokens = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    AccountService(Accounts users) { this.users = users; }

    @Bean ApplicationRunner demo() {
        return args -> {
            String password = System.getenv("CHLORO_DEMO");
            if (password == null || password.length()<8 || password.length()>100) return;
            for(String role : List.of("OPERARIO","SUPERVISOR","JEFATURA","ADMINISTRADOR")) {
                String email = role.toLowerCase(Locale.ROOT)+"@chloro.test";
                if(!users.existsById(email)) {
                    create(email,role,password,role);
                    tokens.clear();
                }
            }
        };
    }

    private String secret() {
        byte[] bytes = new byte[18];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    private String hash(String value,String salt) {
        try {
            var spec = new PBEKeySpec(value.toCharArray(), Base64.getUrlDecoder().decode(salt),210000,256);
            byte[] bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            spec.clearPassword();
            return salt+":"+Base64.getEncoder().encodeToString(bytes);
        } catch(GeneralSecurityException e) { throw new IllegalStateException(e); }
    }
    private void verify(String value,String stored) {
        var result = hash(value,stored.split(":")[0]);
        if(!MessageDigest.isEqual(result.getBytes(),stored.getBytes())) throw denied();
    }
    private ResponseStatusException denied() { return new ResponseStatusException(HttpStatus.UNAUTHORIZED); }
    private Account find(String email) {
        return users.findById(email.toLowerCase(Locale.ROOT)).orElseThrow(this::denied);
    }
    private Session issue(Account user,String code) {
        tokens.values().removeIf(t -> t.expires().isBefore(Instant.now()));
        String token = "Bearer "+secret();
        tokens.put(token,new Ticket(user.email,Instant.now().plusSeconds(28800)));
        return new Session(user.email,user.name,user.role,token,code);
    }
    synchronized Session create(String email,String name,String password,String role) {
        var user = new Account();
        user.email = email.toLowerCase(Locale.ROOT);
        if(users.existsById(user.email)) throw new ResponseStatusException(HttpStatus.CONFLICT);
        user.role = role;
        user.name = name.trim();
        return change(user,password);
    }
    private Session change(Account user,String password) {
        String code = secret();
        user.passwordHash = hash(password,secret());
        user.recoveryHash = hash(code,secret());
        users.save(user);
        tokens.values().removeIf(t -> t.email().equals(user.email));
        return issue(user,code);
    }
    synchronized Session recover(String email,String password,String code) {
        var user = find(email);
        verify(code,user.recoveryHash);
        return change(user,password);
    }
    synchronized Session login(String email,String password) {
        var user = find(email);
        verify(password,user.passwordHash);
        return issue(user,null);
    }
    Session current(String token) {
        Ticket ticket = tokens.get(token);
        if(ticket==null || ticket.expires().isBefore(Instant.now())) throw denied();
        Account user = find(ticket.email());
        return new Session(user.email,user.name,user.role,token,null);
    }
    synchronized Session rename(String token,String name) {
        Account user = find(current(token).email());
        user.name = name.trim();
        users.save(user);
        return current(token);
    }
    void logout(String token) { tokens.remove(token); }
}
