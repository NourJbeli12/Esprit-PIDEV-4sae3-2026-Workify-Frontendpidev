export interface MyOffer {
  id?: number;
  projectId: number;
  freelancerId: number;
  price: number | null;
  duration: number | null; // Duration in days
  message: string;
  createdAt?: string;
  status?: 'PENDING' | 'ACCEPTED' | 'REJECTED';
}

export enum OfferStatus {
  PENDING = 'PENDING',
  ACCEPTED = 'ACCEPTED',
  REJECTED = 'REJECTED',
}
