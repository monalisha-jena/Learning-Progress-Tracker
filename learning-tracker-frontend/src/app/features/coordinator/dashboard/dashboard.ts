import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { forkJoin, map, of, switchMap } from 'rxjs';
import { ActivityService } from '../../../core/services/activity.service';
import { AssignmentService } from '../../../core/services/assignment.service';
import { LearnerService } from '../../../core/services/learner.service';
import { Activity, Assignment, CohortSummary, Learner } from '../../../core/models/models';
import { errorText, initials } from '../../../core/utils';
import { ProgressRing } from '../../../shared/progress-ring/progress-ring';
import { StackBar } from '../../../shared/stack-bar/stack-bar';

interface Counts { total: number; completed: number; inProgress: number; notStarted: number; }
interface LearnerRow extends Counts { learner: Learner; percent: number; hoursPlanned: number; hoursDone: number; }
interface GroupRow extends Counts { name: string; percent: number; }
interface Insight { tone: 'good' | 'warn' | 'info'; title: string; text: string; }
type SortKey = 'percent' | 'name' | 'workload';

const pct = (part: number, whole: number): number => (whole > 0 ? Math.round((part / whole) * 100) : 0);
const round1 = (n: number): number => Math.round(n * 10) / 10;
const sumHours = (list: Assignment[]): number => list.reduce((sum, a) => sum + a.plannedHours, 0);

function tally(list: Assignment[]): Counts {
  let completed = 0;
  let inProgress = 0;
  let notStarted = 0;
  for (const a of list) {
    if (a.status === 'Completed') completed++;
    else if (a.status === 'In Progress') inProgress++;
    else notStarted++;
  }
  return { total: list.length, completed, inProgress, notStarted };
}

@Component({
  selector: 'app-dashboard',
  imports: [RouterLink, ProgressRing, StackBar],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css'
})
export class Dashboard implements OnInit {
  private assignmentApi = inject(AssignmentService);
  private learnerApi = inject(LearnerService);
  private activityApi = inject(ActivityService);

  initials = initials;

  summary = signal<CohortSummary | null>(null);
  learners = signal<Learner[]>([]);
  assignments = signal<Assignment[]>([]);
  activities = signal<Activity[]>([]);
  loading = signal(true);
  error = signal('');

  cohortFilter = signal('All');
  sortKey = signal<SortKey>('percent');

  // ── Scope (cohort filter) ────────────────────────
  cohorts = computed(() => [...new Set(this.learners().map((l) => l.cohort))].sort());

  scopedLearners = computed(() => {
    const filter = this.cohortFilter();
    return filter === 'All' ? this.learners() : this.learners().filter((l) => l.cohort === filter);
  });

  scopedAssignments = computed(() => {
    const ids = new Set(this.scopedLearners().map((l) => l.id));
    return this.assignments().filter((a) => ids.has(a.learnerId));
  });

  // ── Headline totals (server summary when viewing all cohorts) ─
  totals = computed(() => {
    const server = this.summary();
    if (this.cohortFilter() === 'All' && server) {
      return {
        learners: server.totalLearners,
        assignments: server.totalAssignments,
        completed: server.completedAssignments,
        inProgress: server.inProgressAssignments,
        notStarted: server.notStartedAssignments
      };
    }
    const c = tally(this.scopedAssignments());
    return {
      learners: this.scopedLearners().length,
      assignments: c.total,
      completed: c.completed,
      inProgress: c.inProgress,
      notStarted: c.notStarted
    };
  });

  percent = computed(() => pct(this.totals().completed, this.totals().assignments));

  avgPerLearner = computed(() =>
    this.totals().learners > 0 ? round1(this.totals().assignments / this.totals().learners) : 0
  );

  hours = computed(() => {
    const list = this.scopedAssignments();
    const planned = round1(sumHours(list));
    const done = round1(sumHours(list.filter((a) => a.status === 'Completed')));
    return { planned, done, percent: pct(done, planned) };
  });

  // ── Per learner ──────────────────────────────────
  rows = computed<LearnerRow[]>(() => {
    const byLearner = new Map<number, Assignment[]>();
    for (const a of this.assignments()) {
      const list = byLearner.get(a.learnerId) ?? [];
      list.push(a);
      byLearner.set(a.learnerId, list);
    }

    const rows: LearnerRow[] = this.scopedLearners().map((learner) => {
      const list = byLearner.get(learner.id) ?? [];
      const c = tally(list);
      return {
        learner,
        ...c,
        percent: pct(c.completed, c.total),
        hoursPlanned: round1(sumHours(list)),
        hoursDone: round1(sumHours(list.filter((a) => a.status === 'Completed')))
      };
    });

    const key = this.sortKey();
    return rows.sort((a, b) => {
      if (key === 'name') return a.learner.name.localeCompare(b.learner.name);
      if (key === 'workload') return b.total - a.total || a.learner.name.localeCompare(b.learner.name);
      return b.percent - a.percent || b.completed - a.completed || a.learner.name.localeCompare(b.learner.name);
    });
  });

