package fr.datashare.security;

import fr.datashare.common.UnauthorizedException;
import fr.datashare.user.User;
import fr.datashare.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CurrentUserServiceTest {

    @Mock
    private UserRepository userRepository;

    private CurrentUserService currentUserService;
    private User user;

    @BeforeEach
    void setUp() {
        currentUserService = new CurrentUserService(userRepository);
        user = new User(UUID.randomUUID(), "u@example.com", "hash", Instant.now());
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void findCurrentUser_emptyWhenAnonymousOrMissing() {
        assertThat(currentUserService.findCurrentUser()).isEmpty();

        SecurityContextHolder.getContext().setAuthentication(
                new AnonymousAuthenticationToken("key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));
        assertThat(currentUserService.findCurrentUser()).isEmpty();
    }

    @Test
    void findAndRequire_currentUser() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("u@example.com", "n/a", List.of()));
        when(userRepository.findByEmail("u@example.com")).thenReturn(Optional.of(user));

        assertThat(currentUserService.findCurrentUser()).contains(user);
        assertThat(currentUserService.requireCurrentUser()).isEqualTo(user);
    }

    @Test
    void require_throwsWhenMissing() {
        assertThatThrownBy(() -> currentUserService.requireCurrentUser())
                .isInstanceOf(UnauthorizedException.class);
    }
}
