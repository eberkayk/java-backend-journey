package com.eberkayk.randevu_api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Import(SecurityConfig.class)
@WebMvcTest(AppointmentController.class)
public class AppointmentControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean AppointmentService service;
    @MockitoBean AppUserRepository userRepo;

    LocalDateTime t = LocalDateTime.of(2030, 1, 1, 10, 0);

    @Test
    void get_missing_returns404() throws Exception {
        when(service.findById(99))
                .thenThrow(new AppointmentNotFoundException(99));

        mvc.perform(get("/appointments/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Appointment not found: 99"));
    }

    @Test
    void get_appointment_returns200() throws Exception {
        when(service.findById(5))
                .thenReturn(new Appointment("Ali", t, new Barber("Mehmet")));

        mvc.perform(get("/appointments/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerName").value("Ali"))
                .andExpect(jsonPath("$.barber.name").value("Mehmet"));
    }

    @Test
    @WithMockUser
    void post_appointment_returns201() throws Exception {
        Appointment appointment = new Appointment("Ali", t, new Barber("Mehmet"));
        when(service.create("Ali", t, 1))
                .thenReturn(appointment);
        ReflectionTestUtils.setField(appointment, "id", 7);

        mvc.perform(post("/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerName": "Ali", "startTime": "2030-01-01T10:00:00", "barberId": 1}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/appointments/7"))
                .andExpect(jsonPath("$.id").value(7));
    }

    @Test
    @WithMockUser
    void post_appointment_withNoCustomerName_returns400() throws Exception {

        mvc.perform(post("/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerName": "", "startTime": "2030-01-01T10:00:00", "barberId": 1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("customerName must not be blank"));

        verify(service, never()).create(any(), any(), anyInt());
    }

    @Test
    @WithMockUser
    void post_appointment_withTimeSlotTaken_returns409() throws Exception {

        when(service.create("Ali", t, 1)).thenThrow(new AppointmentConflictException(t));

        mvc.perform(post("/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerName": "Ali", "startTime": "2030-01-01T10:00:00", "barberId": 1}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Slot already taken: 2030-01-01T10:00"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void delete_appointment_returns204() throws Exception {
        mvc.perform(delete("/appointments/5"))
                .andExpect(status().isNoContent());

        verify(service).delete(5);
    }

    @Test
    void post_anonymous_returns401() throws Exception {
        mvc.perform(post("/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerName": "Ali", "startTime": "2030-01-01T10:00:00", "barberId": 1}
                                """))
                .andExpect(status().isUnauthorized());

        verify(service, never()).create(any(), any(), anyInt());
    }

    @Test
    @WithMockUser
    void delete_asUser_returns403() throws Exception {
        mvc.perform(delete("/appointments/5"))
                .andExpect(status().isForbidden());

        verify(service, never()).delete(anyInt());
    }
}
