import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { API_BASE_URL } from './api-base-url';
import { CreateQuestRequest, Dashboard, Quest } from './api.types';

@Injectable({ providedIn: 'root' })
export class DashboardService {
  private readonly http = inject(HttpClient);

  getDashboard() {
    return this.http.get<Dashboard>(`${API_BASE_URL}/dashboard`);
  }

  createQuest(request: CreateQuestRequest) {
    return this.http.post<Quest>(`${API_BASE_URL}/quests`, request);
  }

  completeQuest(questId: string) {
    return this.http.post<Quest>(`${API_BASE_URL}/quests/${questId}/complete`, {});
  }
}
