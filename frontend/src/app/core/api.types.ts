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

export type MaterialType = 'NOTES' | 'SLIDES' | 'VIDEO' | 'LINK' | 'OTHER';

export interface AcademicYear {
  id: string;
  name: string;
  startDate: string;
  endDate: string;
  createdAt: string;
}

export interface Semester {
  id: string;
  academicYearId: string;
  name: string;
  startDate: string;
  endDate: string;
  subjectCount: number;
}

export interface AcademicSubject {
  id: string;
  semesterSubjectId: string;
  name: string;
  code: string | null;
  color: string;
}

export interface SyllabusTopic {
  id: string;
  title: string;
  sortOrder: number;
  completed: boolean;
  createdAt: string;
  completedAt: string | null;
}

export interface AcademicMaterial {
  id: string;
  title: string;
  url: string;
  resourceType: MaterialType;
  createdAt: string;
}

export interface AcademicSubjectDetail extends AcademicSubject {
  syllabusTopics: SyllabusTopic[];
  materials: AcademicMaterial[];
}

export interface CreateAcademicYearRequest {
  name: string;
  startDate: string;
  endDate: string;
}

export interface CreateSemesterRequest {
  name: string;
  startDate: string;
  endDate: string;
}

export interface CreateSubjectRequest {
  name: string;
  code: string | null;
  color: string;
}

export interface CreateMaterialRequest {
  title: string;
  url: string;
  resourceType: MaterialType;
}
