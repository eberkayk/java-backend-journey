package com.eberkayk.randevu_api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
public class AppointmentRepositoryTest {

    @Autowired AppointmentRepository repo;
    @Autowired BarberRepository barberRepo;
    @Container
    @ServiceConnection
            static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    LocalDateTime t = LocalDateTime.of(2030,1,1,10,0);

    @Test
    void exists_sameBarberSameTime_true() {
        Barber b = barberRepo.save(new Barber("Mehmet"));
        repo.save(new Appointment("Ali", t, b));

        assertTrue(repo.existsByBarberIdAndStartTime(b.getId(), t));
    }

    @Test
    void exists_otherTime_false() {
        Barber b = barberRepo.save(new Barber("Mehmet"));
        repo.save(new Appointment("Ali", t, b));

        assertFalse(repo.existsByBarberIdAndStartTime(b.getId(), t.plusHours(1)));
    }

    @Test
    void find_byBarberIdOrderByStartTime() {
        Barber mehmet = barberRepo.save(new Barber("Mehmet"));
        Barber kemal = barberRepo.save(new Barber("Kemal"));
        repo.save(new Appointment("C", t.plusHours(2), mehmet));
        repo.save(new Appointment("A", t, mehmet));
        repo.save(new Appointment("B", t.plusHours(1), mehmet));
        repo.save(new Appointment("X", t.plusHours(1), kemal));

        List<Appointment> list = repo.findByBarberIdOrderByStartTime(mehmet.getId());
        assertEquals(3, list.size());
        assertEquals("A", list.getFirst().getCustomerName());
        assertEquals("B", list.get(1).getCustomerName());
        assertEquals("C", list.get(2).getCustomerName());
    }

    @Test
    void save_sameTimeSlotAndBarber_throws() {
        Barber mehmet = barberRepo.save(new Barber("Mehmet"));
        repo.save(new Appointment("Ali", t, mehmet));

        assertThrows(DataIntegrityViolationException.class, () -> repo.save(new Appointment("Veli", t, mehmet)));
    }
}
