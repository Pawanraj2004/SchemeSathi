import { NgModule } from '@angular/core';
import { BrowserModule } from '@angular/platform-browser';
import { HttpClientModule, HTTP_INTERCEPTORS } from '@angular/common/http';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { AppRoutingModule } from './app-routing.module';
import { AppComponent } from './app.component';
import { AuthInterceptor } from './services/auth.interceptor';
import { LoginComponent } from './pages/login.component';
import { RegisterComponent } from './pages/register.component';
import { DashboardComponent } from './pages/dashboard.component';
import { ProfileComponent } from './pages/profile.component';
import { SchemesComponent } from './pages/schemes.component';
import { EligibleComponent } from './pages/eligible.component';
import { AdminComponent } from './pages/admin.component';
@NgModule({ declarations: [AppComponent, LoginComponent, RegisterComponent, DashboardComponent, ProfileComponent, SchemesComponent, EligibleComponent, AdminComponent], imports: [BrowserModule, HttpClientModule, FormsModule, ReactiveFormsModule, AppRoutingModule], providers: [{ provide: HTTP_INTERCEPTORS, useClass: AuthInterceptor, multi: true }], bootstrap: [AppComponent] })
export class AppModule {}
