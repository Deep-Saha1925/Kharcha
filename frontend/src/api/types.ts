export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
}

export interface User {
  id: number;
  email: string;
  createdAt: string;
}

export interface Category {
  id: number;
  name: string;
}

export type CategorizationStatus = 'NOT_NEEDED' | 'PENDING' | 'DONE';

export interface Expense {
  id: number;
  amountMinor: number;
  currency: string;
  categoryId: number | null;
  merchant: string | null;
  description: string | null;
  spentAt: string;
  source: string;
  createdAt: string;
  categorizationStatus: CategorizationStatus;
}

export interface ExpenseInput {
  amountMinor: number;
  currency: string;
  categoryId: number | null;
  merchant: string | null;
  description: string | null;
  spentAt: string;
}

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface BudgetStatus {
  budgetId: number;
  categoryId: number | null;
  currency: string;
  limitMinor: number;
  spentMinor: number;
  remainingMinor: number;
  percentUsed: number;
  overBudget: boolean;
}

export interface CategoryBreakdown {
  categoryId: number | null;
  categoryName: string;
  totalMinor: number;
  percentOfTotal: number;
}

export interface Summary {
  month: string;
  currency: string;
  zone: string;
  totalMinor: number;
  previousMonthTotalMinor: number;
  changePercent: number | null;
  byCategory: CategoryBreakdown[];
}

export interface Point {
  label: string;
  totalMinor: number;
}

export interface Series {
  currency: string;
  zone: string;
  points: Point[];
}
