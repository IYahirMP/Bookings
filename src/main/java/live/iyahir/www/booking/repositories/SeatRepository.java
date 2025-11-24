package live.iyahir.www.booking.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import live.iyahir.www.booking.entities.Seat;

public interface SeatRepository extends JpaRepository<Seat, Long> {
    // Standard methods from CRUD are inherited
    Optional<Seat> findById(Long id);
}
