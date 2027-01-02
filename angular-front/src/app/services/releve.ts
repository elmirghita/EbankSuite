import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { appSettings } from '../app.settings';
import { JobResult, Releve } from '../models/releve.model';

@Injectable({ providedIn: 'root' })
export class ReleveService {
  private http = inject(HttpClient);
  private base = `${appSettings.apiUrl}/RELEVES-SERVICE/releves`;

  /** Client : ses propres relevés */
  mesReleves() {
    return this.http.get<Releve[]>(`${this.base}/me`);
  }

  /** Conseiller : tous les relevés d'un mois */
  relevesDuMois(mois: string) {
    return this.http.get<Releve[]>(this.base, { params: { mois } });
  }

  /** Conseiller : lancement manuel du batch Spring Batch */
  lancerBatch(mois: string) {
    return this.http.post<JobResult>(`${this.base}/start-job`, null, { params: { mois } });
  }

  /** Téléchargement du PDF (blob + en-têtes pour récupérer le nom du fichier) */
  telechargerPdf(id: number) {
    return this.http.get(`${this.base}/${id}/pdf`, { responseType: 'blob', observe: 'response' });
  }
}
