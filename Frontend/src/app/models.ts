export interface AuthPayload { name?: string; email: string; password: string; }
export interface CurrentUser { id: number; name: string; email: string; role: 'USER' | 'ADMIN' | string; }
export interface UserProfile { age: number; income: number; caste: string; occupation: string; state: string; name?: string; email?: string; }
export interface Scheme { id: number; name: string; description?: string | null; minIncome?: number | null; maxIncome?: number | null; caste?: string | null; state?: string | null; minAge?: number | null; maxAge?: number | null; occupation?: string | null; }
export interface EligibleScheme { id?: number; name: string; description?: string | null; minIncome?: number | null; maxIncome?: number | null; caste?: string | null; state?: string | null; minAge?: number | null; maxAge?: number | null; occupation?: string | null; score: number; }
export interface SchemeRulePayload { fieldName: string; operator: string; value: string; }
export interface SchemeRule { id: number; schemeId: number; fieldName: string; operator: string; value: string; }
