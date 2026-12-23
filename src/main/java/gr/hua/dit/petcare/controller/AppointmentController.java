package gr.hua.dit.petcare.controller;

import gr.hua.dit.petcare.dto.AppointmentRequest;
import gr.hua.dit.petcare.dto.AppointmentResponse;
import gr.hua.dit.petcare.dto.VisitRequest;
import gr.hua.dit.petcare.dto.VisitResponse;
import gr.hua.dit.petcare.service.AppointmentService;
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
@RequestMapping("/api/v1/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    @PreAuthorize("hasRole('OWNER')")
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentResponse book(Authentication auth, @Valid @RequestBody AppointmentRequest request) {
        return appointmentService.book(userId(auth), request);
    }

    @GetMapping
    public List<AppointmentResponse> getMine(Authentication auth) {
        return appointmentService.getMine(userId(auth));
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasRole('VET')")
    public AppointmentResponse confirm(Authentication auth, @PathVariable Long id) {
        return appointmentService.confirm(userId(auth), id);
    }

    @PostMapping("/{id}/cancel")
    public AppointmentResponse cancel(Authentication auth, @PathVariable Long id) {
        return appointmentService.cancel(userId(auth), id);
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasRole('VET')")
    public VisitResponse complete(Authentication auth, @PathVariable Long id,
                                  @Valid @RequestBody VisitRequest request) {
        return appointmentService.complete(userId(auth), id, request);
    }

    private Long userId(Authentication auth) {
        return Long.valueOf(auth.getName());
    }
}
