import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { BaseChartDirective } from 'ng2-charts';
import { ChartConfiguration, ChartData } from 'chart.js';
import { BusinessService } from '../../core/services/business.service';
import { Business } from '../../shared/models/business.model';

@Component({
  selector: 'app-compare',
  imports: [RouterLink, BaseChartDirective],
  templateUrl: './compare.html',
  styleUrl: './compare.scss',
})
export class Compare implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly businessService = inject(BusinessService);

  readonly allBusinesses = signal<Business[]>([]);
  readonly selectedIdA = signal<string>('');
  readonly selectedIdB = signal<string>('');
  readonly businessA = signal<Business | null>(null);
  readonly businessB = signal<Business | null>(null);
  readonly loading = signal<boolean>(true);
  readonly notice = signal<string | null>(null);

  // Grouped Bar Chart (Rating Breakdown)
  breakdownChartData: ChartData<'bar', number[], string> = {
    labels: ['5 Stars', '4 Stars', '3 Stars', '2 Stars', '1 Star'],
    datasets: [],
  };

  readonly breakdownChartOptions: ChartConfiguration<'bar'>['options'] = {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: {
        display: true,
        position: 'top',
      },
      tooltip: {
        callbacks: {
          label: (ctx) => ` ${ctx.dataset.label}: ${ctx.parsed.y} reviews`,
        },
      },
    },
    scales: {
      y: {
        beginAtZero: true,
        ticks: { precision: 0 },
      },
      x: {
        grid: { display: false },
      },
    },
  };

  // Dual Line Chart (Rating Trend)
  trendChartData: ChartData<'line', number[], string> = {
    labels: [],
    datasets: [],
  };

  readonly trendChartOptions: ChartConfiguration<'line'>['options'] = {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: {
        display: true,
        position: 'top',
      },
      tooltip: {
        callbacks: {
          label: (ctx) => ` ${ctx.dataset.label}: ${Number(ctx.parsed.y).toFixed(1)} ★`,
        },
      },
    },
    scales: {
      y: {
        min: 1,
        max: 5,
        ticks: { stepSize: 0.5 },
      },
      x: {
        grid: { display: false },
      },
    },
  };

  ngOnInit(): void {
    this.businessService.getAll().subscribe({
      next: (businesses) => {
        this.allBusinesses.set(businesses);
        this.loading.set(false);

        this.route.queryParamMap.subscribe((params) => {
          this.syncFromQueryParams(params.get('a'), params.get('b'), businesses);
        });
      },
      error: () => {
        this.loading.set(false);
        this.notice.set('Failed to load businesses.');
      },
    });
  }

  private syncFromQueryParams(
    paramA: string | null,
    paramB: string | null,
    businesses: Business[]
  ): void {
    const validIds = new Set(businesses.map((b) => b.placeId));
    let idA = paramA ?? '';
    let idB = paramB ?? '';
    let hasInvalid = false;

    // Validate param A
    if (idA && !validIds.has(idA)) {
      idA = '';
      hasInvalid = true;
    }

    // Validate param B
    if (idB && !validIds.has(idB)) {
      idB = '';
      hasInvalid = true;
    }

    // Don't allow A and B to be the same business
    if (idA && idB && idA === idB) {
      idB = '';
      hasInvalid = true;
    }

    if (hasInvalid) {
      this.notice.set('Invalid or duplicate business parameter in URL was ignored.');
      // Keep URL clean and in sync
      this.updateUrlParams(idA, idB, true);
    } else {
      this.notice.set(null);
    }

    this.selectedIdA.set(idA);
    this.selectedIdB.set(idB);

    const bA = businesses.find((b) => b.placeId === idA) ?? null;
    const bB = businesses.find((b) => b.placeId === idB) ?? null;

    this.businessA.set(bA);
    this.businessB.set(bB);

    this.updateCharts(bA, bB);
  }

  onSelectA(id: string): void {
    let currentB = this.selectedIdB();
    if (id && id === currentB) {
      currentB = '';
    }
    this.updateUrlParams(id, currentB);
  }

  onSelectB(id: string): void {
    let currentA = this.selectedIdA();
    if (id && id === currentA) {
      currentA = '';
    }
    this.updateUrlParams(currentA, id);
  }

  private updateUrlParams(idA: string, idB: string, replaceUrl = false): void {
    this.router.navigate([], {
      queryParams: {
        a: idA || null,
        b: idB || null,
      },
      replaceUrl,
    });
  }

  isRatingWinner(target: 'A' | 'B'): boolean {
    const a = this.businessA();
    const b = this.businessB();
    if (!a || !b) return false;
    return target === 'A' ? a.rating > b.rating : b.rating > a.rating;
  }

  isSentimentWinner(target: 'A' | 'B'): boolean {
    const a = this.businessA();
    const b = this.businessB();
    if (!a?.summary || !b?.summary) return false;
    return target === 'A' ? a.summary.score > b.summary.score : b.summary.score > a.summary.score;
  }

  private updateCharts(bA: Business | null, bB: Business | null): void {
    if (!bA || !bB) {
      this.breakdownChartData = {
        labels: ['5 Stars', '4 Stars', '3 Stars', '2 Stars', '1 Star'],
        datasets: [],
      };
      this.trendChartData = {
        labels: [],
        datasets: [],
      };
      return;
    }

    const bdA = bA.ratingBreakdown ?? { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 };
    const bdB = bB.ratingBreakdown ?? { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 };

    this.breakdownChartData = {
      labels: ['5 Stars', '4 Stars', '3 Stars', '2 Stars', '1 Star'],
      datasets: [
        {
          label: bA.name,
          data: [bdA[5], bdA[4], bdA[3], bdA[2], bdA[1]],
          backgroundColor: 'rgba(79, 70, 229, 0.8)',
          borderColor: '#4f46e5',
          borderWidth: 1,
          borderRadius: 4,
        },
        {
          label: bB.name,
          data: [bdB[5], bdB[4], bdB[3], bdB[2], bdB[1]],
          backgroundColor: 'rgba(16, 185, 129, 0.8)',
          borderColor: '#10b981',
          borderWidth: 1,
          borderRadius: 4,
        },
      ],
    };

    // Combine unique dates in chronological order
    const dateSet = new Set<string>();
    bA.trend?.forEach((t) => dateSet.add(t.date));
    bB.trend?.forEach((t) => dateSet.add(t.date));
    const sortedDates = Array.from(dateSet).sort();

    const trendMapA = new Map(bA.trend?.map((t) => [t.date, t.rating]) ?? []);
    const trendMapB = new Map(bB.trend?.map((t) => [t.date, t.rating]) ?? []);

    this.trendChartData = {
      labels: sortedDates,
      datasets: [
        {
          label: bA.name,
          data: sortedDates.map((d) => trendMapA.get(d) ?? 0),
          borderColor: '#4f46e5',
          backgroundColor: 'rgba(79, 70, 229, 0.1)',
          tension: 0.35,
          pointBackgroundColor: '#4f46e5',
          pointBorderColor: '#ffffff',
          pointBorderWidth: 2,
          pointRadius: 4,
        },
        {
          label: bB.name,
          data: sortedDates.map((d) => trendMapB.get(d) ?? 0),
          borderColor: '#10b981',
          backgroundColor: 'rgba(16, 185, 129, 0.1)',
          tension: 0.35,
          pointBackgroundColor: '#10b981',
          pointBorderColor: '#ffffff',
          pointBorderWidth: 2,
          pointRadius: 4,
        },
      ],
    };
  }
}
