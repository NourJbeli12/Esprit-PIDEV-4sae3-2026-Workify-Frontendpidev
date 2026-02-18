import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { MyOffer } from '../models/my-offer.model';

@Injectable({
  providedIn: 'root',
})
export class OffersService {
  private apiUrl = 'http://localhost:8082/api/offers';

  constructor(private http: HttpClient) {}

  // Get all offers
  getAllOffers(): Observable<MyOffer[]> {
    return this.http.get<MyOffer[]>(this.apiUrl);
  }

  // Get offer by ID
  getOfferById(id: number): Observable<MyOffer> {
    return this.http.get<MyOffer>(`${this.apiUrl}/${id}`);
  }

  // Get offers by freelancer ID
  getOffersByFreelancer(freelancerId: number): Observable<MyOffer[]> {
    return this.http.get<MyOffer[]>(
      `${this.apiUrl}/freelancer/${freelancerId}`,
    );
  }

  // Get offers by project ID
  getOffersByProject(projectId: number): Observable<MyOffer[]> {
    return this.http.get<MyOffer[]>(`${this.apiUrl}/project/${projectId}`);
  }

  // Create a new offer
  createOffer(offer: MyOffer): Observable<MyOffer> {
    return this.http.post<MyOffer>(this.apiUrl, offer);
  }

  // Update an offer
  updateOffer(id: number, offer: MyOffer): Observable<MyOffer> {
    return this.http.put<MyOffer>(`${this.apiUrl}/${id}`, offer);
  }

  // Delete an offer
  deleteOffer(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }

  // Accept an offer
  acceptOffer(id: number): Observable<MyOffer> {
    return this.http.put<MyOffer>(`${this.apiUrl}/${id}/accept`, {});
  }

  // Reject an offer
  rejectOffer(id: number): Observable<MyOffer> {
    return this.http.put<MyOffer>(`${this.apiUrl}/${id}/reject`, {});
  }
  // Create offer for a specific project
createOfferForProject(projectId: number, offer: MyOffer): Observable<MyOffer> {
  return this.http.post<MyOffer>(`${this.apiUrl}/${projectId}/offers`, offer);
}




}
