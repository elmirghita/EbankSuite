export interface LigneReleve {
  id?: number;
  operationId?: number;
  operationDate?: string;
  amount?: number;
  type?: string;
  description?: string;
}

export interface Releve {
  id?: number;
  accountId?: string;
  customerId?: number;
  accountType?: string;
  mois?: string;
  soldeOuverture?: number;
  totalCredits?: number;
  totalDebits?: number;
  soldeCloture?: number;
  nombreOperations?: number;
  dateGeneration?: string;
  lignes?: LigneReleve[];
}

export interface JobResult {
  job: string;
  executionId: number;
  status: string;
  mois: string;
}
