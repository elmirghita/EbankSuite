export type Statut = 'EN_ATTENTE' | 'ACCEPTEE' | 'REFUSEE';

export interface DemandeCredit {
  id: number;
  reference: string;
  clientNom: string;
  montant: number;
  dureeMois: number;
  canal: 'ANGULAR' | 'TELEGRAM';
  statut: Statut;
  motif: string | null;
  dateDepot: string;
}

export interface Stats {
  enAttente: number;
  acceptees: number;
  refusees: number;
  delaiMoyenHeures: number;
}
