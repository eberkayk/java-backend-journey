package com.eberkayk.randevu_api;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository {
    List<Appointment> findAll();
    Optional<Appointment> findById(int id);
    Appointment create(String customerName, LocalDateTime startTime);
    boolean existsByStartTime(LocalDateTime startTime);
}
