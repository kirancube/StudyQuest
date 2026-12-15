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

export type AssessmentType = 'QUIZ' | 'CAT1' | 'CAT2' | 'FAT' | 'MOCK';
export type ExamAttemptStatus = 'IN_PROGRESS' | 'SUBMITTED' | 'TIMED_OUT';

export interface CreateAssessmentQuestionRequest {
  prompt: string;
  options: string[];
  correctOptionIndex: number;
  points: number;
}

export interface CreateAssessmentRequest {
  title: string;
  semesterSubjectId: string;
  type: AssessmentType;
  durationMinutes: number;
  questions: CreateAssessmentQuestionRequest[];
}

export interface AssessmentSummary {
  id: string;
  semesterSubjectId: string;
  title: string;
  type: AssessmentType;
  durationMinutes: number;
  questionCount: number;
  createdAt: string;
}

export interface AssessmentOption {
  id: string;
  text: string;
}

export interface AssessmentQuestion {
  id: string;
  prompt: string;
  points: number;
  options: AssessmentOption[];
}

export interface AssessmentDetail extends AssessmentSummary {
  questions: AssessmentQuestion[];
}

export interface StartExamAttemptResponse {
  id: string;
  assessmentId: string;
  assessmentTitle: string;
  startedAt: string;
  expiresAt: string;
  questions: AssessmentQuestion[];
}

export interface AssessmentAnswerSubmission {
  questionId: string;
  selectedOptionId: string | null;
}

export interface ExamAnswerReview {
  questionId: string;
  prompt: string;
  selectedOptionId: string | null;
  selectedOptionText: string | null;
  correctOptionId: string;
  correctOptionText: string;
  correct: boolean;
  pointsAwarded: number;
  maxPoints: number;
}

export interface ExamAttemptResult {
  id: string;
  assessmentId: string;
  assessmentTitle: string;
  status: ExamAttemptStatus;
  earnedPoints: number;
  maxPoints: number;
  scorePercent: number;
  finishedAt: string | null;
  answers: ExamAnswerReview[];
}

export interface ExamAttemptHistory {
  id: string;
  assessmentId: string;
  assessmentTitle: string;
  assessmentType: AssessmentType;
  status: ExamAttemptStatus;
  earnedPoints: number;
  maxPoints: number;
  scorePercent: number;
  startedAt: string;
  finishedAt: string;
}

export type Weekday =
  'MONDAY' | 'TUESDAY' | 'WEDNESDAY' | 'THURSDAY' | 'FRIDAY' | 'SATURDAY' | 'SUNDAY';
export type CalendarEventType = 'EXAM' | 'ASSIGNMENT' | 'PROJECT' | 'STUDY_SESSION' | 'OTHER';
export type StudyTaskStatus = 'OPEN' | 'COMPLETED';

export interface TimetableEntry {
  id: string;
  semesterSubjectId: string | null;
  title: string;
  location: string | null;
  dayOfWeek: Weekday;
  startTime: string;
  endTime: string;
  activeFrom: string;
  activeUntil: string;
  createdAt: string;
}

export interface CreateTimetableEntryRequest {
  title: string;
  location: string | null;
  semesterSubjectId: string | null;
  dayOfWeek: Weekday;
  startTime: string;
  endTime: string;
  activeFrom: string;
  activeUntil: string;
}

export interface CalendarEvent {
  id: string;
  semesterSubjectId: string | null;
  title: string;
  details: string | null;
  eventType: CalendarEventType;
  startsAt: string;
  endsAt: string;
  reminderAt: string | null;
  createdAt: string;
}

export interface CreateCalendarEventRequest {
  title: string;
  details: string | null;
  eventType: CalendarEventType;
  semesterSubjectId: string | null;
  startsAt: string;
  endsAt: string;
  reminderAt: string | null;
}

export interface StudyTask {
  id: string;
  semesterSubjectId: string | null;
  title: string;
  details: string | null;
  dueAt: string;
  reminderAt: string | null;
  status: StudyTaskStatus;
  createdAt: string;
  completedAt: string | null;
}

export interface CreateStudyTaskRequest {
  title: string;
  details: string | null;
  semesterSubjectId: string | null;
  dueAt: string;
  reminderAt: string | null;
}
