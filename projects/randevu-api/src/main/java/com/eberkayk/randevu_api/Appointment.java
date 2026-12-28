package com.eberkayk.randevu_api;

import jakarta.persistence.*;

import java.time.LocalDateTime;
@Entity
@Table(name= "appointments", uniqueConstraints = @UniqueConstraint(columnNames = {"barber_id", "start_time"}))
public class Appointment {
    @ManyToOne
    @JoinColumn(name = "barber_id", nullable = false)
    private Barber barber;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @Column(nullable = false)
    private String customerName;
    @Column(nullable = false)
    private LocalDateTime startTime;

    protected Appointment(){}

    public Appointment(String customerName, LocalDateTime startTime) {
        this.customerName = customerName;
        this.startTime = startTime;
    }

    public Appointment(String customerName, LocalDateTime startTime, Barber barber) {
        this.customerName = customerName;
        this.startTime = startTime;
        this.barber = barber;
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

    public Barber getBarber() {
        return barber;
    }

    public void setBarber(Barber barber) {
        this.barber = barber;
    }
}
