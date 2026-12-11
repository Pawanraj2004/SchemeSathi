import { Component, OnDestroy, OnInit } from '@angular/core';
import { NavigationEnd, Router } from '@angular/router';
import { Subscription, filter } from 'rxjs';
import { AuthService } from './services/auth.service';
import { CurrentUser } from './models';

@Component({
  selector: 'app-root',
  template: `
<div class="app-shell">
  <header class="topbar">
    <a class="brand" routerLink="/dashboard">
      <span class="brand-mark">S</span>
      <span>Scheme<span class="brand-light">Saathi</span><small>Government scheme eligibility</small></span>
    </a>
    <button class="menu-toggle" type="button" *ngIf="user" (click)="menuOpen = !menuOpen" aria-label="Toggle navigation">☰</button>
    <nav [class.open]="menuOpen" *ngIf="user">
      <a routerLink="/dashboard" routerLinkActive="active">Overview</a>
      <a routerLink="/profile" routerLinkActive="active">My profile</a>
      <a routerLink="/schemes" routerLinkActive="active">All schemes</a>
      <a routerLink="/eligible" routerLinkActive="active">My eligibility</a>
      <a *ngIf="user.role === 'ADMIN'" routerLink="/admin" routerLinkActive="active">Admin</a>
      <span class="nav-user">{{ user.name }} <small>{{ user.role }}</small></span>
      <button class="btn btn-outline btn-sm" (click)="logout()">Sign out</button>
    </nav>
  </header>
  <main class="main-content"><router-outlet></router-outlet></main>
  <footer class="footer">SchemeSaathi <span>•</span> Find the support you may be eligible for</footer>
</div>`
})
export class AppComponent implements OnInit, OnDestroy {
  user: CurrentUser | null = null;
  menuOpen = false;
  private readonly subs = new Subscription();

  constructor(private auth: AuthService, private router: Router) {}

  ngOnInit(): void {
    this.subs.add(this.auth.user$.subscribe(u => (this.user = u)));
    this.subs.add(
      this.router.events
        .pipe(filter(event => event instanceof NavigationEnd))
        .subscribe(() => (this.menuOpen = false))
    );

    if (this.auth.token) {
      this.auth.loadCurrentUser().subscribe({
        error: () => {
          this.auth.logout();
          this.router.navigate(['/login']);
        }
      });
    }
  }

  ngOnDestroy(): void {
    this.subs.unsubscribe();
  }

  logout(): void {
    this.menuOpen = false;
    this.auth.logout();
    this.router.navigate(['/login']);
  }
}
