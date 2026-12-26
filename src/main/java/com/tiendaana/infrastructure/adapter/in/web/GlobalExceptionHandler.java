package com.tiendaana.infrastructure.adapter.in.web;

import com.tiendaana.domain.exception.AuthenticationFailedException;
import com.tiendaana.domain.exception.CategoryNotFoundException;
import com.tiendaana.domain.exception.ConflictException;
import com.tiendaana.domain.exception.ImageStorageException;
import com.tiendaana.domain.exception.InvalidDomainValueException;
import com.tiendaana.domain.exception.InvalidImageException;
import com.tiendaana.domain.exception.ProductNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String INVALID_PARAMETERS_TITLE = "Parámetros inválidos";
    private static final String INVALID_PARAMETERS_DETAIL = "Uno o más parámetros de la solicitud no son válidos";
    private static final String INVALID_BODY_TITLE = "Datos inválidos";
    private static final String INVALID_BODY_DETAIL = "Uno o más campos de la solicitud no son válidos";
    private static final String ERRORS_PROPERTY = "errors";

    @ExceptionHandler(ProductNotFoundException.class)
    ProblemDetail handleProductNotFound(ProductNotFoundException exception, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, "Producto no encontrado", exception.getMessage(), request);
    }

    @ExceptionHandler(CategoryNotFoundException.class)
    ProblemDetail handleCategoryNotFound(CategoryNotFoundException exception, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, "Categoría no encontrada", exception.getMessage(), request);
    }

    @ExceptionHandler(InvalidDomainValueException.class)
    ProblemDetail handleInvalidDomainValue(InvalidDomainValueException exception, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, INVALID_BODY_TITLE, exception.getMessage(), request);
    }

    @ExceptionHandler(InvalidImageException.class)
    ProblemDetail handleInvalidImage(InvalidImageException exception, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "Imagen inválida", exception.getMessage(), request);
    }

    @ExceptionHandler(ImageStorageException.class)
    ProblemDetail handleImageStorage(ImageStorageException exception, HttpServletRequest request) {
        HttpStatus status = switch (exception.reason()) {
            case NOT_CONFIGURED, QUOTA_EXCEEDED -> HttpStatus.SERVICE_UNAVAILABLE;
            case UNAUTHORIZED, UNAVAILABLE -> HttpStatus.BAD_GATEWAY;
        };
        return problem(status, "Almacenamiento de imágenes no disponible", exception.getMessage(), request);
    }

    @ExceptionHandler(ConflictException.class)
    ProblemDetail handleConflict(ConflictException exception, HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, "Conflicto", exception.getMessage(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleDataIntegrity(DataIntegrityViolationException exception, HttpServletRequest request) {
        log.warn("Violación de integridad de datos", exception);
        return problem(HttpStatus.CONFLICT, "Conflicto",
                "La operación entra en conflicto con datos existentes", request);
    }

    @ExceptionHandler(AuthenticationFailedException.class)
    ResponseEntity<ProblemDetail> handleAuthenticationFailed(
            AuthenticationFailedException exception, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .body(problem(HttpStatus.UNAUTHORIZED, "No autenticado", exception.getMessage(), request));
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception exception, HttpServletRequest request) {
        log.error("Error no controlado", exception);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno",
                "Ocurrió un error inesperado. Inténtalo de nuevo más tarde.", request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<String> errors = exception.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> "%s: %s".formatted(
                                result.getMethodParameter().getParameterName(), error.getDefaultMessage())))
                .toList();
        return invalid(exception, INVALID_PARAMETERS_TITLE, INVALID_PARAMETERS_DETAIL, errors, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<String> errors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> "%s: %s".formatted(error.getField(), error.getDefaultMessage()))
                .sorted()
                .toList();
        return invalid(exception, INVALID_BODY_TITLE, INVALID_BODY_DETAIL, errors, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(
            MaxUploadSizeExceededException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONTENT_TOO_LARGE, "El archivo supera el tamaño máximo permitido");
        problem.setTitle("Archivo demasiado grande");
        problem.setInstance(instanceOf(request));
        return handleExceptionInternal(exception, problem, headers, HttpStatus.CONTENT_TOO_LARGE, request);
    }

    @Override
    protected ResponseEntity<Object> handleMissingServletRequestPart(
            MissingServletRequestPartException exception, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        return invalid(exception, INVALID_BODY_TITLE, INVALID_BODY_DETAIL,
                List.of("%s: es obligatorio".formatted(exception.getRequestPartName())), headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return invalid(exception, "Cuerpo inválido", "El cuerpo de la solicitud no es un JSON válido o tiene tipos "
                + "incorrectos", List.of(), headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<String> errors = List.of("%s: valor inválido".formatted(exception.getPropertyName()));
        return invalid(exception, INVALID_PARAMETERS_TITLE, INVALID_PARAMETERS_DETAIL, errors, headers, status, request);
    }

    private ResponseEntity<Object> invalid(
            Exception exception, String title, String detail, List<String> errors, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problem.setTitle(title);
        problem.setProperty(ERRORS_PROPERTY, errors);
        problem.setInstance(instanceOf(request));
        return handleExceptionInternal(exception, problem, headers, status, request);
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setInstance(URI.create(request.getRequestURI()));
        return problem;
    }

    private static URI instanceOf(WebRequest request) {
        return URI.create(((ServletWebRequest) request).getRequest().getRequestURI());
    }
}
