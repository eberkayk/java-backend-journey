package com.eberkayk.randevu_api;

import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.*;

@Repository
public class InMemoryAppointmentRepository implements AppointmentRepository {
    private final Map<Integer, Appointment> appointments = new HashMap<>();
    int nextId = 1;

    @Override
    public List<Appointment> findAll() {
        return appointments.values().stream().toList();
    }

    @Override
    public Optional<Appointment> findById(int id) {
        return Optional.ofNullable(appointments.get(id));
    }

    @Override
    public Appointment create(String customerName, LocalDateTime startTime) {
        Appointment appointment = new Appointment(nextId, customerName, startTime);
        appointments.put(nextId, appointment);
        nextId++;
        return appointment;
    }

    @Override
    public boolean existsByStartTime(LocalDateTime startTime) {
        return appointments.values().stream().anyMatch(n -> Objects.equals(n.startTime(), startTime));
    }
}
