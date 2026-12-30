import { Component, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { CreditService } from '../services/credit';
import { AuthService } from '../services/auth';
import { DemandeCredit, Statut } from '../models/credit.model';

@Component({
  selector: 'app-credits',
  imports: [FormsModule, DatePipe, DecimalPipe],
  templateUrl: './credits.html',
})
export class Credits {
  private service = inject(CreditService);
  auth = inject(AuthService);

  demandes = signal<DemandeCredit[]>([]);
  message = signal('');
  erreur = signal('');

  montant: number | null = null;
  dureeMois: number | null = null;
  motifs: Record<number, string> = {};

  constructor() {
    this.charger();
  }

  charger() {
    const source = this.auth.isConseiller() ? this.service.toutes() : this.service.mesDemandes();
    source.subscribe({
      next: liste => this.demandes.set(liste),
      error: e => this.afficherErreur(e),
    });
  }

  deposer() {
    this.message.set('');
    this.erreur.set('');
    if (!this.montant || !this.dureeMois) {
      this.erreur.set('Saisissez le montant et la durée.');
      return;
    }
    if (!confirm(`Confirmer la demande de ${this.montant} sur ${this.dureeMois} mois ?`)) return;

    this.service.deposer(this.montant, this.dureeMois).subscribe({
      next: d => {
        this.message.set(`Demande enregistrée. Référence : ${d.reference}`);
        this.montant = this.dureeMois = null;
        this.charger();
      },
      error: e => this.afficherErreur(e),
    });
  }

  decider(demande: DemandeCredit, decision: Statut) {
    this.message.set('');
    this.erreur.set('');
    const motif = this.motifs[demande.id]?.trim();
    if (!motif) {
      this.erreur.set('Le motif est obligatoire.');
      return;
    }
    this.service.decider(demande.id, decision, motif).subscribe({
      next: () => {
        this.message.set(`Demande ${demande.reference} traitée.`);
        this.charger();
      },
      error: e => this.afficherErreur(e),
    });
  }

  private afficherErreur(e: HttpErrorResponse) {
    this.erreur.set(e.error?.error ?? `Erreur ${e.status} : ${e.statusText}`);
  }
}
