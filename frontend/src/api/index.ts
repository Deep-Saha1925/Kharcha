import { request } from './client';
import type {
  BudgetStatus,
  Category,
  Expense,
  ExpenseInput,
  Page,
  Series,
  Summary,
  TokenResponse,
  User,
} from './types';

export interface ExpenseQuery {
  from?: string;
  to?: string;
  categoryId?: number;
  page: number;
  size: number;
}

function qs(params: Record<string, string | number | undefined>): string {
  const q = new URLSearchParams();
  for (const [k, v] of Object.entries(params)) {
    if (v !== undefined && v !== '') q.set(k, String(v));
  }
  return q.toString();
}

export const api = {
  // auth (public)
  login: (email: string, password: string) =>
    request<TokenResponse>('/auth/login', { method: 'POST', body: { email, password }, auth: false }),
  register: (email: string, password: string) =>
    request<User>('/auth/register', { method: 'POST', body: { email, password }, auth: false }),
  logout: (refreshToken: string) =>
    request<void>('/auth/logout', { method: 'POST', body: { refreshToken }, auth: false }),
  me: () => request<User>('/users/me'),

  // categories
  categories: () => request<Category[]>('/categories'),
  createCategory: (name: string) =>
    request<Category>('/categories', { method: 'POST', body: { name } }),

  // expenses
  expenses: (q: ExpenseQuery) => request<Page<Expense>>(`/expenses?${qs({ ...q })}`),
  createExpense: (input: ExpenseInput) =>
    request<Expense>('/expenses', { method: 'POST', body: input }),
  updateExpense: (id: number, input: ExpenseInput) =>
    request<Expense>(`/expenses/${id}`, { method: 'PUT', body: input }),
  deleteExpense: (id: number) => request<void>(`/expenses/${id}`, { method: 'DELETE' }),

  // budgets
  budgetStatus: (month: string, zone: string) =>
    request<BudgetStatus[]>(`/budgets/status?${qs({ month, zone })}`),
  createBudget: (categoryId: number | null, limitMinor: number) =>
    request<unknown>('/budgets', { method: 'POST', body: { categoryId, limitMinor } }),
  updateBudget: (id: number, limitMinor: number) =>
    request<unknown>(`/budgets/${id}`, { method: 'PUT', body: { limitMinor } }),
  deleteBudget: (id: number) => request<void>(`/budgets/${id}`, { method: 'DELETE' }),

  // reports
  summary: (month: string, zone: string, currency: string) =>
    request<Summary>(`/reports/summary?${qs({ month, zone, currency })}`),
  daily: (month: string, zone: string, currency: string) =>
    request<Series>(`/reports/daily?${qs({ month, zone, currency })}`),
};
