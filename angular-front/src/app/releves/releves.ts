import { Component, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ReleveService } from '../services/releve';
import { AuthService } from '../services/auth';
import { LoadingService } from '../services/loading';
import { JobResult, Releve } from '../models/releve.model';

function moisPrecedent(): string {
  const d = new Date();
  d.setDate(1);
  d.setMonth(d.getMonth() - 1);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
}

@Component({
  selector: 'app-releves',
  imports: [DecimalPipe],
  templateUrl: './releves.html',
  styleUrl: './releves.css',
})
export class Releves {
  private releveService = inject(ReleveService);
  public auth = inject(AuthService);
  public loadService = inject(LoadingService);

  mois = signal(moisPrecedent());
  releves = signal<Releve[]>([]);
  resultat = signal<JobResult | null>(null);
  erreur = signal<string | null>(null);

  constructor() {
    this.charger();
  }

  /** Conseiller : relevés du mois choisi. Client : ses relevés. */
  charger() {
    this.erreur.set(null);
    const requete = this.auth.isConseiller()
      ? this.releveService.relevesDuMois(this.mois())
      : this.releveService.mesReleves();
    requete.subscribe({
      next: r => this.releves.set(r),
      error: e => this.erreur.set(this.message(e)),
    });
  }

  changerMois(valeur: string) {
    this.mois.set(valeur);
    this.resultat.set(null);
    this.charger();
  }

  lancerBatch() {
    this.resultat.set(null);
    this.erreur.set(null);
    this.releveService.lancerBatch(this.mois()).subscribe({
      next: r => { this.resultat.set(r); this.charger(); },
      error: e => this.erreur.set(this.message(e)),
    });
  }

  telecharger(r: Releve) {
    this.releveService.telechargerPdf(r.id!).subscribe({
      next: resp => {
        const nom = resp.headers.get('Content-Disposition')?.match(/filename="(.+)"/)?.[1]
          ?? `releve-${r.mois}-${r.id}.pdf`;
        const url = URL.createObjectURL(resp.body!);
        const a = document.createElement('a');
        a.href = url;
        a.download = nom;
        a.click();
        URL.revokeObjectURL(url);
      },
      error: e => this.erreur.set(this.message(e)),
    });
  }

  private message(e: HttpErrorResponse): string {
    if (e.status === 403) return 'Accès refusé (403)';
    if (e.status === 401) return 'Session expirée, reconnectez-vous (401)';
    return `Erreur ${e.status} : ${e.error?.error ?? e.message}`;
  }
}
