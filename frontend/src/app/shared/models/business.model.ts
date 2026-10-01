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

export interface Business {
  placeId: string;
  name: string;
  address: string;
  rating: number;
  totalReviews: number;
  reviews: Review[];
  summary?: AiSummary;
}