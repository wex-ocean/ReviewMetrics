import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { BusinessService } from '../../core/services/business.service';
import { BookmarkService } from '../../core/services/bookmark.service';
import { AuthService } from '../../core/services/auth';
import { Business } from '../../shared/models/business.model';

@Component({
  selector: 'app-search',
  imports: [FormsModule, RouterLink],
  templateUrl: './search.html',
  styleUrl: './search.scss',
})
export class Search {
  private readonly businessService = inject(BusinessService);
  readonly bookmarkService = inject(BookmarkService);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  query = '';
  results = signal<Business[]>([]);
  loading = signal(false);
  searched = signal(false);

  onSearch(): void {
    const q = this.query.trim();
    if (!q || q.length > 100) return;

    this.loading.set(true);
    this.businessService.search(q).subscribe((res) => {
      this.results.set(res);
      this.loading.set(false);
      this.searched.set(true);
    });
  }

  onToggleBookmark(placeId: string, event: Event): void {
    event.stopPropagation();
    event.preventDefault();

    if (!this.authService.isLoggedIn()) {
      this.router.navigate(['/login'], {
        queryParams: { returnUrl: this.router.url },
      });
      return;
    }

    this.bookmarkService.toggle(placeId).subscribe();
  }
}