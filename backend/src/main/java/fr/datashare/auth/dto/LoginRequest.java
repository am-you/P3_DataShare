package fr.datashare.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

// Am.Yo : corps de POST /api/auth/login (US04)
public record LoginRequest(
        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "L'adresse email n'est pas valide")
        String email,
        @NotBlank(message = "Le mot de passe est obligatoire")
        String password
) {
}
