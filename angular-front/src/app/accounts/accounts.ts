import {Component, inject} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {AsyncPipe} from '@angular/common';
import {AccountList, RequestStatus} from '../models/account.model';
import {catchError, map, Observable, of} from 'rxjs';
import {LoadingService} from '../services/loading';
import { AuthService } from '../services/auth';
import { appSettings } from '../app.settings';

@Component({
  imports: [
    AsyncPipe
  ],
  selector: 'app-accounts',
  styleUrl: './accounts.css',
  templateUrl: './accounts.html',
})
export class Account {
  private http = inject(HttpClient)
  public loadService = inject(LoadingService)
  private auth = inject(AuthService)
  // Le conseiller voit tous les comptes, le client seulement les siens (le backend vérifie de toute façon)
  private url = this.auth.isConseiller()
    ? `${appSettings.apiUrl}/EBANK-SERVICE/accounts`
    : `${appSettings.apiUrl}/EBANK-SERVICE/accounts/me`;
  accounts$ : Observable<AccountList> = this.http.get<any[]>(this.url).pipe(
    map(resp => ({ accounts: resp, status: RequestStatus.SUCCESS })),
    catchError(err => of({
      status: RequestStatus.ERROR,
      errorMessage: `Erreur ${err.status} : ${err.error?.error ?? err.message}`
    }))
  )
  protected readonly RequestStatus = RequestStatus;
}
