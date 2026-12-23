package fr.datashare.common;

import java.nio.charset.StandardCharsets;

// Am.Yo : BCrypt refuse au-delà de 72 octets, on répond 400 avant de l'appeler
public final class PasswordLimit {

    private static final int BCRYPT_MAX_BYTES = 72;

    private PasswordLimit() {
    }

    public static void check(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new BadRequestException("Le mot de passe est trop long (72 caractères maximum)");
        }
    }
}
