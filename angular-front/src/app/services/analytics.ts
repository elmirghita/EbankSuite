import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { appSettings } from '../app.settings';
import { AuthService } from './auth';
import { AccountAnalytics, AccountWindowAnalytics, AnalyticsStreamMessage } from '../models/analytics.model';

@Injectable({ providedIn: 'root' })
export class AnalyticsService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  private readonly baseUrl = appSettings.apiUrl + '/ANALYTICS-SERVICE/analytics';

  accounts() {
    return this.http.get<AccountAnalytics[]>(this.baseUrl + '/accounts');
  }

  windows(minutes = 5) {
    return this.http.get<AccountWindowAnalytics[]>(this.baseUrl + '/windows', {
      params: { minutes },
    });
  }

  stream(): Observable<AnalyticsStreamMessage> {
    return new Observable<AnalyticsStreamMessage>(observer => {
      let stopped = false;
      let retryTimer: ReturnType<typeof setTimeout> | undefined;
      let controller: AbortController | undefined;

      const connect = async (): Promise<void> => {
        if (stopped) return;
        controller = new AbortController();

        try {
          const token = await this.auth.getValidToken();
          if (!token) throw new Error('Session Keycloak indisponible.');

          const response = await fetch(this.baseUrl + '/stream', {
            headers: {
              Accept: 'text/event-stream',
              Authorization: 'Bearer ' + token,
            },
            signal: controller.signal,
          });

          if (response.status === 401 || response.status === 403) {
            observer.error(new Error('Accès refusé au flux analytique.'));
            return;
          }
          if (!response.ok || !response.body) {
            throw new Error('Connexion au flux analytique impossible.');
          }

          const reader = response.body.getReader();
          const decoder = new TextDecoder();
          let buffer = '';

          while (!stopped) {
            const { done, value } = await reader.read();
            if (done) break;

            buffer += decoder.decode(value, { stream: true }).replace(/\r\n/g, '\n');
            let boundary = buffer.indexOf('\n\n');
            while (boundary >= 0) {
              const frame = buffer.slice(0, boundary);
              buffer = buffer.slice(boundary + 2);
              this.dispatchFrame(frame, observer);
              boundary = buffer.indexOf('\n\n');
            }
          }
        } catch (error) {
          if (!stopped && !observer.closed) {
            console.warn('Flux analytique interrompu, reconnexion en cours.', error);
          }
        } finally {
          if (!stopped && !observer.closed) {
            retryTimer = setTimeout(() => void connect(), 1000);
          }
        }
      };

      void connect();
      return () => {
        stopped = true;
        if (retryTimer) clearTimeout(retryTimer);
        controller?.abort();
      };
    });
  }

  private dispatchFrame(frame: string, observer: { next: (value: AnalyticsStreamMessage) => void; error: (error: Error) => void }): void {
    const lines = frame.split('\n');
    const eventName = lines.find(line => line.startsWith('event:'))?.slice(6).trim() ?? 'message';
    const data = lines
      .filter(line => line.startsWith('data:'))
      .map(line => line.slice(5).trimStart())
      .join('\n');
    if (!data) return;

    try {
      const value = JSON.parse(data) as AccountAnalytics | AccountAnalytics[];
      if (eventName === 'snapshot' && Array.isArray(value)) {
        observer.next({ type: 'snapshot', accounts: value });
      } else if (eventName === 'account-update' && !Array.isArray(value)) {
        observer.next({ type: 'account', account: value });
      }
    } catch {
      observer.error(new Error('Le serveur a envoyé un événement analytique invalide.'));
    }
  }
}
