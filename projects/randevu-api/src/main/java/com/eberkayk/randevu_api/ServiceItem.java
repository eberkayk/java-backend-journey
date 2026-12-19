package com.eberkayk.randevu_api;

import jakarta.persistence.*;

@Entity
@Table(name = "services")
public class ServiceItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @Column(nullable = false)
    private String name;

    protected ServiceItem(){}

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
