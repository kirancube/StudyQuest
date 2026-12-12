import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { finalize } from 'rxjs';
import { AuthService } from '../../core/auth.service';

@Component({
  imports: [CommonModule, ReactiveFormsModule],
  selector: 'app-auth-page',
  styleUrl: './auth-page.scss',
  templateUrl: './auth-page.html',
})
export class AuthPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly isRegister = signal(true);
  protected readonly isSubmitting = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly form = new FormGroup({
    displayName: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(2), Validators.maxLength(60)],
    }),
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email, Validators.maxLength(254)],
    }),
    password: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(12), Validators.maxLength(72)],
    }),
  });

  protected switchMode(): void {
    const nextMode = !this.isRegister();
    this.isRegister.set(nextMode);
    this.errorMessage.set(null);
    const displayName = this.form.controls.displayName;
    if (nextMode) {
      displayName.addValidators(Validators.required);
    } else {
      displayName.removeValidators(Validators.required);
    }
    displayName.updateValueAndValidity();
  }

  protected submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.isSubmitting()) {
      return;
    }

    const { displayName, email, password } = this.form.getRawValue();
    const request = this.isRegister()
      ? this.auth.register(displayName.trim(), email.trim(), password)
      : this.auth.login(email.trim(), password);

    this.errorMessage.set(null);
    this.isSubmitting.set(true);
    request.pipe(finalize(() => this.isSubmitting.set(false))).subscribe({
      next: () => void this.router.navigateByUrl('/dashboard'),
      error: (error: HttpErrorResponse) => this.errorMessage.set(this.describeError(error)),
    });
  }

  private describeError(error: HttpErrorResponse): string {
    const response = error.error as { detail?: string; message?: string } | null;
    if (response?.detail) {
      return response.detail;
    }
    if (response?.message) {
      return response.message;
    }
    if (error.status === 0) {
      return 'StudyQuest could not reach the server. Check that the API is running and try again.';
    }
    return 'We could not complete that request. Check your details and try again.';
  }
}
