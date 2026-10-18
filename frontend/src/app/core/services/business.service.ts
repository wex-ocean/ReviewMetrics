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
    ratingBreakdown: {
      5: 195,
      4: 82,
      3: 20,
      2: 10,
      1: 5,
    },
    trend: [
      { date: '2026-04', rating: 4.2 },
      { date: '2026-05', rating: 4.3 },
      { date: '2026-06', rating: 4.4 },
      { date: '2026-07', rating: 4.3 },
      { date: '2026-08', rating: 4.6 },
      { date: '2026-09', rating: 4.5 },
    ],
    reviews: [
      { author: 'Asha Sharma', rating: 5, text: 'Great coffee and cozy vibe. Their pour-over is hands down the best in Thamel!', publishedAt: '2026-09-18' },
      { author: 'Ravi Thapa', rating: 3, text: 'Good food and artisanal brew, but service was a bit slow during peak hours.', publishedAt: '2026-09-10' },
      { author: 'Elena Rostova', rating: 5, text: 'Wonderful atmosphere for remote work. Fast Wi-Fi, great pastry, and polite staff.', publishedAt: '2026-08-28' },
      { author: 'Bikash Adhikari', rating: 4, text: 'Loved the Himalayan roast espresso. Price is slightly on the higher side.', publishedAt: '2026-08-14' },
      { author: 'Sunil Shrestha', rating: 4, text: 'Outdoor seating is lovely. Great place to catch up with friends over iced lattes.', publishedAt: '2026-07-30' },
    ],
    summary: {
      sentiment: 'positive',
      score: 0.82,
      praises: ['Coffee quality & variety', 'Cozy ambiance for remote work', 'Friendly and polite staff'],
      complaints: ['Slow service during rush hours', 'Higher price point than local cafes'],
      generatedAt: '2026-09-30',
    },
  },
  {
    placeId: 'mock-2',
    name: 'Glow Salon & Spa',
    address: 'Lazimpat, Kathmandu',
    rating: 4.1,
    totalReviews: 154,
    ratingBreakdown: {
      5: 80,
      4: 42,
      3: 18,
      2: 9,
      1: 5,
    },
    trend: [
      { date: '2026-04', rating: 3.8 },
      { date: '2026-05', rating: 3.9 },
      { date: '2026-06', rating: 4.0 },
      { date: '2026-07', rating: 4.2 },
      { date: '2026-08', rating: 4.1 },
      { date: '2026-09', rating: 4.1 },
    ],
    reviews: [
      { author: 'Mina Karki', rating: 4, text: 'Friendly staff and very clean styling stations. Loved the haircut and organic wash.', publishedAt: '2026-09-22' },
      { author: 'Pooja Pandey', rating: 5, text: 'Top-tier spa massage and facial. Relaxing environment and soothing music.', publishedAt: '2026-09-05' },
      { author: 'Sita Gurung', rating: 3, text: 'Skilled stylists, but booking an appointment was difficult and had a 20-minute wait.', publishedAt: '2026-08-19' },
      { author: 'Anish Rai', rating: 4, text: 'Great manicure and beard grooming. A bit pricey compared to local alternatives.', publishedAt: '2026-08-01' },
      { author: 'Kavita Joshi', rating: 5, text: 'Warm hospitality and premium hair care products. Will definitely visit again.', publishedAt: '2026-07-15' },
    ],
    summary: {
      sentiment: 'neutral',
      score: 0.58,
      praises: ['Friendly staff', 'Clean and relaxing spa vibe', 'Quality treatments'],
      complaints: ['Pricey rates', 'Long waiting times on weekends'],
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

  getAll(): Observable<Business[]> {
    return of(MOCK_BUSINESSES).pipe(delay(200));
  }
}

