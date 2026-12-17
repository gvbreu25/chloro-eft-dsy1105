package cl.duoc.chloro;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.Set;

@Service
class Access {
    private final RestClient auth = RestClient.create("http://127.0.0.1:8081/api");
    record Identity(String role) {}

    void require(String token,String... roles) {
        if(token==null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        try {
            var identity = auth.get().uri("/me").header("Authorization",token)
                .retrieve().body(Identity.class);
            if(identity==null || !(identity.role().equals("ADMINISTRADOR") ||
                Set.of(roles).contains(identity.role()))) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        } catch(HttpClientErrorException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        } catch(RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
    }
    void read(String token) { require(token,"OPERARIO","SUPERVISOR","JEFATURA"); }
}
