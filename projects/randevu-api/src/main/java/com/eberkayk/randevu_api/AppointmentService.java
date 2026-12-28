package com.eberkayk.randevu_api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AppointmentService {
    private final AppointmentRepository repo;
    private final BarberRepository barberRepo;
    private static final Logger log = LoggerFactory.getLogger(AppointmentService.class);

    public AppointmentService(AppointmentRepository repo, BarberRepository barberRepo) {
        this.repo = repo;
        this.barberRepo = barberRepo;
    }

    public Page<Appointment> findAll(Pageable pageable) {
        return repo.findAllWithBarber(pageable);
    }

    public Appointment findById(int id) {
        Optional<Appointment> appointment = repo.findById(id);
        if (appointment.isEmpty()) {
            throw new AppointmentNotFoundException(id);
        }
        return appointment.get();
    }

    public Appointment create(String customerName, LocalDateTime startTime, int barberId) {
        log.debug("Create appointment: barberId={}, startTime={}", barberId, startTime);
        Optional<Barber> barber = barberRepo.findById(barberId);
        if (barber.isEmpty()) {
            throw new BarberNotFoundException(barberId);
        }
        if (repo.existsByBarberIdAndStartTime(barberId, startTime)) {
            log.warn("Time slot is already taken: barberId={}, startTime={}", barberId, startTime);
            throw new AppointmentConflictException(startTime);
        }
        Appointment appointment = repo.save(new Appointment(customerName, startTime, barber.get()));
        log.info("Appointment created: barberId={}, startTime={}", barberId, startTime);
        return appointment;
    }

    public void delete(int id) {
        if (repo.findById(id).isEmpty()) {
            throw new AppointmentNotFoundException(id);
        }
        repo.deleteById(id);
    }

    public List<Appointment> findByBarber(int barberId) {
        if (barberRepo.findById(barberId).isEmpty()) {
            throw new BarberNotFoundException(barberId);
        }
        return repo.findByBarberIdOrderByStartTime(barberId);
    }

    public Appointment changeBarber(int appointmentId, int barberId) {
        Optional<Appointment> appointment = repo.findById(appointmentId);
        if (appointment.isEmpty()) {
            throw new AppointmentNotFoundException(appointmentId);
        }
        Optional<Barber> barber = barberRepo.findById(barberId);
        if (barber.isEmpty()) {
            throw new BarberNotFoundException(barberId);
        }
        if (repo.existsByBarberIdAndStartTime(barberId, appointment.get().getStartTime())) {
            throw new AppointmentConflictException(appointment.get().getStartTime());
        }
        appointment.get().setBarber(barber.get());
        repo.save(appointment.get());
        log.info("Appointment barber changed successfully: appointmentId={}, barberId={}", appointmentId, barberId);
        return appointment.get();

    }
}
