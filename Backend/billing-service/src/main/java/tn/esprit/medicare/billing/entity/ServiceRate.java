package tn.esprit.medicare.billing.entity;

import jakarta.persistence.*;

@Entity
public class ServiceRate {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String label;

    @Column(precision=10, scale=2)
    private java.math.BigDecimal amount;

    public Long getId() { return id; }
    public String getLabel() { return label; }
    public java.math.BigDecimal getAmount() { return amount; }

    public void revise(String label, java.math.BigDecimal amount) {
        this.label = label.strip();
        this.amount = amount;
    }
}
