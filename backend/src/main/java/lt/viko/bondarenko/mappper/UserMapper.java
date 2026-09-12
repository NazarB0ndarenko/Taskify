package lt.viko.bondarenko.mappper;

import lt.viko.bondarenko.dto.user.request.CreateUserInfoDto;
import lt.viko.bondarenko.dto.user.response.UserRoleDto;
import lt.viko.bondarenko.dto.user.response.UserShortDto;
import lt.viko.bondarenko.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UserMapper {

    /** New local accounts are regular users whose email still has to be verified. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "role", constant = "USER")
    @Mapping(target = "emailVerified", constant = "false")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "authProvider", ignore = true)
    @Mapping(target = "notifications", ignore = true)
    User userInfoDtoToUser(CreateUserInfoDto userInfoDto);

    UserRoleDto userToLoginDto(User user);

    UserShortDto toUserShortDto(User user);
}
