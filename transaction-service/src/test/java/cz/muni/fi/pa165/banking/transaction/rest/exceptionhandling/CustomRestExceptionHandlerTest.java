package cz.muni.fi.pa165.banking.transaction.rest.exceptionhandling;

import cz.muni.fi.pa165.banking.transaction.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class CustomRestExceptionHandlerTest {

    private CustomRestExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new CustomRestExceptionHandler();
    }

    @Test
    void handleResourceNotFound_returns404WithMessage() {
        ResponseEntity<Object> response = handler.handleResourceNotFound(
                new ResourceNotFoundException("Transaction not found with id: 99"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(((Map<?, ?>) response.getBody()).get("message"))
                .isEqualTo("Transaction not found with id: 99");
    }

    @Test
    void handleIllegalArgument_returns400WithMessage() {
        ResponseEntity<Object> response = handler.handleIllegalArgument(
                new IllegalArgumentException("Source and destination must differ"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(((Map<?, ?>) response.getBody()).get("message"))
                .isEqualTo("Source and destination must differ");
    }

    @Test
    void handleHttpMessageNotReadable_returns400WithDescriptiveMessage() {
        Throwable cause = new IllegalStateException("Unexpected character ('a')");
        HttpInputMessage message = mock(HttpInputMessage.class);
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException(
                "JSON parse error", cause, message);

        ResponseEntity<Object> response = handler.handleUnreadableBody(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(((Map<?, ?>) response.getBody()).get("message").toString())
                .startsWith("Malformed request body:");
    }

    @Test
    void handleHttpMediaTypeNotSupported_returns415() {
        ResponseEntity<Object> response = handler.handleUnsupportedMediaType(
                new HttpMediaTypeNotSupportedException(MediaType.TEXT_PLAIN, java.util.List.of(MediaType.APPLICATION_JSON)));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @Test
    void handleMethodArgumentTypeMismatch_returns400() throws Exception {
        Method method = Sample.class.getMethod("sample", Long.class);
        MethodParameter parameter = new MethodParameter(method, 0);
        MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                "abc", Long.class, "id", parameter, new IllegalArgumentException());

        ResponseEntity<Object> response = handler.handleArgumentTypeMismatch(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(((Map<?, ?>) response.getBody()).get("message").toString())
                .contains("Invalid value for parameter 'id'");
    }

    @Test
    void handleValidationExceptions_returns400WithFieldErrors() throws Exception {
        Method method = Sample.class.getMethod("sample", Long.class);
        MethodParameter parameter = new MethodParameter(method, 0);
        // BeanPropertyBindingResult requires the target bean to expose the field
        // we reject — use a tiny holder rather than a bare Object.
        Holder target = new Holder();
        target.setAmount(BigDecimal.ZERO);
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(target, "request");
        bindingResult.rejectValue("amount", "Positive", "must be positive");
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parameter, bindingResult);

        ResponseEntity<Object> response = handler.handleValidationExceptions(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertThat(body.get("message")).isEqualTo("Validation failed");
        Map<?, ?> errors = (Map<?, ?>) body.get("errors");
        assertThat(errors.get("amount")).isEqualTo("must be positive");
    }

    @Test
    void handleRuntimeException_returns500WithMessage() {
        ResponseEntity<Object> response = handler.handleRuntimeException(
                new RuntimeException("unexpected"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(((Map<?, ?>) response.getBody()).get("message")).isEqualTo("unexpected");
    }

    static class Sample {
        public void sample(Long id) {}
    }

    static class Holder {
        private BigDecimal amount;

        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }
    }
}
