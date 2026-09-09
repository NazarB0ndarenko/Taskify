package lt.viko.bondarenko.repository;

import lt.viko.bondarenko.entity.User;
import lt.viko.bondarenko.enums.Role;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends CrudRepository<User, Long> {

    Optional<User> findUserByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findAllByRoleOrderByEmail(Role role);
}
