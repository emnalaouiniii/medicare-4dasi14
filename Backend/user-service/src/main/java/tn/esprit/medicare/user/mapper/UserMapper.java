package tn.esprit.medicare.user.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.medicare.user.dto.AvailabilityResponse;
import tn.esprit.medicare.user.dto.UserResponse;
import tn.esprit.medicare.user.entity.Availability;
import tn.esprit.medicare.user.entity.User;

@Component
public class UserMapper {

    public UserResponse toResponse(User u) {
        return new UserResponse(u.getId(), u.getKeycloakId(), u.getFirstName(), u.getLastName(), u.getEmail(), u.getPhone(),
                u.getRole(), u.getBirthDate(), u.getGender(), u.getBloodType(),
                u.getSpeciality(), u.getConsultationFee(), u.getCreatedAt(), u.getUpdatedAt(), photoUrl(u));
    }

    /** /api/users/{id}/photo?v=... : le paramètre v change à chaque nouvelle photo (pas de vieux cache). */
    private String photoUrl(User u) {
        if (u.getPhotoUpdatedAt() == null) return null;
        return "/api/users/" + u.getId() + "/photo?v="
                + u.getPhotoUpdatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    public AvailabilityResponse toResponse(Availability a) {
        return new AvailabilityResponse(a.getId(), a.getDoctor().getId(), a.getDate(),
                a.getStartTime(), a.getEndTime(), a.getStatus());
    }
}
