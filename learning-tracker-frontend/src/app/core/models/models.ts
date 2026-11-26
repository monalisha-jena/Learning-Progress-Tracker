export type Role = 'COORDINATOR' | 'CANDIDATE';
export type AssignmentStatus = 'Not Started' | 'In Progress' | 'Completed';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  role: Role;
  mustChangePassword: boolean;
  email: string;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

export interface Activity {
  id: number;
  title: string;
  topic: string;
  plannedHours: number;
}

export interface ActivityRequest {
  title: string;
  topic: string;
  plannedHours: number;
}

export interface Learner {
  id: number;
  name: string;
  cohort: string;
  email: string;
}

export interface CreateCandidateRequest {
  name: string;
  email: string;
  cohort: string;
}

export interface CandidateCredentials {
  learnerId: number;
  name: string;
  cohort: string;
  username: string;
  temporaryPassword: string;
  temporaryPasswordExpiresAt: string;
}

export interface Assignment {
  id: number;
  learnerId: number;
  learnerName: string;
  activityId: number;
  activityTitle: string;
  activityTopic: string;
  plannedHours: number;
  status: AssignmentStatus;
}

export interface CohortSummary {
  totalLearners: number;
  totalAssignments: number;
  completedAssignments: number;
  inProgressAssignments: number;
  notStartedAssignments: number;
}

export interface AssignmentRequest {
  learnerId: number;
  activityId: number;
}