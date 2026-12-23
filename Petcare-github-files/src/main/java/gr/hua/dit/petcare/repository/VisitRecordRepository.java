package gr.hua.dit.petcare.repository;

import gr.hua.dit.petcare.model.VisitRecord;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VisitRecordRepository extends JpaRepository<VisitRecord, Long> {

    List<VisitRecord> findByAppointmentPetIdOrderByAppointmentStartTimeDesc(Long petId);
}
