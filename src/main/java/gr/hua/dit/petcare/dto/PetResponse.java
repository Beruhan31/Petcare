package gr.hua.dit.petcare.dto;

import java.time.LocalDate;

public record PetResponse(Long id, String name, String species, LocalDate birthDate) {
}
