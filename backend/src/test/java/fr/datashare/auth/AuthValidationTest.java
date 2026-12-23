package fr.datashare.auth;

import fr.datashare.common.BadRequestException;
import fr.datashare.common.GlobalExceptionHandler;
import fr.datashare.common.PasswordLimit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Am.Yo : messages de validation en français, quelle que soit la langue du navigateur
class AuthValidationTest {

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new AuthController(mock(AuthService.class)))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            u@example.com | abc       | Le mot de passe doit faire au moins 8 caractères
            pas-un-email  | password1 | L'adresse email n'est pas valide
            ''            | password1 | L'email est obligatoire
            """, quoteCharacter = '"')
    void register_returnsFrenchMessage(String email, String password, String expected) throws Exception {
        String value = "''".equals(email) ? "" : email;
        mvc.perform(post("/api/auth/register")
                        .locale(Locale.ENGLISH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + value + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(expected));
    }

    @Test
    void register_unreadableJsonIsBadRequest() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{oops"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Requête invalide. Vérifiez les valeurs envoyées."));
    }

    @Test
    void passwordLimit_countsBytes() {
        assertThatCode(() -> PasswordLimit.check("a".repeat(72))).doesNotThrowAnyException();
        assertThatThrownBy(() -> PasswordLimit.check("é".repeat(37))).isInstanceOf(BadRequestException.class);
    }
}
