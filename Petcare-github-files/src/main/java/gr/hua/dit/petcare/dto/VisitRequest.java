package gr.hua.dit.petcare.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VisitRequest(
    @NotBlank @Size(max = 1000) String diagnosis,
    @Size(max = 1000) String treatment,
    @Size(max = 1000) String notes
) {
}
