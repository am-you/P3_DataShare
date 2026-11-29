package fr.datashare.security;

import fr.datashare.user.User;
import fr.datashare.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatabaseUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    private DatabaseUserDetailsService service;

    @BeforeEach
    void setUp() {
        service = new DatabaseUserDetailsService(userRepository);
    }

    @Test
    void loadUserByUsername_mapsEntity() {
        User user = new User(UUID.randomUUID(), "u@example.com", "BCRYPT", Instant.now());
        when(userRepository.findByEmail("u@example.com")).thenReturn(Optional.of(user));

        UserDetails details = service.loadUserByUsername("u@example.com");

        assertThat(details.getUsername()).isEqualTo("u@example.com");
        assertThat(details.getPassword()).isEqualTo("BCRYPT");
    }

    @Test
    void loadUserByUsername_unknown() {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("missing@example.com"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
