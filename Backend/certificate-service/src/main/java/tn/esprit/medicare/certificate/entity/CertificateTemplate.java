package tn.esprit.medicare.certificate.entity;

import jakarta.persistence.*;

@Entity
public class CertificateTemplate {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String label;

    @Column(length=1000)
    private String content;

    public Long getId() { return id; }
    public String getLabel() { return label; }
    public String getContent() { return content; }

    public void revise(String label, String content) {
        this.label = label.strip();
        this.content = content;
    }
}
