export interface Review {
  author: string;
  rating: number;
  text: string;
  publishedAt: string;
}

export interface AiSummary {
  sentiment: 'positive' | 'neutral' | 'negative';
  score: number;
  praises: string[];
  complaints: string[];
  generatedAt: string;
}

export interface TrendPoint {
  date: string;
  rating: number;
}

export interface RatingBreakdown {
  1: number;
  2: number;
  3: number;
  4: number;
  5: number;
}

export interface Business {
  placeId: string;
  name: string;
  address: string;
  rating: number;
  totalReviews: number;
  reviews?: Review[];
  summary?: AiSummary;
  ratingBreakdown?: RatingBreakdown;
  trend?: TrendPoint[];
}