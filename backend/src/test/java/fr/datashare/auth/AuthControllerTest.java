package fr.datashare.auth;

import fr.datashare.auth.dto.LoginRequest;
import fr.datashare.auth.dto.LoginResponse;
import fr.datashare.auth.dto.RegisterRequest;
import fr.datashare.auth.dto.UserResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    private AuthController controller;

    @BeforeEach
    void setUp() {
        controller = new AuthController(authService);
    }

    @Test
    void registerAndLogin_delegate() {
        RegisterRequest register = new RegisterRequest("u@example.com", "secret12");
        LoginRequest login = new LoginRequest("u@example.com", "secret12");
        UserResponse user = new UserResponse(UUID.randomUUID(), "u@example.com", java.time.Instant.now());
        LoginResponse tokens = new LoginResponse("jwt", 3600, "u@example.com");

        when(authService.register(register)).thenReturn(user);
        when(authService.login(login)).thenReturn(tokens);

        assertThat(controller.register(register).email()).isEqualTo("u@example.com");
        assertThat(controller.login(login).token()).isEqualTo("jwt");
    }
}
