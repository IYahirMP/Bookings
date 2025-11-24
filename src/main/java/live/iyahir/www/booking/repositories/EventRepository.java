package live.iyahir.www.booking.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import live.iyahir.www.booking.entities.Event;

public interface EventRepository extends JpaRepository<Event, Long> {
    // Standard methods from CRUD are inherited
}