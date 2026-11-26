import { Component, input } from '@angular/core';

@Component({
  selector: 'app-logo',
  template: `
    <svg [attr.width]="size()" [attr.height]="size()" viewBox="0 0 48 48" aria-hidden="true">
      <rect width="48" height="48" rx="11" fill="#86BC25" />
      <circle cx="17" cy="20" r="3.2" fill="#0B0F0E" />
      <circle cx="31" cy="20" r="3.2" fill="#0B0F0E" />
      <circle cx="10.5" cy="27.5" r="2.6" fill="#0B0F0E" fill-opacity="0.14" />
      <circle cx="37.5" cy="27.5" r="2.6" fill="#0B0F0E" fill-opacity="0.14" />
      <path d="M14.5 29.5c2.6 5.8 16.4 5.8 19 0" fill="none" stroke="#0B0F0E"
            stroke-width="3.6" stroke-linecap="round" />
    </svg>
  `,
  styles: [`:host { display: inline-flex; line-height: 0; }`]
})
export class Logo {
  size = input(36);
}