package com.example.bustravel.service;

import java.time.LocalDate;
import java.util.List;
import com.example.bustravel.dto.BusBookingDTO;

public interface BusBookingService {
    BusBookingDTO create(BusBookingDTO dto);
    List<BusBookingDTO> findAll();
    BusBookingDTO findById(Integer id);
    BusBookingDTO update(Integer id, BusBookingDTO dto);
    void delete(Integer id);
    List<BusBookingDTO> findByRoute(String source, String destination);
    List<BusBookingDTO> findByDate(LocalDate travelDate);
    List<BusBookingDTO> findByPassenger(String passengerName);
}
