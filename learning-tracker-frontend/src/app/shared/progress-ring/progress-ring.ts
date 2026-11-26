import { Component, computed, input } from '@angular/core';

const RADIUS = 54;
const CIRC = 2 * Math.PI * RADIUS;

@Component({
  selector: 'app-progress-ring',
  template: `
    <svg [attr.width]="size()" [attr.height]="size()" viewBox="0 0 140 140" role="img"
         [attr.aria-label]="percent() + ' percent completed'">
      <g transform="rotate(-90 70 70)" fill="none" stroke-width="14">
        <circle cx="70" cy="70" r="54" stroke="#e3e8e1" />
        @if (inProgressLen() > 0) {
          <circle cx="70" cy="70" r="54" stroke="#e8a317"
                  [attr.stroke-dasharray]="inProgressLen() + ' ' + circ"
                  [attr.stroke-dashoffset]="-completedLen()" />
        }
        @if (completedLen() > 0) {
          <circle cx="70" cy="70" r="54" stroke="#86bc25"
                  [attr.stroke-dasharray]="completedLen() + ' ' + circ" />
        }
      </g>
      <text x="70" y="77" text-anchor="middle" font-size="26" font-weight="600" fill="#0b0f0e"
            font-family="IBM Plex Mono, Consolas, monospace">{{ percent() }}%</text>
    </svg>
  `
})
export class ProgressRing {
  completed = input(0);
  inProgress = input(0);
  total = input(0);
  size = input(150);

  circ = CIRC;
  percent = computed(() => (this.total() > 0 ? Math.round((this.completed() / this.total()) * 100) : 0));
  completedLen = computed(() => (this.total() > 0 ? (this.completed() / this.total()) * CIRC : 0));
  inProgressLen = computed(() => (this.total() > 0 ? (this.inProgress() / this.total()) * CIRC : 0));
}