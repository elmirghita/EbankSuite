import { Component, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CreditService } from '../services/credit';
import { Stats } from '../models/credit.model';

@Component({
  selector: 'app-dashboard',
  imports: [FormsModule, DecimalPipe],
  templateUrl: './dashboard.html',
})
export class Dashboard {
  private service = inject(CreditService);

  stats = signal<Stats | null>(null);
  erreur = signal('');
  du = '';
  au = '';

  constructor() {
    this.charger();
  }

  charger() {
    this.erreur.set('');
    this.service.stats(this.du, this.au).subscribe({
      next: s => this.stats.set(s),
      error: e => this.erreur.set(`Erreur ${e.status} : ${e.statusText}`),
    });
  }
}
