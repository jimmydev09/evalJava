package com.app.evaljava.dto;

import com.app.evaljava.model.Role;
import lombok.Data;

@Data
public class LoginResponseDTO {
    private String username;
    private String email;
    private Role role;
    private String message;
    private String token;
}
