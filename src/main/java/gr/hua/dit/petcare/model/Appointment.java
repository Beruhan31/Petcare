package gr.hua.dit.petcare.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "appointments",
    uniqueConstraints = @UniqueConstraint(name = "uk_vet_booked_start", columnNames = {"vet_id", "booked_start"})
)
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pet_id", nullable = false)
    private Pet pet;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vet_id", nullable = false)
    private User vet;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AppointmentType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AppointmentStatus status;

    @Column(nullable = false)
    private LocalDateTime startTime;

    // Η ώρα που είναι πιασμένη στον κτηνίατρο. Στην ακύρωση γίνεται null,
    // ώστε το unique constraint να αφήνει κάποιον άλλο να κλείσει την ίδια ώρα.
    @Column(name = "booked_start")
    private LocalDateTime bookedStart;

    // Αν δύο αιτήματα αλλάξουν μαζί το ίδιο ραντεβού, το δεύτερο απορρίπτεται.
    @Version
    private Long version;

    protected Appointment() {
    }

    public Appointment(Pet pet, User vet, AppointmentType type, LocalDateTime startTime) {
        this.pet = pet;
        this.vet = vet;
        this.type = type;
        this.startTime = startTime;
        this.bookedStart = startTime;
        this.status = AppointmentStatus.REQUESTED;
    }

    public void confirm() {
        this.status = AppointmentStatus.CONFIRMED;
    }

    public void cancel() {
        this.status = AppointmentStatus.CANCELLED;
        this.bookedStart = null;
    }

    public void complete() {
        this.status = AppointmentStatus.COMPLETED;
    }

    public Long getId() {
        return id;
    }

    public Pet getPet() {
        return pet;
    }

    public User getVet() {
        return vet;
    }

    public AppointmentType getType() {
        return type;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }
}
