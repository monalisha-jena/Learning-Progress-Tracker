import { Component, input, output } from '@angular/core';
import { AssignmentStatus } from '../../core/models/models';

@Component({
  selector: 'app-status-switch',
  template: `
    <div class="switch" role="group" aria-label="Update status">
      @for (s of options; track s) {
        <button type="button" [attr.data-status]="s" [class.active]="s === status()"
                [attr.aria-pressed]="s === status()" [disabled]="disabled()" (click)="pick(s)">
          {{ s }}
        </button>
      }
    </div>
  `,
  styles: [`
    .switch { display: inline-flex; flex-wrap: wrap; border: 1px solid var(--line-strong); border-radius: 3px; background: #fff; overflow: hidden; }
    button { border: 0; border-right: 1px solid var(--line-strong); background: #fff; font: inherit;
             font-family: var(--font-mono); font-size: 0.72rem; font-weight: 500; letter-spacing: 0.06em;
             text-transform: uppercase; color: var(--ink-soft); padding: 9px 12px; cursor: pointer; }
    button:last-child { border-right: 0; }
    button:hover:not(:disabled):not(.active) { background: #eef1ec; }
    button:disabled { cursor: not-allowed; opacity: 0.6; }
    button.active[data-status='Not Started'] { background: #3d4642; color: #fff; }
    button.active[data-status='In Progress'] { background: var(--accent); color: #1b1200; }
    button.active[data-status='Completed'] { background: var(--brand); color: var(--ink); }
  `]
})
export class StatusSwitch {
  status = input.required<AssignmentStatus>();
  disabled = input(false);
  changed = output<AssignmentStatus>();

  options: AssignmentStatus[] = ['Not Started', 'In Progress', 'Completed'];

  pick(status: AssignmentStatus): void {
    if (status !== this.status()) {
      this.changed.emit(status);
    }
  }
}