  // ── Breakdowns ───────────────────────────────────
  byCohort = computed<GroupRow[]>(() => {
    const cohortOf = new Map(this.learners().map((l) => [l.id, l.cohort]));
    return this.group(this.assignments(), (a) => cohortOf.get(a.learnerId) ?? 'Unknown', this.cohorts())
      .sort((a, b) => a.name.localeCompare(b.name));
  });

  topActivities = computed<GroupRow[]>(() =>
    this.group(this.scopedAssignments(), (a) => a.activityTitle)
      .sort((a, b) => b.total - a.total || b.percent - a.percent || a.name.localeCompare(b.name))
      .slice(0, 5)
  );

  // ── Insights ─────────────────────────────────────
  insights = computed<Insight[]>(() => {
    const out: Insight[] = [];
    const rows = this.rows();
    if (rows.length === 0) return out;

    const active = rows.filter((r) => r.total > 0);
    const top = [...active].sort((a, b) => b.percent - a.percent || b.completed - a.completed)[0];
    if (top && top.completed > 0) {
      out.push({
        tone: 'good',
        title: 'Top performer',
        text: `${top.learner.name} has completed ${top.completed} of ${top.total} assignments (${top.percent}%).`
      });
    }

    const idle = active.filter((r) => r.completed === 0 && r.inProgress === 0);
    if (idle.length > 0) {
      out.push({
        tone: 'warn',
        title: 'Needs attention',
        text: `${idle.length} ${idle.length === 1 ? 'learner has' : 'learners have'} not started any assigned training: ${this.names(idle)}.`
      });
    }

    const unassigned = rows.filter((r) => r.total === 0);
    if (unassigned.length > 0) {
      out.push({
        tone: 'info',
        title: 'Nothing assigned',
        text: `${unassigned.length} ${unassigned.length === 1 ? 'learner has' : 'learners have'} no assignments yet: ${this.names(unassigned)}.`
      });
    }

    const t = this.totals();
    if (t.notStarted > 0) {
      out.push({
        tone: 'info',
        title: 'Backlog',
        text: `${t.notStarted} ${t.notStarted === 1 ? 'assignment is' : 'assignments are'} still not started (${this.share(t.notStarted)}% of all).`
      });
    }

    const remaining = round1(this.hours().planned - this.hours().done);
    if (remaining > 0) {
      out.push({ tone: 'info', title: 'Hours remaining', text: `${remaining} planned hours of training are still to be completed.` });
    }

    const assignedIds = new Set(this.assignments().map((a) => a.activityId));
    const unused = this.activities().filter((a) => !assignedIds.has(a.id));
    if (unused.length > 0) {
      out.push({
        tone: 'info',
        title: 'Unused activities',
        text: `${unused.length} ${unused.length === 1 ? 'activity has' : 'activities have'} not been assigned to anyone yet.`
      });
    }

    if (out.length === 0) {
      out.push({ tone: 'good', title: 'All caught up', text: 'Everything assigned has been completed.' });
    }
    return out;
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');

    forkJoin({
      summary: this.assignmentApi.getSummary(),
      learners: this.learnerApi.getAll(),
      activities: this.activityApi.getAll()
    })
      .pipe(
        switchMap((base) =>
          (base.learners.length
            ? forkJoin(base.learners.map((l) => this.learnerApi.getAssignments(l.id)))
            : of([] as Assignment[][])
          ).pipe(map((lists) => ({ ...base, assignments: lists.flat() })))
        )
      )
      .subscribe({
        next: ({ summary, learners, activities, assignments }) => {
          this.summary.set(summary);
          this.learners.set(learners);
          this.activities.set(activities);
          this.assignments.set(assignments);

          if (this.cohortFilter() !== 'All' && !learners.some((l) => l.cohort === this.cohortFilter())) {
            this.cohortFilter.set('All');
          }
          this.loading.set(false);
        },
        error: (err: HttpErrorResponse) => {
          this.error.set(errorText(err));
          this.loading.set(false);
        }
      });
  }

  onCohort(event: Event): void {
    this.cohortFilter.set((event.target as HTMLSelectElement).value);
  }

  share(count: number): number {
    return pct(count, this.totals().assignments);
  }

  // ── Private helpers ──────────────────────────────
  private group(list: Assignment[], keyOf: (a: Assignment) => string, seed: string[] = []): GroupRow[] {
    const buckets = new Map<string, Assignment[]>();
    for (const key of seed) {
      buckets.set(key, []);
    }
    for (const a of list) {
      const key = keyOf(a);
      const bucket = buckets.get(key) ?? [];
      bucket.push(a);
      buckets.set(key, bucket);
    }
    return [...buckets.entries()].map(([name, items]) => {
      const c = tally(items);
      return { name, ...c, percent: pct(c.completed, c.total) };
    });
  }

  private names(rows: LearnerRow[]): string {
    const shown = rows.slice(0, 3).map((r) => r.learner.name).join(', ');
    return rows.length > 3 ? `${shown} and ${rows.length - 3} more` : shown;
  }
}