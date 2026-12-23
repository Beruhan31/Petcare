package gr.hua.dit.petcare.service;

import gr.hua.dit.petcare.dto.DtoMapper;
import gr.hua.dit.petcare.dto.PetRequest;
import gr.hua.dit.petcare.dto.PetResponse;
import gr.hua.dit.petcare.dto.VisitResponse;
import gr.hua.dit.petcare.exception.NotFoundException;
import gr.hua.dit.petcare.model.Pet;
import gr.hua.dit.petcare.model.User;
import gr.hua.dit.petcare.repository.AppointmentRepository;
import gr.hua.dit.petcare.repository.PetRepository;
import gr.hua.dit.petcare.repository.UserRepository;
import gr.hua.dit.petcare.repository.VisitRecordRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PetService {

    private final PetRepository petRepository;
    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;
    private final VisitRecordRepository visitRecordRepository;
    private final DtoMapper mapper;

    public PetService(PetRepository petRepository, UserRepository userRepository,
                      AppointmentRepository appointmentRepository,
                      VisitRecordRepository visitRecordRepository, DtoMapper mapper) {
        this.petRepository = petRepository;
        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
        this.visitRecordRepository = visitRecordRepository;
        this.mapper = mapper;
    }

    public PetResponse create(Long ownerId, PetRequest request) {
        User owner = userRepository.findById(ownerId)
            .orElseThrow(() -> new NotFoundException("Ο χρήστης δεν βρέθηκε"));
        Pet pet = new Pet(request.name(), request.species(), request.birthDate(), owner);
        return mapper.toResponse(petRepository.save(pet));
    }

    public List<PetResponse> getMyPets(Long ownerId) {
        return petRepository.findByOwnerId(ownerId).stream().map(mapper::toResponse).toList();
    }

    public PetResponse getMyPet(Long ownerId, Long petId) {
        Pet pet = petRepository.findByIdAndOwnerId(petId, ownerId)
            .orElseThrow(() -> new NotFoundException("Το κατοικίδιο δεν βρέθηκε"));
        return mapper.toResponse(pet);
    }

    // Το ιστορικό το βλέπει ο ιδιοκτήτης του κατοικιδίου
    // και ο κτηνίατρος που έχει ή είχε ραντεβού μαζί του.
    public List<VisitResponse> getHistory(Long userId, Long petId) {
        boolean isOwner = petRepository.findByIdAndOwnerId(petId, userId).isPresent();
        boolean isVetOfPet = appointmentRepository.existsByPetIdAndVetId(petId, userId);
        if (!isOwner && !isVetOfPet) {
            throw new NotFoundException("Το κατοικίδιο δεν βρέθηκε");
        }
        return visitRecordRepository.findByAppointmentPetIdOrderByAppointmentStartTimeDesc(petId)
            .stream().map(mapper::toResponse).toList();
    }
}
