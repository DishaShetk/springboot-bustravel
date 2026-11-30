package com.example.bustravel;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.junit.jupiter.api.BeforeEach;
import com.example.bustravel.repository.BusRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class BusTravelApplicationTests {
    @Autowired private MockMvc mvc;
    @Autowired private BusRepository repository;

    @BeforeEach void cleanDatabase() { repository.deleteAll(); }

    @Test void contextLoads() { }

    @Test void createAndReadBooking() throws Exception {
        String payload = bookingJson("Riya Shetty", "KA-19-1234", 12);
        mvc.perform(post("/api/v1/bus-bookings").contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.bookingId").isNumber())
            .andExpect(jsonPath("$.passengerName").value("Riya Shetty"));
        mvc.perform(get("/api/v1/bus-bookings")).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].busNumber").value("KA-19-1234"));
    }

    @Test void rejectsSameSourceAndDestination() throws Exception {
        mvc.perform(post("/api/v1/bus-bookings").contentType(MediaType.APPLICATION_JSON)
            .content(bookingJson("Riya", "KA-19-0001", 4, "Mysuru", "mysuru")))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Source and destination must be different."));
    }

    @Test void rejectsDuplicateSeatForSameBusAndDate() throws Exception {
        String payload = bookingJson("Riya", "KA-19-0002", 9);
        mvc.perform(post("/api/v1/bus-bookings").contentType(MediaType.APPLICATION_JSON).content(payload)).andExpect(status().isCreated());
        mvc.perform(post("/api/v1/bus-bookings").contentType(MediaType.APPLICATION_JSON)
            .content(bookingJson("Asha", "KA-19-0002", 9))).andExpect(status().isBadRequest());
    }

    @Test void deleteReturnsNoContent() throws Exception {
        String result = mvc.perform(post("/api/v1/bus-bookings").contentType(MediaType.APPLICATION_JSON)
            .content(bookingJson("Meera", "KA-19-0003", 6))).andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        int id = com.fasterxml.jackson.databind.json.JsonMapper.builder().build().readTree(result).get("bookingId").asInt();
        mvc.perform(delete("/api/v1/bus-bookings/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/bus-bookings/" + id)).andExpect(status().isNotFound());
    }


    @Test void updateAndReportEndpointsWork() throws Exception {
        String result = mvc.perform(post("/api/v1/bus-bookings").contentType(MediaType.APPLICATION_JSON)
            .content(bookingJson("Nisha Rao", "KA-19-5555", 21)))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int id = com.fasterxml.jackson.databind.json.JsonMapper.builder().build().readTree(result).get("bookingId").asInt();
        String updated = bookingJson("Nisha Rao", "KA-19-5555", 22);
        mvc.perform(put("/api/v1/bus-bookings/" + id).contentType(MediaType.APPLICATION_JSON).content(updated))
            .andExpect(status().isOk()).andExpect(jsonPath("$.seatNumber").value(22));
        mvc.perform(get("/api/v1/bus-bookings/reports/route").param("source", "mysuru").param("dest", "bengaluru"))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].bookingId").value(id));
        mvc.perform(get("/api/v1/bus-bookings/reports/date").param("travelDate", LocalDate.now().plusDays(3).toString()))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].bookingId").value(id));
        mvc.perform(get("/api/v1/bus-bookings/reports/passenger").param("passengerName", "nisha rao"))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].bookingId").value(id));
    }

    @Test void rejectsSeatOutsideRange() throws Exception {
        mvc.perform(post("/api/v1/bus-bookings").contentType(MediaType.APPLICATION_JSON)
            .content(bookingJson("Riya", "KA-19-0004", 99)))
            .andExpect(status().isBadRequest());
    }

    @Test void missingReportParameterReturnsBadRequest() throws Exception {
        mvc.perform(get("/api/v1/bus-bookings/reports/route").param("source", "Mysuru"))
            .andExpect(status().isBadRequest());
    }

    private String bookingJson(String passenger, String bus, int seat) {
        return bookingJson(passenger, bus, seat, "Mysuru", "Bengaluru");
    }

    private String bookingJson(String passenger, String bus, int seat, String source, String destination) {
        return "{\"passengerName\":\"" + passenger + "\",\"busNumber\":\"" + bus + "\",\"source\":\"" + source + "\",\"destination\":\"" + destination + "\",\"travelDate\":\"" + LocalDate.now().plusDays(3) + "\",\"seatNumber\":" + seat + ",\"ticketFare\":450.00}";
    }
}
