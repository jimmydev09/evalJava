package com.app.evaljava.service.impl;

import com.app.evaljava.dto.LoginResponseDTO;
import com.app.evaljava.dto.UserDTO;
import com.app.evaljava.dto.UserResponseDTO;
import com.app.evaljava.model.PasswordResetToken;
import com.app.evaljava.model.Role;
import com.app.evaljava.model.User;
import com.app.evaljava.repository.PasswordResetTokenRepository;
import com.app.evaljava.repository.UserRepository;
import com.app.evaljava.security.JwtUtils;
import com.app.evaljava.service.MailService;
import com.app.evaljava.service.interfaces.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final JwtUtils jwtUtils;
    private final BCryptPasswordEncoder passwordEncoder;
    private final MailService mailService;

    @Value("${app.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    @Value("${app.reset.expiration-min:30}")
    private long expirationMin;

    @Autowired
    public UserServiceImpl(UserRepository userRepository,PasswordResetTokenRepository tokenRepository,  JwtUtils jwtUtils, MailService mailService) {
        this.userRepository = userRepository;
        this.jwtUtils = jwtUtils;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
        this.mailService = mailService;
    }

    @Override
    public UserResponseDTO register(UserDTO userDTO) {
        if (userRepository.findByUsername(userDTO.getUsername()).isPresent() ||
                userRepository.findByEmail(userDTO.getEmail()).isPresent()) {
            throw new RuntimeException("El nombre de usuario o correo ya están registrados");
        }

        String hashedPassword = passwordEncoder.encode(userDTO.getPassword());


        User user = new User(
                userDTO.getUsername(),
                userDTO.getEmail(),
                hashedPassword,
                Role.STUDENT
        );

        User savedUser = userRepository.save(user);

        UserResponseDTO response = new UserResponseDTO();
        response.setId(savedUser.getId());
        response.setUsername(savedUser.getUsername());
        response.setEmail(savedUser.getEmail());
        response.setRole(savedUser.getRole());

        return response;
    }

    @Override
    public LoginResponseDTO login(String username, String password) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("Contraseña incorrecta");
        }

        String token = jwtUtils.generateToken(user.getUsername());

        LoginResponseDTO response = new LoginResponseDTO();
        response.setUsername(user.getUsername());
        response.setEmail(user.getEmail());
        response.setRole(user.getRole());
        response.setMessage("Inicio de sesión exitoso");
        response.setToken(token);

        return response;
    }

    @Override
    public User findByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
    }
    @Override
    public void requestPasswordReset(String emailOrUsername) {
        Optional<User> opt = userRepository.findByUsername(emailOrUsername);
        if (opt.isEmpty()) {
            opt = userRepository.findByEmail(emailOrUsername);
        }


        if (opt.isPresent()) {
            User u = opt.get();
            PasswordResetToken t = new PasswordResetToken();
            t.setToken(UUID.randomUUID().toString());
            t.setUser(u);
            t.setExpiresAt(Instant.now().plus(expirationMin, ChronoUnit.MINUTES));
            t.setUsed(false);
            tokenRepository.save(t);

            String link = frontendUrl + "/reset-password?token=" + t.getToken();
            String body = "Hola " + u.getUsername() + ",\n\n" +
                    "Solicitaste restablecer tu contraseña. Haz clic en el enlace:\n" +
                    link + "\n\n" +
                    "Este enlace expira en " + expirationMin + " minutos.\n\n" +
                    "Si no fuiste tú, ignora este mensaje.";
            mailService.send(u.getEmail(), "Restablecer contraseña", body);
        }
    }

    @Override
    public void resetPassword(String token, String newPassword) {
        PasswordResetToken t = tokenRepository.findByToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token inválido"));

        if (t.isUsed() || t.getExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token expirado o utilizado");
        }

        User u = t.getUser();
        u.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(u);

        t.setUsed(true);
        tokenRepository.save(t);
    }

    @Override
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User u = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        if (!passwordEncoder.matches(oldPassword, u.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contraseña actual incorrecta");
        }

        u.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(u);
    }

}
