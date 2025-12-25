package com.example.meetingsystem.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
public class Booking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;     // 谁定的
    private String username; // 冗余存名，方便显示

    @ManyToOne
    private MeetingRoom room;

    private LocalDateTime startTime;
    private LocalDateTime endTime;
}