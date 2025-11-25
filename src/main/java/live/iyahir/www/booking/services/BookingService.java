package live.iyahir.www.booking.services;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import live.iyahir.www.booking.entities.Seat;
import live.iyahir.www.booking.repositories.SeatRepository;

@Service
public class BookingService {
    private final SeatRepository seatRepository;

    public BookingService(SeatRepository seatRepository) {
        this.seatRepository = seatRepository;
    }

    /**
     * Attempts to reserve a seat in a transactional way
     * 
     * @param seatId The ID of the seat to be reserved
     * @throws OptimisticLockingFailureException If the reserve fails due to a race
     *                                           condition
     * @throws IllegalStateException             If the seat is already reserved
     */

    @Transactional
    public Seat reserveSeat(Long seatId) {
        // 1 - Recover the entity. Version number is charged into memory
        Seat seat = seatRepository.findById(seatId)
                .orElseThrow(() -> new IllegalArgumentException("Seat not found"));

        // 2 - Business logic: Verify current state
        if (seat.getIsReserved()) {
            throw new IllegalStateException("Seat " + seat.getSeatNumber() + " is already reserved.");
        }

        // 3 - Update state
        seat.setIsReserved(true);

        // 4 - Save (persistence)
        // Here Hibernate will automatically check the version number as @Version
        // annotation is present in the entity

        return seatRepository.save(seat);
    }
}
