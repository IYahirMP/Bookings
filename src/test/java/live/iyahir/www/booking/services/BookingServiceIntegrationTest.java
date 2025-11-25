package live.iyahir.www.booking.services;

import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;

import live.iyahir.www.booking.entities.Event;
import live.iyahir.www.booking.entities.Seat;
import live.iyahir.www.booking.repositories.EventRepository;
import live.iyahir.www.booking.repositories.SeatRepository;

@SpringBootTest
public class BookingServiceIntegrationTest {
    @Autowired
    private BookingService bookingService;

    @Autowired
    private SeatRepository seatRepository;

    @Autowired
    private EventRepository eventRepository;

    // Fixed Seat Id for testing
    private Long targetSeatId;

    // Amount of threads for concurrent reservation testing
    private static final int THREAD_COUNT = 10;

    @BeforeEach
    void setup() {
        // General data cleanse
        seatRepository.deleteAll();
        eventRepository.deleteAll();

        // Create base Event instance
        Event event = new Event();
        event.setEventDate(LocalDateTime.now()); //Required. createdAt defaults to now(), no need to set up
        event.setName("Test concert");

        // In a real case, it will be necessary to assign eventDate and createdAt values.
        eventRepository.save(event);

        // Create target seat
        Seat target = new Seat();
        target.setSeatNumber("A1");
        target.setEvent(event);
        target.setIsReserved(false);

        target = seatRepository.save(target);
        targetSeatId = target.getId(); // This one is generated automatically once saved by SpringBoot
    }

    @Test
    void testConcurrentBookingFails() throws InterruptedException {
        // 1. Configure concurrency
        // Create a pool of threads.
        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);

        CountDownLatch startLatch = new CountDownLatch(1);

        CountDownLatch endLatch = new CountDownLatch(THREAD_COUNT);

        ConcurrentLinkedQueue<Throwable> exceptions = new ConcurrentLinkedQueue<>();

        for(int i = 0; i < THREAD_COUNT; i++){
            executor.submit (() -> {
                try{
                    startLatch.await();
                    bookingService.reserveSeat(targetSeatId);
                } catch (OptimisticLockingFailureException | IllegalStateException e){
                    exceptions.add(e);
                } catch (Throwable e){
                    // Unexpected exceptions.
                    // Here for further handling if needed
                    exceptions.add(e); 
                } finally {
                    endLatch.countDown();
                }
            });
        }

        //Start the race
        startLatch.countDown();

        //Wait 5 seconds
        endLatch.await(5, TimeUnit.SECONDS);

        //Stop the race
        executor.shutdownNow();

        // Validations
        Seat finalSeat = seatRepository.findById(targetSeatId).orElseThrow();
        Assertions.assertThat(finalSeat.getIsReserved()).isTrue();

        Assertions.assertThat(exceptions.size()).isEqualTo(THREAD_COUNT - 1);

        long lockingFailures = exceptions.stream()
            .filter(e -> e instanceof OptimisticLockingFailureException)
            .count();

        Assertions.assertThat(lockingFailures).isGreaterThanOrEqualTo(1);
    }
}