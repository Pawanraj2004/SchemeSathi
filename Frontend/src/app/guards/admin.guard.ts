import { Injectable } from '@angular/core';
import { CanActivate, Router, UrlTree } from '@angular/router';
import { Observable, catchError, map, of } from 'rxjs';
import { AuthService } from '../services/auth.service';

@Injectable({ providedIn: 'root' })
export class AdminGuard implements CanActivate {
  constructor(private auth: AuthService, private router: Router) {}

  canActivate(): boolean | UrlTree | Observable<boolean | UrlTree> {
    if (!this.auth.isLoggedIn) return this.router.createUrlTree(['/login']);

    if (this.auth.currentUser) {
      return this.auth.currentUser.role === 'ADMIN'
        ? true
        : this.router.createUrlTree(['/dashboard']);
    }

    // On a page refresh, load the user before deciding whether ADMIN access is allowed.
    return this.auth.loadCurrentUser().pipe(
      map(user => user.role === 'ADMIN' ? true : this.router.createUrlTree(['/dashboard'])),
      catchError(() => {
        this.auth.logout();
        return of(this.router.createUrlTree(['/login']));
      })
    );
  }
}
