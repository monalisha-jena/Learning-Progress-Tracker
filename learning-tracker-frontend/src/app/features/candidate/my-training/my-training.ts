import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { AssignmentService } from '../../../core/services/assignment.service';
import { ToastService } from '../../../core/services/toast.service';
import { Assignment, AssignmentStatus } from '../../../core/models/models';
import { errorText } from '../../../core/utils';
import { ProgressRing } from '../../../shared/progress-ring/progress-ring';
import { StatusSwitch } from '../../../shared/status-switch/status-switch';

type Filter = 'All' | AssignmentStatus;

@Component({
  selector: 'app-my-training',
  imports: [ProgressRing, StatusSwitch],
  templateUrl: './my-training.html',
  styleUrl: './my-training.css'
})
export class MyTraining implements OnInit {
  private api = inject(AssignmentService);
  private toast = inject(ToastService);

  filters: Filter[] = ['All', 'Not Started', 'In Progress', 'Completed'];

  assignments = signal<Assignment[]>([]);
  loading = signal(true);
  error = signal('');
  filter = signal<Filter>('All');
  busyId = signal<number | null>(null);

  firstName = computed(() => this.assignments()[0]?.learnerName?.split(' ')[0] ?? '');

  counts = computed(() => {
    const list = this.assignments();
    return {
      total: list.length,
      completed: list.filter((a) => a.status === 'Completed').length,
      inProgress: list.filter((a) => a.status === 'In Progress').length,
      notStarted: list.filter((a) => a.status === 'Not Started').length
    };
  });

  hours = computed(() => {
    const list = this.assignments();
    return {
      total: list.reduce((sum, a) => sum + a.plannedHours, 0),
      done: list.filter((a) => a.status === 'Completed').reduce((sum, a) => sum + a.plannedHours, 0)
    };
  });

  visible = computed(() =>
    this.filter() === 'All'
      ? this.assignments()
      : this.assignments().filter((a) => a.status === this.filter())
  );

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.getMine().subscribe({
      next: (list) => {
        this.assignments.set(list);
        this.loading.set(false);
      },
      error: (err: HttpErrorResponse) => {
        this.error.set(errorText(err));
        this.loading.set(false);
      }
    });
  }

  countFor(filter: Filter): number {
    const c = this.counts();
    switch (filter) {
      case 'All': return c.total;
      case 'Not Started': return c.notStarted;
      case 'In Progress': return c.inProgress;
      default: return c.completed;
    }
  }

  changeStatus(assignment: Assignment, status: AssignmentStatus): void {
    this.busyId.set(assignment.id);
    this.api.updateStatus(assignment.id, status).subscribe({
      next: (updated) => {
        this.assignments.update((list) => list.map((a) => (a.id === updated.id ? updated : a)));
        this.busyId.set(null);
        this.toast.success(`"${updated.activityTitle}" marked ${updated.status}`);
      },
      error: (err: HttpErrorResponse) => {
        this.busyId.set(null);
        this.toast.error(errorText(err));
      }
    });
  }
}