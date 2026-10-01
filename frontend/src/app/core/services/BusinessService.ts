import { Service } from '@angular/core';
import { Injectable } from '@angular/core';
import { Observable, of, delay } from 'rxjs';
import { Business } from '../../shared/models/business.model';

const MOCK_BUSINESSES: Business[] = [
  {
    placeId: 'mock-1',
    name: 'Himalayan Brew Cafe',
    address: 'Thamel, Kathmandu',
    rating: 4.5,
    totalReviews: 312,
    reviews: [
      { author: 'Asha', rating: 5, text: 'Great coffee and cozy vibe.', publishedAt: '2026-08-12' },
      { author: 'Ravi', rating: 3, text: 'Good food but slow service.', publishedAt: '2026-07-30' },
    ],
    summary: {
      sentiment: 'positive',
      score: 0.82,
      praises: ['Coffee quality', 'Ambiance'],
      complaints: ['Slow service'],
      generatedAt: '2026-09-30',
    },
  },
  {
    placeId: 'mock-2',
    name: 'Glow Salon & Spa',
    address: 'Lazimpat, Kathmandu',
    rating: 4.1,
    totalReviews: 154,
    reviews: [
      { author: 'Mina', rating: 4, text: 'Friendly staff, nice haircut.', publishedAt: '2026-09-02' },
    ],
    summary: {
      sentiment: 'neutral',
      score: 0.58,
      praises: ['Friendly staff'],
      complaints: ['Pricey', 'Long waits'],
      generatedAt: '2026-09-30',
    },
  },
];

@Injectable({ providedIn: 'root' })
export class BusinessService {
  search(query: string): Observable<Business[]> {
    const q = query.trim().toLowerCase();
    const results = MOCK_BUSINESSES.filter(
      b => b.name.toLowerCase().includes(q) || b.address.toLowerCase().includes(q)
    );
    return of(results).pipe(delay(400));
  }

  getById(placeId: string): Observable<Business | undefined> {
    return of(MOCK_BUSINESSES.find(b => b.placeId === placeId)).pipe(delay(400));
  }
}
