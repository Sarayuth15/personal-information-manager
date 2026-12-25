/** Envelope returned by every backend endpoint (see docs/api.md). */
export type ApiResponse<T> =
  | { success: true; data: T; timestamp: string }
  | { success: false; error: ApiError; timestamp: string };

export interface ApiError {
  code: string;
  message: string;
  details?: { field: string; message: string }[];
}

/** Zero-based page of results. */
export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}
