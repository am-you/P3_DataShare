package fr.datashare.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Am.Yo : corps de POST /api/auth/register (US03)
public record RegisterRequest(
        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "L'adresse email n'est pas valide")
        String email,
        @NotBlank(message = "Le mot de passe est obligatoire")
        @Size(min = 8, message = "Le mot de passe doit faire au moins 8 caractères")
        String password
) {
}
