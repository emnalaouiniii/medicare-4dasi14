package tn.esprit.medicare.appointment.entity;

import jakarta.persistence.*;

@Entity
public class AppointmentType {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String label;

    @Column(nullable=false)
    private Integer durationMinutes;

    public Long getId() { return id; }
    public String getLabel() { return label; }
    public Integer getDurationMinutes() { return durationMinutes; }

    public void revise(String label, Integer durationMinutes) {
        this.label = label.strip();
        this.durationMinutes = durationMinutes;
    }
}
