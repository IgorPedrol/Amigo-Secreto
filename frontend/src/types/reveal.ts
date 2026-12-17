export interface RevelacaoResponse {
  participante: string;
  amigoSecreto: string;
  nomeEvento: string;
  valorSugerido: string | null;
}

export interface ProblemDetail {
  title?: string;
  status?: number;
  detail?: string;
}

export type RevealErrorCode = 'MISSING_TOKEN' | 'INVALID_TOKEN' | 'EXPIRED_TOKEN' | 'NETWORK_ERROR';

export interface RevealError {
  code: RevealErrorCode;
  title: string;
  message: string;
  canRetry: boolean;
}
