package com.eberkayk.randevu_api;

import jakarta.persistence.*;

import java.time.LocalDateTime;
@Entity
@Table(name= "appointments")
public class Appointment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String customerName;
    private LocalDateTime startTime;

    protected Appointment(){}

    public Appointment(String customerName, LocalDateTime startTime) {
        this.customerName = customerName;
        this.startTime = startTime;
    }

    public Integer getId() {
        return id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }
}
