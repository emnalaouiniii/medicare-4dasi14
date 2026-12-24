package tn.esprit.medicare.prescription.entity;

import jakarta.persistence.*;

/** Une ligne de l'ordonnance : un médicament, sa posologie et la durée. */
@Entity
@Table(name = "prescription_items")
public class PrescriptionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "prescription_id")
    private Prescription prescription;

    @Column(nullable = false, length = 150)
    private String medicationName;

    @Column(nullable = false, length = 150)
    private String dosage;

    @Column(length = 80)
    private String duration;

    public PrescriptionItem() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Prescription getPrescription() { return prescription; }
    public void setPrescription(Prescription prescription) { this.prescription = prescription; }

    public String getMedicationName() { return medicationName; }
    public void setMedicationName(String medicationName) { this.medicationName = medicationName; }

    public String getDosage() { return dosage; }
    public void setDosage(String dosage) { this.dosage = dosage; }

    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }
}
