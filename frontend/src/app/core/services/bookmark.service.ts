import { Injectable, effect, inject, signal } from '@angular/core';
import { Observable, of } from 'rxjs';
import { delay, map } from 'rxjs/operators';
import { AuthService } from './auth';
import { BusinessService } from './business.service';
import { Business } from '../../shared/models/business.model';

const STORAGE_PREFIX = 'reviewmetrics_bookmarks_';

// NOTE: Mock implementation. This in-memory and sessionStorage persistence
// will be replaced by backend API endpoints and database storage later.
@Injectable({ providedIn: 'root' })
export class BookmarkService {
  private readonly authService = inject(AuthService);
  private readonly businessService = inject(BusinessService);

  readonly bookmarkedIds = signal<string[]>([]);

  constructor() {
    // Automatically load or clear bookmarks when the logged-in user changes
    effect(() => {
      const user = this.authService.user();
      if (user) {
        this.loadForUser(user.id);
      } else {
        this.bookmarkedIds.set([]);
      }
    });
  }

  isBookmarked(placeId: string): boolean {
    return this.bookmarkedIds().includes(placeId);
  }

  toggle(placeId: string): Observable<boolean> {
    const user = this.authService.user();
    if (!user) {
      return of(false);
    }

    const current = this.bookmarkedIds();
    const isCurrentlyBookmarked = current.includes(placeId);
    const updated = isCurrentlyBookmarked
      ? current.filter((id) => id !== placeId)
      : [...current, placeId];

    this.bookmarkedIds.set(updated);
    this.persistForUser(user.id, updated);

    return of(!isCurrentlyBookmarked).pipe(delay(150));
  }

  list(): Observable<Business[]> {
    const ids = this.bookmarkedIds();
    return this.businessService.getAll().pipe(
      map((all) => all.filter((b) => ids.includes(b.placeId))),
      delay(200)
    );
  }

  private loadForUser(userId: string): void {
    try {
      if (typeof window !== 'undefined' && window.sessionStorage) {
        const raw = window.sessionStorage.getItem(STORAGE_PREFIX + userId);
        if (raw) {
          const parsed: unknown = JSON.parse(raw);
          if (Array.isArray(parsed) && parsed.every((item) => typeof item === 'string')) {
            this.bookmarkedIds.set(parsed);
            return;
          }
        }
      }
    } catch {
      // In case storage read fails, fallback to empty list
    }
    this.bookmarkedIds.set([]);
  }

  private persistForUser(userId: string, ids: string[]): void {
    try {
      if (typeof window !== 'undefined' && window.sessionStorage) {
        window.sessionStorage.setItem(STORAGE_PREFIX + userId, JSON.stringify(ids));
      }
    } catch {
      // Silently fail if storage quota exceeded or disabled
    }
  }
}
