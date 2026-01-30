package com.app.evaljava.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UserDTO {

    @NotBlank
    private String username;

    @Email
    @NotBlank
    private String email;
    @NotBlank
    private String password;

}
