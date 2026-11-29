package fr.datashare.common;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    void mapsDomainExceptions() {
        assertThat(handler.badRequest(new BadRequestException("bad")).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(handler.unauthorized(new UnauthorizedException("nope")).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(handler.conflict(new ConflictException("dup")).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
        assertThat(handler.tooLarge(new PayloadTooLargeException("big")).getStatusCode())
                .isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE);
        assertThat(handler.tooLarge(new MaxUploadSizeExceededException(1)).getStatusCode())
                .isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE);
        assertThat(handler.unsupported(new UnsupportedMediaException("ext")).getStatusCode())
                .isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        assertThat(handler.notFound(new NotFoundException("404")).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(handler.gone(new GoneException("410")).getStatusCode())
                .isEqualTo(HttpStatus.GONE);

        ApiError body = handler.badRequest(new BadRequestException("msg")).getBody();
        assertThat(body).isNotNull();
        assertThat(body.message()).isEqualTo("msg");
        assertThat(body.status()).isEqualTo(400);
    }
}
