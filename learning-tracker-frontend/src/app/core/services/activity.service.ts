import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Activity, ActivityRequest } from '../models/models';

@Injectable({ providedIn: 'root' })
export class ActivityService {
  private http = inject(HttpClient);
  private readonly url = '/api/v1/activities';

  getAll(): Observable<Activity[]> {
    return this.http.get<Activity[]>(this.url);
  }

  create(request: ActivityRequest): Observable<Activity> {
    return this.http.post<Activity>(this.url, request);
  }

  update(id: number, request: ActivityRequest): Observable<Activity> {
    return this.http.put<Activity>(`${this.url}/${id}`, request);
  }
}