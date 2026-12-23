package gr.hua.dit.petcare;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import gr.hua.dit.petcare.dto.AppointmentRequest;
import gr.hua.dit.petcare.dto.AppointmentResponse;
import gr.hua.dit.petcare.dto.VisitRequest;
import gr.hua.dit.petcare.exception.BadRequestException;
import gr.hua.dit.petcare.exception.ConflictException;
import gr.hua.dit.petcare.model.Appointment;
import gr.hua.dit.petcare.model.AppointmentStatus;
import gr.hua.dit.petcare.model.AppointmentType;
import gr.hua.dit.petcare.model.Pet;
import gr.hua.dit.petcare.model.Role;
import gr.hua.dit.petcare.model.User;
import gr.hua.dit.petcare.repository.AppointmentRepository;
import gr.hua.dit.petcare.repository.PetRepository;
import gr.hua.dit.petcare.repository.UserRepository;
import gr.hua.dit.petcare.repository.VisitRecordRepository;
import gr.hua.dit.petcare.service.AppointmentService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

// Έλεγχοι για τους κανόνες των ραντεβού και για τη συναλλαγή.
@SpringBootTest
class AppointmentServiceTests {

    @Autowired
    private AppointmentService appointmentService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PetRepository petRepository;
    @Autowired
    private AppointmentRepository appointmentRepository;
    @Autowired
    private VisitRecordRepository visitRecordRepository;

    private User owner;
    private User vet;
    private Pet pet;
    private LocalDateTime start;

    @BeforeEach
    void setUp() {
        visitRecordRepository.deleteAll();
        appointmentRepository.deleteAll();
        petRepository.deleteAll();
        userRepository.deleteAll();
        owner = userRepository.save(new User("Owner", "owner@test.gr", "x", Role.OWNER));
        vet = userRepository.save(new User("Vet", "vet@test.gr", "x", Role.VET));
        pet = petRepository.save(new Pet("Max", "Σκύλος", null, owner));
        start = LocalDate.now().plusDays(10).atTime(10, 0);
    }

    private AppointmentResponse book(AppointmentType type, LocalDateTime time) {
        return appointmentService.book(owner.getId(),
            new AppointmentRequest(pet.getId(), vet.getId(), type, time));
    }

    @Test
    void sameVetAndTimeIsRejected() {
        book(AppointmentType.CHECKUP, start);

        assertThatThrownBy(() -> book(AppointmentType.CHECKUP, start)).isInstanceOf(ConflictException.class);
        assertThat(appointmentRepository.count()).isEqualTo(1);
    }

    @Test
    void nextSlotIsAccepted() {
        book(AppointmentType.CHECKUP, start);
        book(AppointmentType.CHECKUP, start.plusMinutes(30));

        assertThat(appointmentRepository.count()).isEqualTo(2);
    }

    @Test
    void timeOutsideSlotsIsRejected() {
        assertThatThrownBy(() -> book(AppointmentType.CHECKUP, start.plusMinutes(10)))
            .isInstanceOf(BadRequestException.class);
    }

    @Test
    void cancelledTimeCanBeBookedAgain() {
        AppointmentResponse first = book(AppointmentType.CHECKUP, start);
        appointmentService.cancel(owner.getId(), first.id());

        AppointmentResponse second = book(AppointmentType.CHECKUP, start);

        assertThat(second.status()).isEqualTo(AppointmentStatus.REQUESTED);
    }

    @Test
    void vaccinationsNeed21DaysBetweenThem() {
        book(AppointmentType.VACCINATION, start);

        assertThatThrownBy(() -> book(AppointmentType.VACCINATION, start.plusDays(20)))
            .isInstanceOf(ConflictException.class);

        book(AppointmentType.VACCINATION, start.plusDays(21));
        assertThat(appointmentRepository.count()).isEqualTo(2);
    }

    // Εδώ παρακάμπτουμε το service, για να δούμε ότι και η ίδια η βάση απορρίπτει τη διπλή ώρα.
    @Test
    void databaseRejectsSameVetAndTime() {
        appointmentRepository.saveAndFlush(new Appointment(pet, vet, AppointmentType.CHECKUP, start));

        assertThatThrownBy(() -> appointmentRepository.saveAndFlush(
            new Appointment(pet, vet, AppointmentType.CHECKUP, start)))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    // Πέντε αιτήματα ξεκινούν μαζί για την ίδια ώρα και πρέπει να πετύχει μόνο ένα.
    // Το επαναλαμβάνουμε για 20 διαφορετικές ώρες, γιατί ο συγχρονισμός αλλάζει κάθε φορά.
    @Test
    void onlyOneOfManyConcurrentBookingsSucceeds() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(5);
        for (int round = 0; round < 20; round++) {
            LocalDateTime time = start.plusDays(round);
            CountDownLatch startSignal = new CountDownLatch(1);
            List<Future<Boolean>> results = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                results.add(executor.submit(() -> {
                    startSignal.await();
                    try {
                        book(AppointmentType.CHECKUP, time);
                        return true;
                    } catch (ConflictException e) {
                        return false;
                    }
                }));
            }
            startSignal.countDown();

            int successes = 0;
            for (Future<Boolean> result : results) {
                if (result.get()) {
                    successes++;
                }
            }
            assertThat(successes).isEqualTo(1);
        }
        executor.shutdown();
        assertThat(appointmentRepository.count()).isEqualTo(20);
    }

    // Η διάγνωση είναι υποχρεωτική στη βάση. Με null αποτυγχάνει η εγγραφή του ιστορικού
    // και πρέπει να αναιρεθεί και η αλλαγή του ραντεβού σε COMPLETED.
    @Test
    void completeRollsBackWhenHistoryFails() {
        Long id = book(AppointmentType.CHECKUP, start).id();
        appointmentService.confirm(vet.getId(), id);

        assertThatThrownBy(() -> appointmentService.complete(vet.getId(), id, new VisitRequest(null, null, null)))
            .isInstanceOf(Exception.class);

        assertThat(appointmentRepository.findById(id).orElseThrow().getStatus())
            .isEqualTo(AppointmentStatus.CONFIRMED);
        assertThat(visitRecordRepository.count()).isZero();
    }

    @Test
    void completeSavesHistory() {
        Long id = book(AppointmentType.CHECKUP, start).id();
        appointmentService.confirm(vet.getId(), id);

        appointmentService.complete(vet.getId(), id, new VisitRequest("Ωτίτιδα", "Σταγόνες", null));

        assertThat(appointmentRepository.findById(id).orElseThrow().getStatus())
            .isEqualTo(AppointmentStatus.COMPLETED);
        assertThat(visitRecordRepository.count()).isEqualTo(1);
    }
}
