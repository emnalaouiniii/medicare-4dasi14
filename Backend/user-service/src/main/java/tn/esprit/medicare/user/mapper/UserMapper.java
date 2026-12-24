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
                u.getSpeciality(), u.getConsultationFee(), u.getCreatedAt(), u.getUpdatedAt());
    }

    public AvailabilityResponse toResponse(Availability a) {
        return new AvailabilityResponse(a.getId(), a.getDoctor().getId(), a.getDate(),
                a.getStartTime(), a.getEndTime(), a.getStatus());
    }
}
