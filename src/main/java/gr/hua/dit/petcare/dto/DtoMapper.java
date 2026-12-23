package gr.hua.dit.petcare.dto;

import gr.hua.dit.petcare.model.Appointment;
import gr.hua.dit.petcare.model.Pet;
import gr.hua.dit.petcare.model.User;
import gr.hua.dit.petcare.model.VisitRecord;
import org.springframework.stereotype.Component;

// Μετατρέπει τα entities σε DTOs, ώστε το API να μην επιστρέφει ποτέ entity.
@Component
public class DtoMapper {

    public UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getFullName());
    }

    public PetResponse toResponse(Pet pet) {
        return new PetResponse(pet.getId(), pet.getName(), pet.getSpecies(), pet.getBirthDate());
    }

    public AppointmentResponse toResponse(Appointment a) {
        return new AppointmentResponse(
            a.getId(),
            a.getPet().getId(),
            a.getPet().getName(),
            a.getVet().getId(),
            a.getVet().getFullName(),
            a.getType(),
            a.getStatus(),
            a.getStartTime()
        );
    }

    public VisitResponse toResponse(VisitRecord v) {
        Appointment a = v.getAppointment();
        return new VisitResponse(
            v.getId(),
            a.getId(),
            a.getType(),
            a.getStartTime(),
            a.getVet().getFullName(),
            v.getDiagnosis(),
            v.getTreatment(),
            v.getNotes()
        );
    }
}
