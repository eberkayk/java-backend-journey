package com.eberkayk.randevu_api;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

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
}
