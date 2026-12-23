package gr.hua.dit.petcare.service;

import gr.hua.dit.petcare.dto.AppointmentRequest;
import gr.hua.dit.petcare.dto.AppointmentResponse;
import gr.hua.dit.petcare.dto.DtoMapper;
import gr.hua.dit.petcare.dto.VisitRequest;
import gr.hua.dit.petcare.dto.VisitResponse;
import gr.hua.dit.petcare.exception.BadRequestException;
import gr.hua.dit.petcare.exception.ConflictException;
import gr.hua.dit.petcare.exception.NotFoundException;
import gr.hua.dit.petcare.model.Appointment;
import gr.hua.dit.petcare.model.AppointmentStatus;
import gr.hua.dit.petcare.model.AppointmentType;
import gr.hua.dit.petcare.model.Pet;
import gr.hua.dit.petcare.model.Role;
import gr.hua.dit.petcare.model.User;
import gr.hua.dit.petcare.model.VisitRecord;
import gr.hua.dit.petcare.repository.AppointmentRepository;
import gr.hua.dit.petcare.repository.PetRepository;
import gr.hua.dit.petcare.repository.UserRepository;
import gr.hua.dit.petcare.repository.VisitRecordRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AppointmentService {

    // Κάθε ραντεβού κρατάει 30 λεπτά και ξεκινάει στις :00 ή στις :30.
    private static final int SLOT_MINUTES = 30;

    // Ελάχιστες μέρες ανάμεσα σε δύο εμβολιασμούς του ίδιου κατοικιδίου.
    private static final int DAYS_BETWEEN_VACCINATIONS = 21;

    private final AppointmentRepository appointmentRepository;
    private final PetRepository petRepository;
    private final UserRepository userRepository;
    private final VisitRecordRepository visitRecordRepository;
    private final DtoMapper mapper;

    public AppointmentService(AppointmentRepository appointmentRepository, PetRepository petRepository,
                              UserRepository userRepository, VisitRecordRepository visitRecordRepository,
                              DtoMapper mapper) {
        this.appointmentRepository = appointmentRepository;
        this.petRepository = petRepository;
        this.userRepository = userRepository;
        this.visitRecordRepository = visitRecordRepository;
        this.mapper = mapper;
    }

    public AppointmentResponse book(Long ownerId, AppointmentRequest request) {
        Pet pet = petRepository.findByIdAndOwnerId(request.petId(), ownerId)
            .orElseThrow(() -> new NotFoundException("Το κατοικίδιο δεν βρέθηκε"));
        User vet = userRepository.findByIdAndRole(request.vetId(), Role.VET)
            .orElseThrow(() -> new NotFoundException("Ο κτηνίατρος δεν βρέθηκε"));

        LocalDateTime start = request.startTime();
        if (start.getMinute() % SLOT_MINUTES != 0 || start.getSecond() != 0 || start.getNano() != 0) {
            throw new BadRequestException("Το ραντεβού πρέπει να ξεκινάει στις :00 ή στις :30");
        }
        if (appointmentRepository.existsByVetIdAndBookedStart(vet.getId(), start)) {
            throw new ConflictException("Η ώρα είναι ήδη κλεισμένη");
        }
        if (request.type() == AppointmentType.VACCINATION) {
            checkVaccinationInterval(pet.getId(), start);
        }

        try {
            Appointment saved = appointmentRepository.saveAndFlush(
                new Appointment(pet, vet, request.type(), start));
            return mapper.toResponse(saved);
        } catch (DataIntegrityViolationException e) {
            // Κάποιος άλλος πρόλαβε την ίδια ώρα και μας σταμάτησε το unique constraint της βάσης.
            throw new ConflictException("Η ώρα είναι ήδη κλεισμένη");
        }
    }

    private void checkVaccinationInterval(Long petId, LocalDateTime start) {
        LocalDateTime from = start.minusDays(DAYS_BETWEEN_VACCINATIONS);
        LocalDateTime to = start.plusDays(DAYS_BETWEEN_VACCINATIONS);
        if (appointmentRepository.hasVaccinationBetween(petId, from, to)) {
            throw new ConflictException("Ανάμεσα σε δύο εμβολιασμούς πρέπει να περάσουν τουλάχιστον "
                + DAYS_BETWEEN_VACCINATIONS + " μέρες");
        }
    }

    // Ο ιδιοκτήτης βλέπει τα δικά του ραντεβού και ο κτηνίατρος αυτά που έχει ο ίδιος.
    public List<AppointmentResponse> getMine(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("Ο χρήστης δεν βρέθηκε"));
        List<Appointment> appointments;
        if (user.getRole() == Role.VET) {
            appointments = appointmentRepository.findByVetIdOrderByStartTime(userId);
        } else {
            appointments = appointmentRepository.findByPetOwnerIdOrderByStartTime(userId);
        }
        return appointments.stream().map(mapper::toResponse).toList();
    }

    public AppointmentResponse confirm(Long vetId, Long appointmentId) {
        Appointment appointment = findForVet(vetId, appointmentId);
        if (appointment.getStatus() != AppointmentStatus.REQUESTED) {
            throw new ConflictException("Μόνο ένα νέο αίτημα μπορεί να επιβεβαιωθεί");
        }
        appointment.confirm();
        return mapper.toResponse(appointment);
    }

    // Ακύρωση μπορεί να κάνει ο ιδιοκτήτης του κατοικιδίου ή ο κτηνίατρος του ραντεβού.
    public AppointmentResponse cancel(Long userId, Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
            .filter(a -> a.getVet().getId().equals(userId) || a.getPet().getOwner().getId().equals(userId))
            .orElseThrow(() -> new NotFoundException("Το ραντεβού δεν βρέθηκε"));
        if (appointment.getStatus() == AppointmentStatus.CANCELLED
            || appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw new ConflictException("Το ραντεβού έχει ήδη ακυρωθεί ή ολοκληρωθεί");
        }
        appointment.cancel();
        return mapper.toResponse(appointment);
    }

    // Δύο αλλαγές στην ίδια συναλλαγή: το ραντεβού γίνεται COMPLETED και γράφεται το ιστορικό.
    // Αν αποτύχει η μία, αναιρείται και η άλλη (rollback).
    public VisitResponse complete(Long vetId, Long appointmentId, VisitRequest request) {
        Appointment appointment = findForVet(vetId, appointmentId);
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new ConflictException("Μόνο ένα επιβεβαιωμένο ραντεβού μπορεί να ολοκληρωθεί");
        }
        appointment.complete();
        appointmentRepository.saveAndFlush(appointment);

        VisitRecord record = new VisitRecord(appointment, request.diagnosis(), request.treatment(), request.notes());
        return mapper.toResponse(visitRecordRepository.save(record));
    }

    private Appointment findForVet(Long vetId, Long appointmentId) {
        return appointmentRepository.findById(appointmentId)
            .filter(a -> a.getVet().getId().equals(vetId))
            .orElseThrow(() -> new NotFoundException("Το ραντεβού δεν βρέθηκε"));
    }
}
