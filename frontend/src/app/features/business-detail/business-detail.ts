import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { BaseChartDirective } from 'ng2-charts';
import { ChartConfiguration, ChartData } from 'chart.js';
import { BusinessService } from '../../core/services/business.service';
import { BookmarkService } from '../../core/services/bookmark.service';
import { AuthService } from '../../core/services/auth';
import { Business } from '../../shared/models/business.model';

@Component({
  selector: 'app-business-detail',
  imports: [RouterLink, BaseChartDirective],
  templateUrl: './business-detail.html',
  styleUrl: './business-detail.scss',
})
export class BusinessDetail implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly businessService = inject(BusinessService);
  readonly bookmarkService = inject(BookmarkService);
  private readonly authService = inject(AuthService);

  readonly business = signal<Business | null>(null);
  readonly loading = signal<boolean>(true);
  readonly error = signal<string | null>(null);
  readonly notFound = signal<boolean>(false);

  // Bar chart (Star breakdown)
  breakdownChartData: ChartData<'bar', number[], string> = {
    labels: ['5 Stars', '4 Stars', '3 Stars', '2 Stars', '1 Star'],
    datasets: [{ data: [], label: 'Reviews' }],
  };

  readonly breakdownChartOptions: ChartConfiguration<'bar'>['options'] = {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: { display: false },
      tooltip: {
        callbacks: {
          label: (ctx) => ` ${ctx.parsed.y} reviews`,
        },
      },
    },
    scales: {
      y: {
        beginAtZero: true,
        ticks: {
          precision: 0,
        },
      },
      x: {
        grid: { display: false },
      },
    },
  };

  // Line chart (Rating trend)
  trendChartData: ChartData<'line', number[], string> = {
    labels: [],
    datasets: [{ data: [], label: 'Average Rating' }],
  };

  readonly trendChartOptions: ChartConfiguration<'line'>['options'] = {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: { display: false },
      tooltip: {
        callbacks: {
          label: (ctx) => ` Rating: ${Number(ctx.parsed.y).toFixed(1)} ★`,
        },
      },
    },
    scales: {
      y: {
        min: 1,
        max: 5,
        ticks: {
          stepSize: 0.5,
        },
      },
      x: {
        grid: { display: false },
      },
    },
  };

  ngOnInit(): void {
    this.route.paramMap.subscribe((params) => {
      const placeId = params.get('placeId');
      if (placeId) {
        this.fetchBusiness(placeId);
      } else {
        this.loading.set(false);
        this.notFound.set(true);
      }
    });
  }

  fetchBusiness(placeId: string): void {
    this.loading.set(true);
    this.error.set(null);
    this.notFound.set(false);

    this.businessService.getById(placeId).subscribe({
      next: (b) => {
        this.loading.set(false);
        if (!b) {
          this.notFound.set(true);
          this.business.set(null);
          return;
        }
        this.business.set(b);
        this.setupCharts(b);
      },
      error: () => {
        this.loading.set(false);
        this.error.set('Unable to load business details. Please try again.');
      },
    });
  }

  getStars(rating: number): string {
    const rounded = Math.round(rating);
    return '★'.repeat(Math.max(0, Math.min(5, rounded)));
  }

  onToggleBookmark(placeId: string): void {
    if (!this.authService.isLoggedIn()) {
      this.router.navigate(['/login'], {
        queryParams: { returnUrl: this.router.url },
      });
      return;
    }

    this.bookmarkService.toggle(placeId).subscribe();
  }

  private setupCharts(b: Business): void {
    const bd = b.ratingBreakdown ?? { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 };
    this.breakdownChartData = {
      labels: ['5 Stars', '4 Stars', '3 Stars', '2 Stars', '1 Star'],
      datasets: [
        {
          data: [bd[5], bd[4], bd[3], bd[2], bd[1]],
          label: 'Reviews',
          backgroundColor: [
            'rgba(34, 197, 94, 0.8)',
            'rgba(59, 130, 246, 0.8)',
            'rgba(234, 179, 8, 0.8)',
            'rgba(249, 115, 22, 0.8)',
            'rgba(239, 68, 68, 0.8)',
          ],
          borderColor: [
            '#16a34a',
            '#2563eb',
            '#ca8a04',
            '#ea580c',
            '#dc2626',
          ],
          borderWidth: 1,
          borderRadius: 6,
        },
      ],
    };

    const trend = b.trend ?? [];
    this.trendChartData = {
      labels: trend.map((t) => t.date),
      datasets: [
        {
          data: trend.map((t) => t.rating),
          label: 'Average Rating',
          borderColor: '#4f46e5',
          backgroundColor: 'rgba(79, 70, 229, 0.12)',
          fill: true,
          tension: 0.35,
          pointBackgroundColor: '#4f46e5',
          pointBorderColor: '#ffffff',
          pointBorderWidth: 2,
          pointRadius: 4,
          pointHoverRadius: 6,
        },
      ],
    };
  }
}
