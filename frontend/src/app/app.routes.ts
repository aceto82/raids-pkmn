import { Routes } from '@angular/router';

import { GymComponent } from './component/gym/gym.component';
import { GymsComponent } from './component/gyms/gyms.component';
import { RaidsComponent } from './component/raids/raids.component';
import { gymSelectedGuard } from './gym-selected.guard';

export const routes: Routes = [
  { path: '', component: GymsComponent },
  { path: 'formato', component: GymComponent, canActivate: [gymSelectedGuard] },
  { path: 'raids', component: RaidsComponent },
];
