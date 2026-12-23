package gr.hua.dit.petcare.repository;

import gr.hua.dit.petcare.model.Appointment;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByPetOwnerIdOrderByStartTime(Long ownerId);

    List<Appointment> findByVetIdOrderByStartTime(Long vetId);

    boolean existsByVetIdAndBookedStart(Long vetId, LocalDateTime bookedStart);

    boolean existsByPetIdAndVetId(Long petId, Long vetId);

    // Υπάρχει άλλος (μη ακυρωμένος) εμβολιασμός του κατοικιδίου ανάμεσα στις δύο ημερομηνίες;
    @Query("""
        select count(a) > 0 from Appointment a
        where a.pet.id = :petId
          and a.type = gr.hua.dit.petcare.model.AppointmentType.VACCINATION
          and a.status <> gr.hua.dit.petcare.model.AppointmentStatus.CANCELLED
          and a.startTime > :from and a.startTime < :to
        """)
    boolean hasVaccinationBetween(Long petId, LocalDateTime from, LocalDateTime to);
}
