import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ActivityService } from '../../../core/services/activity.service';
import { AssignmentService } from '../../../core/services/assignment.service';
import { LearnerService } from '../../../core/services/learner.service';
import { ToastService } from '../../../core/services/toast.service';
import { Activity, Assignment, AssignmentStatus, Learner } from '../../../core/models/models';
import { errorText, initials } from '../../../core/utils';
import { ProgressRing } from '../../../shared/progress-ring/progress-ring';
import { StatusSwitch } from '../../../shared/status-switch/status-switch';

@Component({
  selector: 'app-learner-detail',
  imports: [ReactiveFormsModule, RouterLink, ProgressRing, StatusSwitch],
  templateUrl: './learner-detail.html',
  styleUrl: './learner-detail.css'
})
export class LearnerDetail implements OnInit {
  private route = inject(ActivatedRoute);
  private learnerApi = inject(LearnerService);
  private activityApi = inject(ActivityService);
  private assignmentApi = inject(AssignmentService);
  private toast = inject(ToastService);

  initials = initials;
  id = Number(this.route.snapshot.paramMap.get('id'));

  learner = signal<Learner | null>(null);
  assignments = signal<Assignment[]>([]);
  activities = signal<Activity[]>([]);
  loading = signal(true);
  error = signal('');
  busyId = signal<number | null>(null);

  activityControl = new FormControl<number | null>(null);
  assigning = signal(false);
  assignError = signal('');

  available = computed(() => {
    const taken = new Set(this.assignments().map((a) => a.activityId));
    return this.activities().filter((a) => !taken.has(a.id));
  });

  counts = computed(() => {
    const list = this.assignments();
    return {
      total: list.length,
      completed: list.filter((a) => a.status === 'Completed').length,
      inProgress: list.filter((a) => a.status === 'In Progress').length,
      notStarted: list.filter((a) => a.status === 'Not Started').length
    };
  });

  ngOnInit(): void {
    if (!Number.isFinite(this.id)) {
      this.error.set('Learner not found.');
      this.loading.set(false);
      return;
    }
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');

    forkJoin({
      learners: this.learnerApi.getAll(),
      assignments: this.learnerApi.getAssignments(this.id),
      activities: this.activityApi.getAll()
    }).subscribe({
      next: ({ learners, assignments, activities }) => {
        const found = learners.find((l) => l.id === this.id) ?? null;
        if (!found) {
          this.error.set('Learner not found.');
        }
        this.learner.set(found);
        this.assignments.set(assignments);
        this.activities.set(activities);
        this.loading.set(false);
      },
      error: (err: HttpErrorResponse) => {
        this.error.set(err.status === 404 ? 'Learner not found.' : errorText(err));
        this.loading.set(false);
      }
    });
  }

  assign(): void {
    const activityId = this.activityControl.value;
    if (activityId === null) return;

    this.assigning.set(true);
    this.assignError.set('');

    this.assignmentApi.create({ learnerId: this.id, activityId }).subscribe({
      next: (created) => {
        this.assignments.update((list) => [...list, created]);
        this.activityControl.reset();
        this.assigning.set(false);
        this.toast.success(`Assigned "${created.activityTitle}"`);
      },
      error: (err: HttpErrorResponse) => {
        this.assigning.set(false);
        this.assignError.set(errorText(err));
      }
    });
  }

  changeStatus(assignment: Assignment, status: AssignmentStatus): void {
    this.busyId.set(assignment.id);
    this.assignmentApi.updateStatus(assignment.id, status).subscribe({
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