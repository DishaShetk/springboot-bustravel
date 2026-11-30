package com.example.bustravel.controller;

import java.time.LocalDate;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;
import com.example.bustravel.dto.BusBookingDTO;
import com.example.bustravel.service.BusBookingService;

@RestController
@Validated
@RequestMapping("/api/v1/bus-bookings")
@CrossOrigin(origins = "*")
public class BusBookingController {
    private final BusBookingService service;
    public BusBookingController(BusBookingService service) { this.service = service; }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public BusBookingDTO create(@Valid @RequestBody BusBookingDTO dto) { return service.create(dto); }

    @GetMapping public List<BusBookingDTO> getAll() { return service.findAll(); }

    @GetMapping("/{id}") public BusBookingDTO getById(@PathVariable Integer id) { return service.findById(id); }

    @PutMapping("/{id}") public BusBookingDTO update(@PathVariable Integer id, @Valid @RequestBody BusBookingDTO dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) { service.delete(id); }

    @GetMapping("/reports/route")
    public List<BusBookingDTO> byRoute(@RequestParam @NotBlank String source, @RequestParam(name="dest") @NotBlank String destination) {
        return service.findByRoute(source, destination);
    }

    @GetMapping("/reports/date")
    public List<BusBookingDTO> byDate(@RequestParam @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate travelDate) {
        return service.findByDate(travelDate);
    }

    @GetMapping("/reports/passenger")
    public List<BusBookingDTO> byPassenger(@RequestParam @NotBlank String passengerName) {
        return service.findByPassenger(passengerName);
    }
}
