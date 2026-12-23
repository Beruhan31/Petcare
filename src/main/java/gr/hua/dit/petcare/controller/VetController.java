package gr.hua.dit.petcare.controller;

import gr.hua.dit.petcare.dto.UserResponse;
import gr.hua.dit.petcare.service.AuthService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/vets")
public class VetController {

    private final AuthService authService;

    public VetController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping
    public List<UserResponse> getVets() {
        return authService.getVets();
    }
}
