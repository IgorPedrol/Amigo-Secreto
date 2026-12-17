import type { ProblemDetail, RevelacaoResponse, RevealError } from '../types/reveal';

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL ?? '').replace(/\/$/, '');

export class RevealApiError extends Error {
  readonly revealError: RevealError;

  constructor(revealError: RevealError) {
    super(revealError.message);
    this.name = 'RevealApiError';
    this.revealError = revealError;
  }
}

export async function revelarAmigoSecreto(token: string): Promise<RevelacaoResponse> {
  let response: Response;

  try {
    response = await fetch(`${API_BASE_URL}/api/v1/revelar`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'application/json',
      },
      body: JSON.stringify({ token }),
    });
  } catch {
    throw new RevealApiError({
      code: 'NETWORK_ERROR',
      title: 'Sem conexão com o servidor',
      message: 'Não conseguimos abrir seu presente agora. Verifique sua internet e tente novamente.',
      canRetry: true,
    });
  }

  if (response.ok) {
    return (await response.json()) as RevelacaoResponse;
  }

  const problem = await parseProblemDetail(response);

  if (response.status === 410) {
    throw new RevealApiError({
      code: 'EXPIRED_TOKEN',
      title: 'Convite expirado',
      message: problem?.detail ?? 'Este link de amigo secreto já passou da data de validade.',
      canRetry: false,
    });
  }

  if (response.status === 400) {
    throw new RevealApiError({
      code: 'INVALID_TOKEN',
      title: 'Convite inválido',
      message:
        problem?.detail ??
        'Este link parece estar incompleto ou foi alterado. Peça ao organizador para reenviar.',
      canRetry: false,
    });
  }

  throw new RevealApiError({
    code: 'NETWORK_ERROR',
    title: 'Ops, algo deu errado',
    message: problem?.detail ?? 'Não foi possível revelar seu amigo secreto agora. Tente novamente.',
    canRetry: true,
  });
}

async function parseProblemDetail(response: Response): Promise<ProblemDetail | null> {
  try {
    return (await response.json()) as ProblemDetail;
  } catch {
    return null;
  }
}
