import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  AdminService,
  UserAccountPayload,
  UserAccountView,
} from '../../core/services/admin.service';
import { AuthService } from '../../core/services/auth.service';

@Component({
  standalone: true,
  imports: [DatePipe, ReactiveFormsModule],
  templateUrl: './admin-users.html',
  styleUrl: './admin-users.scss',
})
export class AdminUsersPage {
  private readonly api = inject(AdminService);
  readonly auth = inject(AuthService);
  private readonly fb = inject(FormBuilder);

  readonly users = signal<UserAccountView[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly success = signal('');
  readonly search = signal('');
  readonly role = signal('');
  readonly editorOpen = signal(false);
  readonly editingId = signal<number | null>(null);
  readonly deleting = signal<UserAccountView | null>(null);

  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(180)]],
    password: ['', [Validators.minLength(10), Validators.maxLength(72)]],
    role: ['CLIENT', Validators.required],
    enabled: [true],
  });

  readonly filtered = computed(() => {
    const query = this.search().trim().toLocaleLowerCase();
    return this.users().filter(
      (user) =>
        (!query || `${user.name} ${user.email}`.toLocaleLowerCase().includes(query)) &&
        (!this.role() || user.role === this.role()),
    );
  });

  constructor() {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.users().subscribe({
      next: (users) => {
        this.users.set(users);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.error.set(this.apiError(error));
        this.loading.set(false);
      },
    });
  }

  openCreate(): void {
    this.editingId.set(null);
    this.error.set('');
    this.success.set('');
    this.form.reset({ name: '', email: '', password: '', role: 'CLIENT', enabled: true });
    this.form.controls.password.setValidators([
      Validators.required,
      Validators.minLength(10),
      Validators.maxLength(72),
    ]);
    this.form.controls.password.updateValueAndValidity();
    this.editorOpen.set(true);
  }

  openEdit(user: UserAccountView): void {
    this.editingId.set(user.id);
    this.error.set('');
    this.success.set('');
    this.form.reset({
      name: user.name,
      email: user.email,
      password: '',
      role: user.role,
      enabled: user.enabled,
    });
    this.form.controls.password.setValidators([Validators.minLength(10), Validators.maxLength(72)]);
    this.form.controls.password.updateValueAndValidity();
    this.editorOpen.set(true);
  }

  save(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.saving()) return;
    const values = this.form.getRawValue();
    if (!values.enabled && values.role === 'ADMIN') {
      this.error.set('Un administrateur doit rester actif.');
      return;
    }
    const password = values.password.trim();
    if (this.editingId() === null && !password) {
      this.error.set('Définissez un mot de passe initial (10 caractères minimum).');
      return;
    }
    const payload: UserAccountPayload = {
      name: values.name.trim(),
      email: values.email.trim(),
      password: password || null,
      role: values.role as 'ADMIN' | 'CLIENT',
      enabled: values.enabled,
    };
    this.saving.set(true);
    this.error.set('');
    const id = this.editingId();
    const request = id === null ? this.api.createUser(payload) : this.api.updateUser(id, payload);
    request.subscribe({
      next: () => {
        this.saving.set(false);
        this.editorOpen.set(false);
        this.success.set(id === null ? 'Compte créé.' : 'Compte mis à jour.');
        this.load();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.error.set(this.apiError(error));
      },
    });
  }

  askDelete(user: UserAccountView): void {
    this.deleting.set(user);
  }

  confirmDelete(): void {
    const user = this.deleting();
    if (!user || this.saving()) return;
    this.saving.set(true);
    this.error.set('');
    this.api.deleteUser(user.id).subscribe({
      next: () => {
        this.saving.set(false);
        this.deleting.set(null);
        this.success.set('Compte supprimé.');
        this.load();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.deleting.set(null);
        this.error.set(this.apiError(error));
      },
    });
  }

  closeDelete(): void {
    if (!this.saving()) this.deleting.set(null);
  }
  setSearch(event: Event): void {
    this.search.set((event.target as HTMLInputElement).value);
  }
  setRole(event: Event): void {
    this.role.set((event.target as HTMLSelectElement).value);
  }
  closeEditor(): void {
    if (!this.saving()) this.editorOpen.set(false);
  }
  roleLabel(role: string): string {
    return role === 'ADMIN' ? 'Administrateur' : 'Client';
  }
  private apiError(error: unknown): string {
    const body = (error as { error?: { message?: string } })?.error;
    return (
      body?.message || 'Impossible de communiquer avec le backend. Vérifiez qu’il est démarré.'
    );
  }
}
