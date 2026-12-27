package tn.esprit.medicare.user.service;

import tn.esprit.medicare.user.exception.BadRequestException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.medicare.user.dto.PhotoFile;
import tn.esprit.medicare.user.dto.UserResponse;
import tn.esprit.medicare.user.dto.UserUpdateRequest;
import tn.esprit.medicare.user.entity.User;
import tn.esprit.medicare.user.enums.Role;
import tn.esprit.medicare.user.exception.ResourceNotFoundException;
import tn.esprit.medicare.user.mapper.UserMapper;
import tn.esprit.medicare.user.repository.AvailabilityRepository;
import tn.esprit.medicare.user.repository.UserRepository;
import tn.esprit.medicare.user.security.KeycloakClient;

import java.util.List;

@Service
@Transactional
public class UserService {

    private final UserRepository repository;
    private final AvailabilityRepository availabilityRepository;
    private final UserMapper mapper;
    private final KeycloakClient keycloak;

    public UserService(UserRepository repository, AvailabilityRepository availabilityRepository,
                       UserMapper mapper, KeycloakClient keycloak) {
        this.repository = repository;
        this.availabilityRepository = availabilityRepository;
        this.mapper = mapper;
        this.keycloak = keycloak;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAll(Role role, String speciality) {
        List<User> users;
        if (role == null) {
            users = repository.findAll();
        } else if (speciality != null && !speciality.isBlank()) {
            users = repository.findByRoleAndSpecialityIgnoreCaseOrderByLastNameAsc(role, speciality);
        } else {
            users = repository.findByRoleOrderByLastNameAsc(role);
        }
        return users.stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        return mapper.toResponse(findOrThrow(id));
    }

    /** Utilisé par les autres microservices (OpenFeign) : l'utilisateur existe-t-il avec ce rôle ? */
    @Transactional(readOnly = true)
    public boolean exists(Long id, Role role) {
        return repository.findById(id)
                .map(u -> role == null || u.getRole() == role)
                .orElse(false);
    }

    public UserResponse update(Long id, UserUpdateRequest r) {
        User u = findOrThrow(id);
        u.setFirstName(r.firstName());
        u.setLastName(r.lastName());
        u.setPhone(r.phone());
        if (u.getRole() == Role.PATIENT) {
            u.setBirthDate(r.birthDate());
            u.setGender(r.gender());
            u.setBloodType(r.bloodType());
        } else {
            if (r.speciality() != null) u.setSpeciality(r.speciality());
            if (r.consultationFee() != null) u.setConsultationFee(r.consultationFee());
        }
        return mapper.toResponse(repository.save(u));
    }

    /** Supprime l'utilisateur (base + compte Keycloak) et, si c'est un médecin, ses créneaux. */
    // ---------------------------------------------------------------- photo de profil

    private static final java.util.Set<String> PHOTO_TYPES = java.util.Set.of("image/jpeg", "image/png", "image/webp");
    private static final long PHOTO_MAX = 2L * 1024 * 1024;

    /** Ajoute ou remplace la photo de profil (JPEG, PNG ou WebP, 2 Mo max). */
    public UserResponse setPhoto(Long id, org.springframework.web.multipart.MultipartFile file) {
        User u = findOrThrow(id);
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Le fichier est vide");
        }
        if (!PHOTO_TYPES.contains(file.getContentType())) {
            throw new BadRequestException("Format accepté : JPEG, PNG ou WebP");
        }
        if (file.getSize() > PHOTO_MAX) {
            throw new BadRequestException("La photo doit faire 2 Mo maximum");
        }
        try {
            u.setPhoto(file.getBytes());
        } catch (java.io.IOException e) {
            throw new BadRequestException("Impossible de lire le fichier");
        }
        u.setPhotoContentType(file.getContentType());
        u.setPhotoUpdatedAt(java.time.LocalDateTime.now());
        return mapper.toResponse(repository.save(u));
    }

    @Transactional(readOnly = true)
    public PhotoFile getPhoto(Long id) {
        User u = findOrThrow(id);
        if (u.getPhoto() == null) {
            throw new ResourceNotFoundException("Cet utilisateur n'a pas de photo");
        }
        return new PhotoFile(u.getPhoto(), u.getPhotoContentType());
    }

    public UserResponse deletePhoto(Long id) {
        User u = findOrThrow(id);
        u.setPhoto(null);
        u.setPhotoContentType(null);
        u.setPhotoUpdatedAt(null);
        return mapper.toResponse(repository.save(u));
    }

    public void delete(Long id) {
        User u = findOrThrow(id);
        availabilityRepository.deleteByDoctorId(id);
        repository.delete(u);
        if (u.getKeycloakId() != null) {
            keycloak.deleteUser(u.getKeycloakId());
        }
    }

    public User findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable avec l'id " + id));
    }
}
