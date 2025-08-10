package sprinboot.thabatfinancesystem.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sprinboot.thabatfinancesystem.Model.User;

import java.util.List;

public interface UserRepository extends JpaRepository<User, Integer> {

    User findUsersById(Integer id);
}
