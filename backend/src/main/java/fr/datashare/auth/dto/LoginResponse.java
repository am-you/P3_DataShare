package fr.datashare.auth.dto;

// Am.Yo : JWT renvoyé à la connexion (+ email pour l’UI Mon espace)
public record LoginResponse(String token, long expiresIn, String email) {
}
