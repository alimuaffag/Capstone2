package sprinboot.thabatfinancesystem.Service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sprinboot.thabatfinancesystem.API.ApiException;
import sprinboot.thabatfinancesystem.Model.User;
import sprinboot.thabatfinancesystem.Repository.UserRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {


    private final UserRepository userRepository;



    public List<User> getAllUser() {
        return userRepository.findAll();
    }

    public void addUser(User user) {
        userRepository.save(user);
    }


    public void updateUser(Integer id, User user) {
        User oldUser = userRepository.findUsersById(id);
        if (oldUser == null) {
            throw new ApiException("Cannot find user with selected ID");
        }


        oldUser.setName(user.getName());
        oldUser.setPassword(user.getPassword());
        oldUser.setEmail(user.getEmail());
        oldUser.setBalance(user.getBalance());
        userRepository.save(oldUser);
    }

    public void deleteUser(Integer id) {
        User user = userRepository.findUsersById(id);
        if (user == null) {
            throw new ApiException("Cannot find user with selected ID");
        }

        userRepository.delete(user);
    }


    public User getUserById(Integer id){
        return userRepository.findUsersById(id);
    }



}
