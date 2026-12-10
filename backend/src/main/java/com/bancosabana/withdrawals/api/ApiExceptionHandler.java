package com.bancosabana.withdrawals.api;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ServerWebInputException;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ApiError> handleApi(ApiException exception) {
        return ResponseEntity.status(exception.status())
                .body(new ApiError(exception.code(), exception.getMessage(), exception.fields()));
    }

    @ExceptionHandler(ServerWebInputException.class)
    ResponseEntity<ApiError> handleInput(ServerWebInputException exception) {
        return ResponseEntity.badRequest()
                .body(new ApiError("DATOS_INVALIDOS", "La solicitud no tiene un formato válido", List.of(
                        new FieldIssue("solicitud", "El cuerpo o los parámetros no son válidos")
                )));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> handleUnexpected(Exception exception) {
        LOGGER.error("solicitud fallida tipo={}", exception.getClass().getSimpleName());
        return ResponseEntity.internalServerError()
                .body(new ApiError("ERROR_INTERNO", "No fue posible completar la solicitud", List.of()));
    }
}
