import { Component, computed, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { Subscription } from 'rxjs';
import { AccountAnalytics, AnalyticsStreamMessage } from '../../models/analytics.model';
import { AnalyticsService } from '../../services/analytics';

@Component({
  selector: 'app-analytics-dashboard',
  imports: [DatePipe, DecimalPipe],
  templateUrl: './analytics-dashboard.html',
  styleUrl: './analytics-dashboard.css',
})
export class AnalyticsDashboard implements OnInit, OnDestroy {
  private readonly service = inject(AnalyticsService);
  private streamSubscription?: Subscription;

  readonly accounts = signal<AccountAnalytics[]>([]);
  readonly loading = signal(true);
  readonly streamConnected = signal(false);
  readonly error = signal('');

  readonly totalOperations = computed(() =>
    this.accounts().reduce((total, account) => total + account.operationCount, 0),
  );
  readonly totalCredits = computed(() =>
    this.accounts().reduce((total, account) => total + account.totalCredits, 0),
  );
  readonly totalDebits = computed(() =>
    this.accounts().reduce((total, account) => total + account.totalDebits, 0),
  );
  readonly netAmount = computed(() => this.totalCredits() - this.totalDebits());

  ngOnInit(): void {
    this.service.accounts().subscribe({
      next: accounts => {
        this.accounts.set(accounts);
        this.loading.set(false);
      },
      error: error => {
        this.error.set('Impossible de charger les indicateurs (' + error.status + ').');
        this.loading.set(false);
      },
    });

    this.streamSubscription = this.service.stream().subscribe({
      next: message => this.applyMessage(message),
      error: error => {
        this.streamConnected.set(false);
        this.error.set(error.message || 'Accès refusé au flux analytique.');
      },
    });
  }

  ngOnDestroy(): void {
    this.streamSubscription?.unsubscribe();
  }

  barWidth(value: number): number {
    const maximum = Math.max(
      1,
      ...this.accounts().flatMap(account => [account.totalCredits, account.totalDebits]),
    );
    return Math.max(value > 0 ? 2 : 0, Math.min(100, (value / maximum) * 100));
  }

  private applyMessage(message: AnalyticsStreamMessage): void {
    this.streamConnected.set(true);
    this.error.set('');
    if (message.type === 'snapshot') {
      this.accounts.set(message.accounts);
      return;
    }

    this.accounts.update(accounts => {
      const existingIndex = accounts.findIndex(account => account.accountId === message.account.accountId);
      if (existingIndex < 0) return [...accounts, message.account];
      const updated = [...accounts];
      updated[existingIndex] = message.account;
      return updated;
    });
  }
}
