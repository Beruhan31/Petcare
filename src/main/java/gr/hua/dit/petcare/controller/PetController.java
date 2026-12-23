package gr.hua.dit.petcare.controller;

import gr.hua.dit.petcare.dto.PetRequest;
import gr.hua.dit.petcare.dto.PetResponse;
import gr.hua.dit.petcare.dto.VisitResponse;
import gr.hua.dit.petcare.service.PetService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/pets")
public class PetController {

    private final PetService petService;

    public PetController(PetService petService) {
        this.petService = petService;
    }

    @PostMapping
    @PreAuthorize("hasRole('OWNER')")
    @ResponseStatus(HttpStatus.CREATED)
    public PetResponse create(Authentication auth, @Valid @RequestBody PetRequest request) {
        return petService.create(userId(auth), request);
    }

    @GetMapping
    @PreAuthorize("hasRole('OWNER')")
    public List<PetResponse> getMyPets(Authentication auth) {
        return petService.getMyPets(userId(auth));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('OWNER')")
    public PetResponse getMyPet(Authentication auth, @PathVariable Long id) {
        return petService.getMyPet(userId(auth), id);
    }

    @GetMapping("/{id}/history")
    public List<VisitResponse> getHistory(Authentication auth, @PathVariable Long id) {
        return petService.getHistory(userId(auth), id);
    }

    // Το όνομα του συνδεδεμένου χρήστη είναι το id που βάλαμε στο JWT.
    private Long userId(Authentication auth) {
        return Long.valueOf(auth.getName());
    }
}
