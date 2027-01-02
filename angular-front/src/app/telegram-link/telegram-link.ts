import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { appSettings } from '../app.settings';

@Component({
  selector: 'app-telegram-link',
  imports: [DatePipe],
  template: `
    <h4>Lier mon Telegram</h4>
    <p>Générez un code, puis envoyez-le au bot. Il est valable 5 minutes et une seule fois.</p>
    <button class="btn btn-primary" (click)="generer()">Générer un code</button>

    @if (code(); as c) {
      <div class="alert alert-success mt-3">
        Envoyez au bot : <strong>/link {{ c.code }}</strong><br>
        Expire à {{ c.expiration | date: 'HH:mm:ss' }}
      </div>
    }
    @if (erreur()) {
      <div class="alert alert-danger mt-3">{{ erreur() }}</div>
    }
  `,
})
export class TelegramLink {
  private http = inject(HttpClient);

  code = signal<{ code: string; expiration: string } | null>(null);
  erreur = signal('');

  generer() {
    this.erreur.set('');
    this.code.set(null);
    this.http
      .post<{ code: string; expiration: string }>(`${appSettings.apiUrl}/EBANK-BOT/api/telegram/link-code`, {})
      .subscribe({
        next: c => this.code.set(c),
        error: e => this.erreur.set(`Erreur ${e.status} : impossible de générer le code.`),
      });
  }
}
