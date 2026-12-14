package com.eberkayk.randevu_api;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Integer> {
    boolean existsByBarberIdAndStartTime(Integer barberId, LocalDateTime startTime);

    @Query("select a from Appointment a join fetch a.barber")
    List<Appointment> findAllWithBarber();

    List<Appointment> findByBarberIdOrderByStartTime(Integer barberId);
}
