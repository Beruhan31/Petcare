package gr.hua.dit.petcare.dto;

import gr.hua.dit.petcare.model.AppointmentType;
import java.time.LocalDateTime;

public record VisitResponse(
    Long id,
    Long appointmentId,
    AppointmentType type,
    LocalDateTime visitTime,
    String vetName,
    String diagnosis,
    String treatment,
    String notes
) {
}
