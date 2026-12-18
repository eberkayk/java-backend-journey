package com.eberkayk.randevu_api;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class BarberService {
    private final BarberRepository barberRepo;
    private final ServiceItemRepository serviceItemRepo;

    public BarberService(BarberRepository barberRepo, ServiceItemRepository serviceItemRepo) {
        this.barberRepo = barberRepo;
        this.serviceItemRepo = serviceItemRepo;
    }

    public List<Barber> findAll() {
        return barberRepo.findAll();
    }

    public Barber create(String name) {
        return barberRepo.save(new Barber(name));
    }

    public void addService(int barberId, int serviceId) {
        Optional<Barber> barber = barberRepo.findById(barberId);
        if (barber.isEmpty()) {
            throw new BarberNotFoundException(barberId);
        }

        Optional<ServiceItem> serviceItem = serviceItemRepo.findById(serviceId);
        if (serviceItem.isEmpty()) {
            throw new ServiceNotFoundException(serviceId);
        }

        barber.get().getServices().add(serviceItem.get());
        barberRepo.save(barber.get());
    }

    public Set<ServiceItem> getServices(int barberId) {
        Optional<Barber> barber = barberRepo.findById(barberId);
        if (barber.isEmpty()) {
            throw new BarberNotFoundException(barberId);
        }

        return barber.get().getServices();
    }

}
