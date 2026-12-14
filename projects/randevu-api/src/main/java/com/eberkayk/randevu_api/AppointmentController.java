package com.eberkayk.randevu_api;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
public class AppointmentController {
    private final AppointmentService service;

    public AppointmentController(AppointmentService service) {
        this.service = service;
    }

    @GetMapping("/appointments")
    List<Appointment> getAppointments() {
        return service.findAll();
    }

    @GetMapping("/appointments/{id}")
    Appointment getAppointmentWithId(@PathVariable int id) {
        return service.findById(id);
    }

    @GetMapping("/barbers/{id}/appointments")
    List<Appointment> getBarbersAppointments(@PathVariable int id) {
        return service.findByBarber(id);
    }

    @PostMapping("/appointments")
    ResponseEntity<Appointment> postAppointment(@Valid @RequestBody CreateAppointmentRequest req) {
        Appointment appointment = service.create(req.customerName(), req.startTime(), req.barberId());
        return ResponseEntity.created(URI.create("/appointments/" + appointment.getId())).body(appointment);
    }

    @DeleteMapping("/appointments/{id}")
    ResponseEntity<Void> deleteAppointment(@PathVariable int id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
