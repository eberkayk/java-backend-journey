package com.eberkayk.randevu_api;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Set;

@RestController
public class BarberController {
    private final BarberService barberService;

    public BarberController(BarberService barberService) {
        this.barberService = barberService;
    }

    @GetMapping("/barbers")
    List<Barber> getBarbers() {
        return barberService.findAll();
    }

    @PostMapping("/barbers")
    ResponseEntity<Barber> postBarber(@Valid @RequestBody CreateBarberRequest req) {
        Barber barber = barberService.create(req.name());
        return ResponseEntity.created(URI.create("/barbers/" + barber.getId())).body(barber);
    }

    @PutMapping("/barbers/{barberId}/services/{serviceId}")
    ResponseEntity<Barber> putBarberWithService(@PathVariable int barberId, @PathVariable int serviceId) {
        barberService.addService(barberId, serviceId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/barbers/{barberId}/services")
    Set<ServiceItem> getBarberServices(@PathVariable int barberId) {
        return barberService.getServices(barberId);
    }
}
