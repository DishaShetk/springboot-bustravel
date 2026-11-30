package com.example.bustravel.service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.bustravel.dto.BusBookingDTO;
import com.example.bustravel.entity.BusBooking;
import com.example.bustravel.exception.ResourceNotFoundException;
import com.example.bustravel.repository.BusRepository;

@Service
@Transactional
public class BusBookingServiceImpl implements BusBookingService {
    private final BusRepository repository;
    public BusBookingServiceImpl(BusRepository repository) { this.repository = repository; }

    @Override public BusBookingDTO create(BusBookingDTO dto) {
        validate(dto, null);
        return toDto(repository.save(toEntity(dto)));
    }
    @Override @Transactional(readOnly = true) public List<BusBookingDTO> findAll() {
        return repository.findAll().stream().map(this::toDto).collect(Collectors.toList());
    }
    @Override @Transactional(readOnly = true) public BusBookingDTO findById(Integer id) {
        return toDto(getEntity(id));
    }
    @Override public BusBookingDTO update(Integer id, BusBookingDTO dto) {
        BusBooking existing = getEntity(id);
        validate(dto, id);
        existing.setPassengerName(dto.getPassengerName().trim());
        existing.setBusNumber(dto.getBusNumber().trim());
        existing.setSource(dto.getSource().trim());
        existing.setDestination(dto.getDestination().trim());
        existing.setTravelDate(dto.getTravelDate());
        existing.setSeatNumber(dto.getSeatNumber());
        existing.setTicketFare(dto.getTicketFare());
        return toDto(repository.saveAndFlush(existing));
    }
    @Override public void delete(Integer id) { repository.delete(getEntity(id)); }
    @Override @Transactional(readOnly = true) public List<BusBookingDTO> findByRoute(String s, String d) {
        return repository.findBySourceIgnoreCaseAndDestinationIgnoreCase(s, d).stream().map(this::toDto).collect(Collectors.toList());
    }
    @Override @Transactional(readOnly = true) public List<BusBookingDTO> findByDate(LocalDate date) {
        return repository.findByTravelDate(date).stream().map(this::toDto).collect(Collectors.toList());
    }
    @Override @Transactional(readOnly = true) public List<BusBookingDTO> findByPassenger(String name) {
        return repository.findByPassengerNameIgnoreCase(name).stream().map(this::toDto).collect(Collectors.toList());
    }
    private BusBooking getEntity(Integer id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));
    }
    private void validate(BusBookingDTO dto, Integer currentId) {
        if (dto.getSource() != null && dto.getDestination() != null &&
            dto.getSource().trim().equalsIgnoreCase(dto.getDestination().trim())) {
            throw new IllegalArgumentException("Source and destination must be different.");
        }
        if (dto.getTravelDate() != null && dto.getTravelDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Travel date must be today or a future date.");
        }
        if (dto.getSeatNumber() != null && (dto.getSeatNumber() < 1 || dto.getSeatNumber() > 50)) {
            throw new IllegalArgumentException("Seat number must be between 1 and 50.");
        }
        if (dto.getBusNumber() != null && dto.getTravelDate() != null && dto.getSeatNumber() != null) {
            boolean taken = currentId == null
                ? repository.existsByBusNumberIgnoreCaseAndTravelDateAndSeatNumber(dto.getBusNumber().trim(), dto.getTravelDate(), dto.getSeatNumber())
                : repository.existsByBusNumberIgnoreCaseAndTravelDateAndSeatNumberAndBookingIdNot(dto.getBusNumber().trim(), dto.getTravelDate(), dto.getSeatNumber(), currentId);
            if (taken) throw new IllegalArgumentException("This seat is already booked on the selected bus and travel date.");
        }
    }
    private BusBooking toEntity(BusBookingDTO d) {
        BusBooking e = new BusBooking();
        e.setPassengerName(d.getPassengerName().trim()); e.setBusNumber(d.getBusNumber().trim());
        e.setSource(d.getSource().trim()); e.setDestination(d.getDestination().trim());
        e.setTravelDate(d.getTravelDate()); e.setSeatNumber(d.getSeatNumber()); e.setTicketFare(d.getTicketFare());
        return e;
    }
    private BusBookingDTO toDto(BusBooking e) {
        BusBookingDTO d = new BusBookingDTO();
        d.setBookingId(e.getBookingId()); d.setPassengerName(e.getPassengerName()); d.setBusNumber(e.getBusNumber());
        d.setSource(e.getSource()); d.setDestination(e.getDestination()); d.setTravelDate(e.getTravelDate());
        d.setSeatNumber(e.getSeatNumber()); d.setTicketFare(e.getTicketFare());
        return d;
    }
}
