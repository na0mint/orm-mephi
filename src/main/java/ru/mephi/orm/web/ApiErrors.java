package ru.mephi.orm.web;

import jakarta.validation.ConstraintViolationException;
import java.util.Comparator;
import java.util.Objects;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import ru.mephi.orm.service.ApiException;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiErrors {
    private static final Logger log = LoggerFactory.getLogger(ApiErrors.class);

    @ExceptionHandler(ApiException.class)
    ProblemDetail application(ApiException error) {
        return ProblemDetail.forStatusAndDetail(error.status(), error.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validation(MethodArgumentNotValidException error) {
        return validation(error.getBindingResult().getFieldErrors().stream().map(ApiErrors::fieldError));
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ProblemDetail validation(HandlerMethodValidationException error) {
        var fields = error.getBeanResults().stream().flatMap(result -> result.getFieldErrors().stream())
                .map(ApiErrors::fieldError);
        var parameters = error.getValueResults().stream().flatMap(result -> result.getResolvableErrors().stream()
                .map(message -> new InvalidField(
                        Objects.requireNonNullElse(result.getMethodParameter().getParameterName(), "parameter"),
                        message.getDefaultMessage())));
        return validation(Stream.concat(fields, parameters));
    }

    private static InvalidField fieldError(FieldError error) {
        return new InvalidField(error.getField(), error.getDefaultMessage());
    }

    private static ProblemDetail validation(Stream<InvalidField> errors) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Check the highlighted fields");
        problem.setProperty("errors", errors.sorted(Comparator.comparing(InvalidField::field)).toList());
        return problem;
    }

    private record InvalidField(String field, String message) {
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, ConstraintViolationException.class})
    ProblemDetail invalidInput(Exception error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Check the request format and value ranges");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail integrity(DataIntegrityViolationException error) {
        log.debug("A database constraint rejected the operation ({})", error.getMostSpecificCause().getClass().getName());
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "This record already exists or is referenced by other records");
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    ProblemDetail simultaneousWrite(PessimisticLockingFailureException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "A concurrent operation changed the resource. Retry.");
    }
}
