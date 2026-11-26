import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Assignment, CandidateCredentials, CreateCandidateRequest, Learner } from '../models/models';

@Injectable({ providedIn: 'root' })
export class LearnerService {
  private http = inject(HttpClient);
  private readonly url = '/api/v1/learners';

  getAll(): Observable<Learner[]> {
    return this.http.get<Learner[]>(this.url);
  }

  create(request: CreateCandidateRequest): Observable<CandidateCredentials> {
    return this.http.post<CandidateCredentials>(this.url, request);
  }

  resetPassword(id: number): Observable<CandidateCredentials> {
    return this.http.post<CandidateCredentials>(`${this.url}/${id}/reset-password`, {});
  }

  getAssignments(id: number): Observable<Assignment[]> {
    return this.http.get<Assignment[]>(`${this.url}/${id}/assignments`);
  }
}