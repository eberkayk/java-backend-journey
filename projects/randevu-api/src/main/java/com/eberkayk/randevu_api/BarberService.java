package com.eberkayk.randevu_api;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BarberService {
    private final BarberRepository barberRepo;

    public BarberService(BarberRepository barberRepo) {
        this.barberRepo = barberRepo;
    }

    public List<Barber > findAll() {
        return barberRepo.findAll();
    }

    public Barber create(String name) {
        return barberRepo.save(new Barber(name));
    }

}
