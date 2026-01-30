package com.app.evaljava.service.interfaces;

import com.app.evaljava.dto.LoginResponseDTO;
import com.app.evaljava.dto.UserDTO;
import com.app.evaljava.dto.UserResponseDTO;
import com.app.evaljava.model.User;

public interface UserService {
    UserResponseDTO register(UserDTO userDTO);
    LoginResponseDTO login(String username, String password);
    User findByUsername(String username);
    void requestPasswordReset(String emailOrUsername);
    void resetPassword(String token, String newPassword);
    void changePassword(Long userId, String oldPassword, String newPassword);

}
