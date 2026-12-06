package com.parcelflow.dispatch.exception;

import java.util.List;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler({
        DispatchNotFoundException.class,
        PartnerNotFoundException.class,
        IdentityUserNotFoundException.class,
        DispatchShipmentNotFoundException.class
    })
    ProblemDetail handleNotFound(RuntimeException exception) {
        return problem(HttpStatus.NOT_FOUND, "Resource not found", exception.getMessage());
    }

    @ExceptionHandler(InvalidDeliveryPartnerException.class)
    ProblemDetail handleInvalidPartner(InvalidDeliveryPartnerException exception) {
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid delivery partner", exception.getMessage());
    }

    @ExceptionHandler({
        DispatchConflictException.class,
        DataIntegrityViolationException.class,
        OptimisticLockingFailureException.class
    })
    ProblemDetail handleConflict(Exception exception) {
        return problem(HttpStatus.CONFLICT, "Dispatch conflict", "The requested change conflicts with current state");
    }

    @ExceptionHandler(DownstreamServiceException.class)
    ProblemDetail handleDownstreamFailure(DownstreamServiceException exception) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Dependent service unavailable", exception.getMessage());
    }

    @ExceptionHandler(InvalidIdentityTokenException.class)
    ProblemDetail handleInvalidToken(InvalidIdentityTokenException exception) {
        return problem(HttpStatus.UNAUTHORIZED, "Invalid access token", exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidation(MethodArgumentNotValidException exception) {
        ProblemDetail detail = problem(HttpStatus.BAD_REQUEST, "Invalid request", "Request validation failed");
        List<Map<String, String>> errors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> Map.of(
                        "field", error.getField(),
                        "message", error.getDefaultMessage() == null ? "Invalid value" : error.getDefaultMessage()))
                .toList();
        detail.setProperty("errors", errors);
        return detail;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail handleUnreadableRequest(HttpMessageNotReadableException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid request", "Request body is missing or malformed");
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
