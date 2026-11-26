import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  Assignment,
  AssignmentRequest,
  AssignmentStatus,
  CohortSummary
} from '../models/models';

@Injectable({ providedIn: 'root' })
export class AssignmentService {
  private http = inject(HttpClient);

  create(request: AssignmentRequest): Observable<Assignment> {
    return this.http.post<Assignment>('/api/v1/assignments', request);
  }

  updateStatus(id: number, status: AssignmentStatus): Observable<Assignment> {
    return this.http.patch<Assignment>(`/api/v1/assignments/${id}/status`, { status });
  }

  getMine(): Observable<Assignment[]> {
    return this.http.get<Assignment[]>('/api/v1/me/assignments');
  }

  getSummary(): Observable<CohortSummary> {
    return this.http.get<CohortSummary>('/api/v1/cohort-summary');
  }
}