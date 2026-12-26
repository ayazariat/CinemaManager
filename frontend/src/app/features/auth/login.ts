import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './login.html',
  styleUrl: './login.scss',
})
export class LoginPage {
  private readonly auth = inject(AuthService);
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  readonly registering = signal(false);
  readonly busy = signal(false);
  readonly error = signal('');
  readonly form = this.fb.nonNullable.group({
    name: [''],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(180)]],
    password: ['', [Validators.required, Validators.minLength(10), Validators.maxLength(72)]],
  });

  constructor() {
    this.form.controls.name.clearValidators();
    if (this.auth.user() && this.auth.token()) {
      const user = this.auth.user()!;
      void this.router.navigate([user.role === 'ADMIN' ? '/dashboard' : '/films']);
    }
  }

  toggleMode(): void {
    this.registering.update((value) => !value);
    if (this.registering()) this.form.controls.name.setValidators([Validators.required, Validators.maxLength(100)]);
    else this.form.controls.name.clearValidators();
    this.form.controls.name.updateValueAndValidity();
    this.error.set(''); this.form.reset();
  }

  submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.busy()) return;
    this.busy.set(true); this.error.set('');
    const values = this.form.getRawValue();
    const request = this.registering()
      ? this.auth.register({ name: values.name.trim(), email: values.email.trim(), password: values.password })
      : this.auth.login({ email: values.email.trim(), password: values.password });
    request.subscribe({
      next: ({ user }) => {
        this.busy.set(false);
        void this.router.navigate([user.role === 'ADMIN' ? '/dashboard' : '/films']);
      },
      error: (failure: unknown) => {
        const body = (failure as { error?: { message?: string } })?.error;
        this.error.set(body?.message ?? (this.registering()
          ? 'La création du compte a échoué. Vérifiez les informations saisies et réessayez.'
          : 'Connexion impossible. Vérifiez vos identifiants et réessayez.'));
        this.busy.set(false);
      },
    });
  }
}
