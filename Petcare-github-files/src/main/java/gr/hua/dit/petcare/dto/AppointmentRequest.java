package gr.hua.dit.petcare.dto;

import gr.hua.dit.petcare.model.AppointmentType;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record AppointmentRequest(
    @NotNull Long petId,
    @NotNull Long vetId,
    @NotNull AppointmentType type,
    @NotNull @Future LocalDateTime startTime
) {
}
