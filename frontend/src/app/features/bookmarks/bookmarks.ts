import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { BookmarkService } from '../../core/services/bookmark.service';
import { Business } from '../../shared/models/business.model';

@Component({
  selector: 'app-bookmarks',
  imports: [RouterLink],
  templateUrl: './bookmarks.html',
  styleUrl: './bookmarks.scss',
})
export class Bookmarks implements OnInit {
  private readonly bookmarkService = inject(BookmarkService);

  readonly businesses = signal<Business[]>([]);
  readonly loading = signal<boolean>(true);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.loadBookmarks();
  }

  loadBookmarks(): void {
    this.loading.set(true);
    this.error.set(null);

    this.bookmarkService.list().subscribe({
      next: (data) => {
        this.businesses.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.error.set('Failed to load your bookmarks. Please try again.');
      },
    });
  }

  onRemove(placeId: string): void {
    this.bookmarkService.toggle(placeId).subscribe({
      next: () => {
        this.businesses.update((list) => list.filter((b) => b.placeId !== placeId));
      },
      error: () => {
        this.error.set('Failed to remove bookmark.');
      },
    });
  }
}
