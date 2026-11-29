package fr.datashare.security;

import fr.datashare.common.UnauthorizedException;
import fr.datashare.user.User;
import fr.datashare.user.UserRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Optional;

// Am.Yo : utilisateur connecté à partir du contexte JWT
@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User requireCurrentUser() {
        return findCurrentUser()
                .orElseThrow(() -> new UnauthorizedException("JWT absent, invalide ou expiré"));
    }

    // Am.Yo : vide pour l'upload anonyme (US07)
    public Optional<User> findCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return userRepository.findByEmail(authentication.getName());
    }
}
