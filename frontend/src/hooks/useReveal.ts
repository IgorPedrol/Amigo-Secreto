import { useCallback, useState } from 'react';
import { RevealApiError, revelarAmigoSecreto } from '../services/revealApi';
import type { RevelacaoResponse, RevealError } from '../types/reveal';

export type RevealState =
  | { status: 'closed' }
  | { status: 'loading'; wasHidden: boolean; slowServer: boolean }
  | { status: 'revealed'; data: RevelacaoResponse }
  | { status: 'hidden'; data: RevelacaoResponse }
  | { status: 'error'; error: RevealError };

const RUMMAGE_MIN_DURATION_MS = 1150;
const REOPEN_RUMMAGE_DURATION_MS = 650;
const COLD_START_HINT_DELAY_MS = 4000;

function wait(ms: number): Promise<void> {
  return new Promise((resolve) => window.setTimeout(resolve, ms));
}

export function useReveal(token: string | null) {
  const [state, setState] = useState<RevealState>(() =>
    token
      ? { status: 'closed' }
      : {
          status: 'error',
          error: {
            code: 'MISSING_TOKEN',
            title: 'Nenhum convite encontrado',
            message:
              'Abra o link exclusivo que você recebeu no WhatsApp para descobrir quem é o seu amigo secreto.',
            canRetry: false,
          },
        }
  );

  const reveal = useCallback(async () => {
    if (!token) return;

    if (state.status === 'hidden') {
      const cachedData = state.data;
      setState({ status: 'loading', wasHidden: true, slowServer: false });
      await wait(REOPEN_RUMMAGE_DURATION_MS);
      setState({ status: 'revealed', data: cachedData });
      return;
    }

    setState({ status: 'loading', wasHidden: false, slowServer: false });

    const slowTimer = window.setTimeout(() => {
      setState((current) =>
        current.status === 'loading' ? { ...current, slowServer: true } : current
      );
    }, COLD_START_HINT_DELAY_MS);

    try {
      const [data] = await Promise.all([
        revelarAmigoSecreto(token),
        wait(RUMMAGE_MIN_DURATION_MS),
      ]);
      window.clearTimeout(slowTimer);
      setState({ status: 'revealed', data });
    } catch (err) {
      window.clearTimeout(slowTimer);
      if (err instanceof RevealApiError) {
        setState({ status: 'error', error: err.revealError });
        return;
      }

      setState({
        status: 'error',
        error: {
          code: 'NETWORK_ERROR',
          title: 'Erro inesperado',
          message: 'Não foi possível abrir o convite. Tente novamente em instantes.',
          canRetry: true,
        },
      });
    }
  }, [token, state]);

  const hide = useCallback(() => {
    setState((current) =>
      current.status === 'revealed' ? { status: 'hidden', data: current.data } : current
    );
  }, []);

  return { state, reveal, hide };
}
