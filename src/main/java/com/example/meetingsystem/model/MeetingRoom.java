package com.example.meetingsystem.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class MeetingRoom {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String location;
    private Integer capacity;
    private String equipment;
    private String description;
}