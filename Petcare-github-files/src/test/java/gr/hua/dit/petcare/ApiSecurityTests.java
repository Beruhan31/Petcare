package gr.hua.dit.petcare;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import gr.hua.dit.petcare.model.Pet;
import gr.hua.dit.petcare.model.Role;
import gr.hua.dit.petcare.model.User;
import gr.hua.dit.petcare.repository.AppointmentRepository;
import gr.hua.dit.petcare.repository.PetRepository;
import gr.hua.dit.petcare.repository.UserRepository;
import gr.hua.dit.petcare.repository.VisitRecordRepository;
import gr.hua.dit.petcare.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

// Έλεγχοι για login, ρόλους και πρόσβαση μόνο στα δικά μας δεδομένα.
@SpringBootTest
@AutoConfigureMockMvc
class ApiSecurityTests {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PetRepository petRepository;
    @Autowired
    private AppointmentRepository appointmentRepository;
    @Autowired
    private VisitRecordRepository visitRecordRepository;

    private String ownerToken;
    private String otherOwnerToken;
    private String vetToken;
    private Pet pet;

    @BeforeEach
    void setUp() {
        visitRecordRepository.deleteAll();
        appointmentRepository.deleteAll();
        petRepository.deleteAll();
        userRepository.deleteAll();
        User owner = userRepository.save(new User("Owner", "owner@test.gr", "x", Role.OWNER));
        User other = userRepository.save(new User("Other", "other@test.gr", "x", Role.OWNER));
        User vet = userRepository.save(new User("Vet", "vet@test.gr", "x", Role.VET));
        pet = petRepository.save(new Pet("Max", "Σκύλος", null, owner));
        ownerToken = "Bearer " + jwtService.createToken(owner);
        otherOwnerToken = "Bearer " + jwtService.createToken(other);
        vetToken = "Bearer " + jwtService.createToken(vet);
    }

    @Test
    void withoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/pets"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void ownerSeesOwnPet() throws Exception {
        mockMvc.perform(get("/api/v1/pets/" + pet.getId()).header("Authorization", ownerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Max"));
    }

    @Test
    void otherOwnerGets404ForPetAndHistory() throws Exception {
        mockMvc.perform(get("/api/v1/pets/" + pet.getId()).header("Authorization", otherOwnerToken))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.name").doesNotExist());
        mockMvc.perform(get("/api/v1/pets/" + pet.getId() + "/history").header("Authorization", otherOwnerToken))
            .andExpect(status().isNotFound());
    }

    @Test
    void vetCannotCreatePet() throws Exception {
        mockMvc.perform(post("/api/v1/pets").header("Authorization", vetToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Rex\",\"species\":\"Σκύλος\"}"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void petWithoutNameReturns400() throws Exception {
        mockMvc.perform(post("/api/v1/pets").header("Authorization", ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\",\"species\":\"Σκύλος\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void registerAndLogin() throws Exception {
        String user = "{\"fullName\":\"Άννα\",\"email\":\"anna@test.gr\",\"password\":\"test-password\"}";
        mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(user))
            .andExpect(status().isCreated());
        // Δεύτερη εγγραφή με το ίδιο email
        mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(user))
            .andExpect(status().isConflict());
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"anna@test.gr\",\"password\":\"test-password\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty());
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"anna@test.gr\",\"password\":\"wrong-password\"}"))
            .andExpect(status().isUnauthorized());
    }
}
