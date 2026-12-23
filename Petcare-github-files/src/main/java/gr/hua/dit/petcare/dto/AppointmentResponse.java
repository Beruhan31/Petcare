package gr.hua.dit.petcare.dto;

import gr.hua.dit.petcare.model.AppointmentStatus;
import gr.hua.dit.petcare.model.AppointmentType;
import java.time.LocalDateTime;

public record AppointmentResponse(
    Long id,
    Long petId,
    String petName,
    Long vetId,
    String vetName,
    AppointmentType type,
    AppointmentStatus status,
    LocalDateTime startTime
) {
}
