package tn.esprit.medicare.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.medicare.user.entity.User;
import tn.esprit.medicare.user.enums.Role;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findByRoleOrderByLastNameAsc(Role role);

    List<User> findByRoleAndSpecialityIgnoreCaseOrderByLastNameAsc(Role role, String speciality);
}
