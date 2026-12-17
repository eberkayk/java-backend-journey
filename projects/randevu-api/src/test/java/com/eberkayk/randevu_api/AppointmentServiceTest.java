package com.eberkayk.randevu_api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AppointmentServiceTest {
    @Mock AppointmentRepository repo;
    @Mock BarberRepository barberRepo;
    @InjectMocks AppointmentService service;

    LocalDateTime t = LocalDateTime.of(2026, 12, 20, 14, 0);

    @Test
    void findById_missing_throws() {
        when(repo.findById(99)).thenReturn(Optional.empty());

        AppointmentNotFoundException ex = assertThrows(AppointmentNotFoundException.class, ()
                -> service.findById(99));

        assertEquals("Appointment not found: 99", ex.getMessage());
    }

    @Test
    void create_barberMissing_throws() {
        when(barberRepo.findById(9)).thenReturn(Optional.empty());

        BarberNotFoundException ex = assertThrows(BarberNotFoundException.class,
                () -> service.create("Ali", t, 9));

        assertEquals("Barber not found: 9", ex.getMessage());
        verify(repo, never()).save(any());
    }

    @Test
    void create_slotTaken_throws() {
        when(barberRepo.findById(1)).thenReturn(Optional.of(new Barber("Mehmet")));
        when(repo.existsByBarberIdAndStartTime(1, t)).thenReturn(true);

        AppointmentConflictException ex = assertThrows(AppointmentConflictException.class,
                () -> service.create("Ahmet", t, 1));

        assertEquals("Slot already taken: 2026-12-20T14:00", ex.getMessage());
        verify(repo, never()).save(any());
    }

    @Test
    void create_ok_saves() {
        Barber barber = new Barber("Mehmet");
        when(barberRepo.findById(1)).thenReturn(Optional.of(barber));
        when(repo.existsByBarberIdAndStartTime(1, t)).thenReturn(false);
        when(repo.save(any(Appointment.class))).thenReturn(new Appointment("Ali", t, barber));

        Appointment result = service.create("Ali", t, 1);
        assertEquals("Ali", result.getCustomerName());
        verify(repo).save(any(Appointment.class));
    }

    @Test
    void delete_missing_neverDeletes() {
        when(repo.findById(99)).thenReturn(Optional.empty());

        AppointmentNotFoundException ex = assertThrows(AppointmentNotFoundException.class,
        () -> service.delete(99));

        assertEquals("Appointment not found: 99", ex.getMessage());
        verify(repo, never()).deleteById(any());
    }

    @Test
    void delete_existing_deletes() {
        when(repo.findById(5)).thenReturn(Optional.of(new Appointment("Ali", t)));
        service.delete(5);
        verify(repo).deleteById(5);

    }
}
