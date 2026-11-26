import { Component, HostListener, OnInit, computed, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivityService } from '../../../core/services/activity.service';
import { ToastService } from '../../../core/services/toast.service';
import { Activity } from '../../../core/models/models';
import { errorText } from '../../../core/utils';

@Component({
  selector: 'app-activities',
  imports: [ReactiveFormsModule],
  templateUrl: './activities.html'
})
export class Activities implements OnInit {
  private fb = inject(FormBuilder);
  private api = inject(ActivityService);
  private toast = inject(ToastService);

  activities = signal<Activity[]>([]);
  loading = signal(true);
  loadError = signal('');
  search = signal('');

  filtered = computed(() => {
    const q = this.search().trim().toLowerCase();
    return q
      ? this.activities().filter(
          (a) => a.title.toLowerCase().includes(q) || a.topic.toLowerCase().includes(q)
        )
      : this.activities();
  });

  // ── Create / edit dialog ─────────────────────────
  modalOpen = signal(false);
  editing = signal<Activity | null>(null);
  saving = signal(false);
  formError = signal('');

  form = this.fb.nonNullable.group({
    title: ['', [Validators.required, Validators.maxLength(100)]],
    topic: ['', [Validators.required, Validators.maxLength(100)]],
    plannedHours: [1, [Validators.required, Validators.min(0.01)]]
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.loadError.set('');
    this.api.getAll().subscribe({
      next: (list) => {
        this.activities.set(list);
        this.loading.set(false);
      },
      error: (err: HttpErrorResponse) => {
        this.loadError.set(errorText(err));
        this.loading.set(false);
      }
    });
  }

  onSearch(event: Event): void {
    this.search.set((event.target as HTMLInputElement).value);
  }

  openCreate(): void {
    this.editing.set(null);
    this.form.reset({ title: '', topic: '', plannedHours: 1 });
    this.formError.set('');
    this.modalOpen.set(true);
  }

  openEdit(activity: Activity): void {
    this.editing.set(activity);
    this.form.reset({
      title: activity.title,
      topic: activity.topic,
      plannedHours: activity.plannedHours
    });
    this.formError.set('');
    this.modalOpen.set(true);
  }

  @HostListener('document:keydown.escape')
  closeModal(): void {
    if (!this.saving()) {
      this.modalOpen.set(false);
    }
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const raw = this.form.getRawValue();
    const request = {
      title: raw.title.trim(),
      topic: raw.topic.trim(),
      plannedHours: Number(raw.plannedHours)
    };

    const current = this.editing();
    this.saving.set(true);
    this.formError.set('');

    const call = current ? this.api.update(current.id, request) : this.api.create(request);

    call.subscribe({
      next: (saved) => {
        this.activities.update((list) =>
          current ? list.map((a) => (a.id === saved.id ? saved : a)) : [...list, saved]
        );
        this.saving.set(false);
        this.modalOpen.set(false);
        this.toast.success(current ? 'Activity updated' : 'Activity created');
      },
      error: (err: HttpErrorResponse) => {
        this.saving.set(false);
        this.formError.set(errorText(err));
      }
    });
  }
}