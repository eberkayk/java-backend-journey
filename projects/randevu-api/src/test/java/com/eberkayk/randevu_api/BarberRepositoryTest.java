package com.eberkayk.randevu_api;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;

import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
public class BarberRepositoryTest {
    @Autowired ServiceItemRepository serviceItemRepo;
    @Autowired BarberRepository barberRepo;
    @Autowired
    EntityManager entityManager;

    @Test
    void check_services_table_count() {
        long count = serviceItemRepo.count();
        assertEquals(3, count);
    }

    @Test
    void addService_savedToJoinTable() {
        Barber b = new Barber("Mehmet");
        barberRepo.save(b);
        ServiceItem s = serviceItemRepo.findAll().stream().filter(n -> Objects.equals(n.getName(), "Sakal")).findFirst().get();
        b.getServices().add(s);
        barberRepo.save(b);
        entityManager.flush();
        entityManager.clear();

        Barber loaded = barberRepo.findById(b.getId()).get();

        assertEquals(1, loaded.getServices().size());
        assertEquals("Sakal", loaded.getServices().stream().findFirst().get().getName());

    }
}
