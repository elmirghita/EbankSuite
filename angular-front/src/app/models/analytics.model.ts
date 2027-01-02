export interface AccountAnalytics {
  accountId: string;
  operationCount: number;
  totalCredits: number;
  totalDebits: number;
  lastOperationAt: string | null;
}

export interface AccountWindowAnalytics {
  accountId: string;
  windowStart: string;
  windowEnd: string;
  operationCount: number;
  totalCredits: number;
  totalDebits: number;
}

export type AnalyticsStreamMessage =
  | { type: 'snapshot'; accounts: AccountAnalytics[] }
  | { type: 'account'; account: AccountAnalytics };
