package tn.esprit.medicare.user.entity;

import jakarta.persistence.*;
import tn.esprit.medicare.user.enums.BloodType;
import tn.esprit.medicare.user.enums.Gender;
import tn.esprit.medicare.user.enums.Role;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entité 1 : utilisateur de la plateforme (patient OU médecin, selon le rôle).
 * Le compte (email + mot de passe) est dans Keycloak ; la base garde le profil et le lien keycloakId.
 * Les champs patient (date de naissance, groupe sanguin...) et médecin
 * (spécialité, tarif) sont remplis selon le rôle.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String firstName;

    @Column(nullable = false, length = 50)
    private String lastName;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    /** Identifiant du compte dans Keycloak (le mot de passe est géré par Keycloak, pas par la base). */
    @Column(unique = true, length = 64)
    private String keycloakId;

    /** Photo de profil (JPEG / PNG / WebP, 2 Mo max), stockée dans MySQL. */
    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(columnDefinition = "MEDIUMBLOB")
    private byte[] photo;

    @Column(length = 40)
    private String photoContentType;

    /** Date de la dernière photo : sert à l'URL (cache du navigateur). */
    private LocalDateTime photoUpdatedAt;

    @Column(length = 20)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Role role;

    // ----- Champs patient
    private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Gender gender;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private BloodType bloodType;

    // ----- Champs médecin
    @Column(length = 80)
    private String speciality;

    @Column(precision = 10, scale = 3)
    private BigDecimal consultationFee;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public User() {
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public byte[] getPhoto() { return photo; }
    public void setPhoto(byte[] photo) { this.photo = photo; }

    public String getPhotoContentType() { return photoContentType; }
    public void setPhotoContentType(String photoContentType) { this.photoContentType = photoContentType; }

    public LocalDateTime getPhotoUpdatedAt() { return photoUpdatedAt; }
    public void setPhotoUpdatedAt(LocalDateTime photoUpdatedAt) { this.photoUpdatedAt = photoUpdatedAt; }

    public String getKeycloakId() { return keycloakId; }
    public void setKeycloakId(String keycloakId) { this.keycloakId = keycloakId; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public LocalDate getBirthDate() { return birthDate; }
    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }

    public Gender getGender() { return gender; }
    public void setGender(Gender gender) { this.gender = gender; }

    public BloodType getBloodType() { return bloodType; }
    public void setBloodType(BloodType bloodType) { this.bloodType = bloodType; }

    public String getSpeciality() { return speciality; }
    public void setSpeciality(String speciality) { this.speciality = speciality; }

    public BigDecimal getConsultationFee() { return consultationFee; }
    public void setConsultationFee(BigDecimal consultationFee) { this.consultationFee = consultationFee; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
