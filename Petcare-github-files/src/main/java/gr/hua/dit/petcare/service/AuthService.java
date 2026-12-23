package gr.hua.dit.petcare.service;

import gr.hua.dit.petcare.dto.DtoMapper;
import gr.hua.dit.petcare.dto.LoginRequest;
import gr.hua.dit.petcare.dto.LoginResponse;
import gr.hua.dit.petcare.dto.RegisterRequest;
import gr.hua.dit.petcare.dto.UserResponse;
import gr.hua.dit.petcare.exception.ConflictException;
import gr.hua.dit.petcare.model.Role;
import gr.hua.dit.petcare.model.User;
import gr.hua.dit.petcare.repository.UserRepository;
import gr.hua.dit.petcare.security.JwtService;
import java.util.List;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final DtoMapper mapper;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, DtoMapper mapper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.mapper = mapper;
    }

    // Από το API γράφονται μόνο ιδιοκτήτες. Οι κτηνίατροι μπαίνουν από το DataSeeder.
    public UserResponse register(RegisterRequest request) {
        String email = request.email().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Υπάρχει ήδη λογαριασμός με αυτό το email");
        }
        String hash = passwordEncoder.encode(request.password());
        User user = userRepository.save(new User(request.fullName(), email, hash, Role.OWNER));
        return mapper.toResponse(user);
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email().toLowerCase()).orElse(null);
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Λάθος email ή κωδικός");
        }
        return new LoginResponse(jwtService.createToken(user));
    }

    public List<UserResponse> getVets() {
        return userRepository.findByRole(Role.VET).stream().map(mapper::toResponse).toList();
    }
}
