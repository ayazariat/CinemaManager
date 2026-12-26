import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Room, RoomPayload } from '../../core/models/room';
import { RoomService } from '../../core/services/room.service';

@Component({ standalone: true, imports: [ReactiveFormsModule], templateUrl: './rooms.html', styleUrl: './rooms.scss' })
export class RoomsPage {
  private readonly api = inject(RoomService);
  private readonly fb = inject(FormBuilder);
  readonly rooms = signal<Room[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly success = signal('');
  readonly search = signal('');
  readonly editorOpen = signal(false);
  readonly editingId = signal<number | null>(null);
  readonly selected = signal<Room | null>(null);
  readonly totalSeats = computed(() => this.rooms().reduce((sum, room) => sum + room.capacity, 0));
  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(80)]],
    numberOfRows: [1, [Validators.required, Validators.min(1), Validators.max(2147483647), Validators.pattern(/^\d+$/)]],
    seatsPerRow: [1, [Validators.required, Validators.min(1), Validators.max(2147483647), Validators.pattern(/^\d+$/)]],
  });

  constructor() { this.load(); }
  load(): void {
    this.loading.set(true); this.error.set('');
    this.api.getRooms().subscribe({
      next: (rooms) => { this.rooms.set(rooms); this.loading.set(false); },
      error: (error: unknown) => { this.error.set(this.apiError(error)); this.loading.set(false); },
    });
  }
  filtered(): Room[] {
    const query = this.search().trim().toLocaleLowerCase();
    return this.rooms().filter((room) => !query || room.name.toLocaleLowerCase().includes(query));
  }
  setSearch(event: Event): void { this.search.set((event.target as HTMLInputElement).value); }
  capacity(): number { return Number(this.form.controls.numberOfRows.value) * Number(this.form.controls.seatsPerRow.value); }
  openCreate(): void {
    this.editingId.set(null); this.selected.set(null); this.error.set(''); this.success.set('');
    this.form.reset({ name: '', numberOfRows: 1, seatsPerRow: 1 }); this.editorOpen.set(true);
  }
  openEdit(room: Room): void {
    this.editingId.set(room.id); this.selected.set(null); this.error.set(''); this.success.set('');
    this.form.reset({ name: room.name, numberOfRows: room.numberOfRows, seatsPerRow: room.seatsPerRow }); this.editorOpen.set(true);
  }
  save(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.saving()) return;
    const values = this.form.getRawValue();
    const capacity = Number(values.numberOfRows) * Number(values.seatsPerRow);
    if (!Number.isSafeInteger(values.numberOfRows) || !Number.isSafeInteger(values.seatsPerRow)
      || !Number.isSafeInteger(capacity) || capacity > 2147483647) {
      this.error.set('Les dimensions doivent être des entiers positifs dont la capacité totale ne dépasse pas 2 147 483 647.'); return;
    }
    const payload: RoomPayload = { name: values.name.trim(), numberOfRows: values.numberOfRows, seatsPerRow: values.seatsPerRow };
    if (!payload.name) { this.error.set('Le nom de la salle est obligatoire.'); return; }
    this.saving.set(true); this.error.set('');
    const id = this.editingId();
    (id === null ? this.api.createRoom(payload) : this.api.updateRoom(id, payload)).subscribe({
      next: () => { this.saving.set(false); this.editorOpen.set(false); this.success.set(id === null ? 'Salle ajoutée.' : 'Salle modifiée.'); this.load(); },
      error: (error: unknown) => { this.saving.set(false); this.error.set(this.apiError(error)); },
    });
  }
  delete(room: Room): void {
    if (!window.confirm(`Supprimer « ${room.name} » ?`)) return;
    this.error.set(''); this.success.set('');
    this.api.deleteRoom(room.id).subscribe({ next: () => { this.success.set('Salle supprimée.'); this.load(); }, error: (error: unknown) => this.error.set(this.apiError(error)) });
  }
  closeEditor(): void { if (!this.saving()) this.editorOpen.set(false); }
  private apiError(error: unknown): string { return (error as { error?: { message?: string } })?.error?.message || 'Impossible de communiquer avec le backend. Vérifiez qu’il est démarré.'; }
}
