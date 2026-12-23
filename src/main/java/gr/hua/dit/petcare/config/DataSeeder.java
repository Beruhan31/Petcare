package gr.hua.dit.petcare.config;

import gr.hua.dit.petcare.model.Role;
import gr.hua.dit.petcare.model.User;
import gr.hua.dit.petcare.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Βάζει δύο κτηνιάτρους στη βάση την πρώτη φορά που ξεκινάει η εφαρμογή.
@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String vetPassword;

    public DataSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder,
                      @Value("${app.seed.vet-password}") String vetPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.vetPassword = vetPassword;
    }

    @Override
    public void run(String... args) {
        addVet("Μαρία Παπαδοπούλου", "vet1@petcare.example");
        addVet("Νίκος Γεωργίου", "vet2@petcare.example");
    }

    private void addVet(String name, String email) {
        if (!userRepository.existsByEmail(email)) {
            userRepository.save(new User(name, email, passwordEncoder.encode(vetPassword), Role.VET));
        }
    }
}
