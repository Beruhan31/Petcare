package gr.hua.dit.petcare.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record PetRequest(
    @NotBlank @Size(max = 100) String name,
    @NotBlank @Size(max = 50) String species,
    @PastOrPresent LocalDate birthDate
) {
}
