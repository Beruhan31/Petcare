package gr.hua.dit.petcare.repository;

import gr.hua.dit.petcare.model.Pet;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PetRepository extends JpaRepository<Pet, Long> {

    List<Pet> findByOwnerId(Long ownerId);

    Optional<Pet> findByIdAndOwnerId(Long id, Long ownerId);
}
