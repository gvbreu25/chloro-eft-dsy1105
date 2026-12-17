package cl.duoc.chloro;

import jakarta.persistence.*;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
class Account {
    @Id String email;
    String name;
    String role;
    String passwordHash;
    String recoveryHash;
}

interface Accounts extends JpaRepository<Account,String> {}
