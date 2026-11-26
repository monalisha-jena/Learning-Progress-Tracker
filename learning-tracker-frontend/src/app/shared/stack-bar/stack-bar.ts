import { Component, computed, input } from '@angular/core';

@Component({
  selector: 'app-stack-bar',
  template: `
    <div class="bar" [class.thick]="thick()" role="img" [attr.aria-label]="label()" [attr.title]="label()">
      @if (total() > 0) {
        <i class="c" [style.width.%]="share(completed())"></i>
        <i class="p" [style.width.%]="share(inProgress())"></i>
        <i class="n" [style.width.%]="share(notStarted())"></i>
      }
    </div>
  `,
  styles: [`
    .bar { display: flex; height: 8px; background: #e3e8e1; border-radius: 1px; overflow: hidden; }
    .bar.thick { height: 12px; }
    i { display: block; height: 100%; }
    .c { background: var(--brand); }
    .p { background: var(--accent); }
    .n { background: #b8c1ba; }
  `]
})
export class StackBar {
  completed = input(0);
  inProgress = input(0);
  notStarted = input(0);
  thick = input(false);

  total = computed(() => this.completed() + this.inProgress() + this.notStarted());
  label = computed(() =>
    this.total() === 0
      ? 'No assignments'
      : `${this.completed()} completed, ${this.inProgress()} in progress, ${this.notStarted()} not started`
  );

  share(part: number): number {
    return this.total() > 0 ? (part / this.total()) * 100 : 0;
  }
}