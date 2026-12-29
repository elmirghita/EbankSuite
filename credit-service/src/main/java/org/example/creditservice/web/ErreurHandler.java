package org.example.creditservice.web;

import org.example.creditservice.service.DemandeDejaTraiteeException;
import org.example.creditservice.service.DemandeIntrouvableException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class ErreurHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> invalide(IllegalArgumentException e) {
        return Map.of("error", e.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Map<String, String> interdit(AccessDeniedException e) {
        return Map.of("error", "Accès refusé");
    }

    @ExceptionHandler(DemandeIntrouvableException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> introuvable(DemandeIntrouvableException e) {
        return Map.of("error", e.getMessage());
    }

    @ExceptionHandler(DemandeDejaTraiteeException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> dejaTraitee(DemandeDejaTraiteeException e) {
        return Map.of("error", e.getMessage());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> conflit(OptimisticLockingFailureException e) {
        return Map.of("error", "La demande a été modifiée entre-temps");
    }
}
