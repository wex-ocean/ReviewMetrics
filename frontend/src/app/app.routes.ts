import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth-guard';

export const routes: Routes = [
  { path: '', redirectTo: 'search', pathMatch: 'full' },
  { path: 'search', loadComponent: () => import('./features/search/search').then(m => m.Search) },
  { path: 'business/:placeId', loadComponent: () => import('./features/business-detail/business-detail').then(m => m.BusinessDetail) },
  { path: 'compare', loadComponent: () => import('./features/compare/compare').then(m => m.Compare) },
  {
    path: 'bookmarks',
    canActivate: [authGuard],
    loadComponent: () => import('./features/bookmarks/bookmarks').then(m => m.Bookmarks),
  },
  { path: 'login', loadComponent: () => import('./features/auth/login/login').then(m => m.Login) },
  { path: 'register', loadComponent: () => import('./features/auth/register/register').then(m => m.Register) },
  { path: '**', redirectTo: 'search' },
];