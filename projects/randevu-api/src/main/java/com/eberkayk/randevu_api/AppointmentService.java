package com.eberkayk.randevu_api;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AppointmentService {
    private final AppointmentRepository repo;

    public AppointmentService(AppointmentRepository repo) {
        this.repo = repo;
    }

    public List<Appointment> findAll() {
        return repo.findAll();
    }

    public Appointment findById(int id) {
        Optional<Appointment> appointment = repo.findById(id);
        if (appointment.isEmpty()) {
            throw new AppointmentNotFoundException(id);
        }
        return appointment.get();
    }

    public Appointment create(String customerName, LocalDateTime startTime) {
        if (repo.existsByStartTime(startTime)) {
            throw new AppointmentConflictException(startTime);
        }
        return repo.save(new Appointment(customerName, startTime));
    }

    public void delete(int id) {
        if (repo.findById(id).isEmpty()) {
            throw new AppointmentNotFoundException(id);
        }
        repo.deleteById(id);
    }
}
