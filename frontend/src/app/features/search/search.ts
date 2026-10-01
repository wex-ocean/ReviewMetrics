import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { BusinessService } from '../../core/services/business.service';
import { Business } from '../../shared/models/business.model';

@Component({
  selector: 'app-search',
  imports: [FormsModule, RouterLink],
  templateUrl: './search.html',
  styleUrl: './search.scss',
})
export class Search {
  private readonly businessService = inject(BusinessService);

  query = '';
  results = signal<Business[]>([]);
  loading = signal(false);
  searched = signal(false);

  onSearch(): void {
    const q = this.query.trim();
    if (!q || q.length > 100) return;

    this.loading.set(true);
    this.businessService.search(q).subscribe(res => {
      this.results.set(res);
      this.loading.set(false);
      this.searched.set(true);
    });
  }
}