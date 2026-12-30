package org.example.creditservice.service;

public class DemandeDejaTraiteeException extends RuntimeException {
    public DemandeDejaTraiteeException(String reference) {
        super("La demande " + reference + " est déjà traitée");
    }
}
