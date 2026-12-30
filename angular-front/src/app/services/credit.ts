import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { appSettings } from '../app.settings';
import { DemandeCredit, Statut } from '../models/credit.model';

@Injectable({ providedIn: 'root' })
export class CreditService {
  private http = inject(HttpClient);
  private url = `${appSettings.apiUrl}/CREDIT-SERVICE/credits`;

  deposer(montant: number, dureeMois: number) {
    return this.http.post<DemandeCredit>(this.url, { montant, dureeMois });
  }

  mesDemandes() {
    return this.http.get<DemandeCredit[]>(`${this.url}/mes-demandes`);
  }

  toutes() {
    return this.http.get<DemandeCredit[]>(this.url);
  }

  decider(id: number, decision: Statut, motif: string) {
    return this.http.patch<DemandeCredit>(`${this.url}/${id}/decision`, { decision, motif });
  }
}
