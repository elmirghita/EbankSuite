package org.example.creditservice.service;

public class DemandeIntrouvableException extends RuntimeException {
    public DemandeIntrouvableException(Long id) {
        super("Demande introuvable : " + id);
    }
}
