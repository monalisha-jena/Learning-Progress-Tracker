import { Routes } from '@angular/router';
import { guestGuard, loggedInGuard, roleGuard } from './core/guards/guards';
import { Shell } from './shared/shell/shell';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    title: 'Learning Progress Tracker',
    loadComponent: () => import('./features/landing/landing').then((m) => m.Landing)
  },
  {
    path: 'login',
    title: 'Sign in',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/login/login').then((m) => m.Login)
  },
  {
    path: 'change-password',
    title: 'Change password',
    canActivate: [loggedInGuard],
    loadComponent: () =>
      import('./features/auth/change-password/change-password').then((m) => m.ChangePassword)
  },
  {
    path: '',
    component: Shell,
    children: [
      {
        path: 'coordinator/dashboard',
        title: 'Dashboard',
        canActivate: [roleGuard('COORDINATOR')],
        loadComponent: () =>
          import('./features/coordinator/dashboard/dashboard').then((m) => m.Dashboard)
      },
      {
        path: 'coordinator/activities',
        title: 'Activities',
        canActivate: [roleGuard('COORDINATOR')],
        loadComponent: () =>
          import('./features/coordinator/activities/activities').then((m) => m.Activities)
      },
      {
        path: 'coordinator/learners',
        title: 'Learners',
        canActivate: [roleGuard('COORDINATOR')],
        loadComponent: () =>
          import('./features/coordinator/learners/learners').then((m) => m.Learners)
      },
      {
        path: 'coordinator/learners/:id',
        title: 'Learner progress',
        canActivate: [roleGuard('COORDINATOR')],
        loadComponent: () =>
          import('./features/coordinator/learner-detail/learner-detail').then((m) => m.LearnerDetail)
      },
      {
        path: 'my-training',
        title: 'My training',
        canActivate: [roleGuard('CANDIDATE')],
        loadComponent: () =>
          import('./features/candidate/my-training/my-training').then((m) => m.MyTraining)
      }
    ]
  },
  { path: '**', redirectTo: '' }
];