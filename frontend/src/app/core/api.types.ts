export type QuestDifficulty = 'FOCUS' | 'CHALLENGE';
export type QuestStatus = 'ACTIVE' | 'COMPLETED';

export interface AuthResponse {
  accessToken: string;
  expiresInSeconds: number;
  displayName: string;
}

export interface AuthSession {
  accessToken: string;
  displayName: string;
  expiresAt: number;
}

export interface Quest {
  id: string;
  title: string;
  subject: string;
  difficulty: QuestDifficulty;
  status: QuestStatus;
  xpReward: number;
  createdAt: string;
  completedAt: string | null;
}

export interface Dashboard {
  displayName: string;
  level: number;
  totalXp: number;
  xpIntoLevel: number;
  xpToNextLevel: number;
  progressPercent: number;
  activeQuests: number;
  completedQuests: number;
  recentQuests: Quest[];
}

export interface CreateQuestRequest {
  title: string;
  subject: string;
  difficulty: QuestDifficulty;
}
