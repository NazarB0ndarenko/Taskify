package lt.viko.bondarenko.service;

import lt.viko.bondarenko.dto.user.request.CreateUserInfoDto;
import lt.viko.bondarenko.dto.user.response.UserRoleDto;
import lt.viko.bondarenko.dto.user.response.UserShortDto;
import lt.viko.bondarenko.entity.User;
import lt.viko.bondarenko.dto.user.request.ChangePasswordDto;
import lt.viko.bondarenko.enums.Role;

import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface UserService extends UserDetailsService {

     void createUser(CreateUserInfoDto createUserInfoDto);

     @Transactional
     void saveUser(CreateUserInfoDto createUserInfoDto);

     boolean userExists(String email);

     Long getLoggedInUserId();

     UserRoleDto getIdentity();

     User validateLoggedInUser();

     boolean hasRole(String role);

     void changeRole(String email, Role role);

     void changeRole(long userId, Role role);

     List<UserShortDto> getUsersWithRole(Role role);

     /** Turns a moderator back into a regular user; fails for accounts that are not moderators. */
     void removeModerator(String email);

     /** Marks the account's email as verified; the role is left unchanged. */
     void markEmailVerified(String email);

     void changePassword(ChangePasswordDto changePasswordDto);

     long getUserIdByEmail(String email);
}
