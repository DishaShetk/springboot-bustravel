package com.example.bustravel.repository;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.bustravel.entity.BusBooking;

public interface BusRepository extends JpaRepository<BusBooking, Integer> {
    List<BusBooking> findBySourceIgnoreCaseAndDestinationIgnoreCase(String source, String destination);
    List<BusBooking> findByTravelDate(LocalDate travelDate);
    List<BusBooking> findByPassengerNameIgnoreCase(String passengerName);
    boolean existsByBusNumberIgnoreCaseAndTravelDateAndSeatNumber(
        String busNumber, LocalDate travelDate, Integer seatNumber);
    boolean existsByBusNumberIgnoreCaseAndTravelDateAndSeatNumberAndBookingIdNot(
        String busNumber, LocalDate travelDate, Integer seatNumber, Integer bookingId);
}
