import { resolveStockingTheme } from './components/ChristmasStocking';
import { ErrorCard } from './components/ErrorCard';
import { FestiveDecorations } from './components/FestiveDecorations';
import { GiftBoxCard } from './components/GiftBoxCard';
import { RevealedCard } from './components/RevealedCard';
import { Snowfall } from './components/Snowfall';
import { useReveal } from './hooks/useReveal';

function extractTokenFromLocation(): string | null {
  const pathname = window.location.pathname.replace(/\/+$/, '');
  const match = pathname.match(/^\/r\/([^/]+)$/);
  if (match?.[1]) {
    return decodeURIComponent(match[1]);
  }

  const hashToken = window.location.hash.replace(/^#\/?/, '').trim();
  if (hashToken) {
    return decodeURIComponent(hashToken);
  }

  return null;
}

function extractStockingParam(): string | null {
  return new URLSearchParams(window.location.search).get('m');
}

export function App() {
  const token = extractTokenFromLocation();
  const stockingTheme = resolveStockingTheme(extractStockingParam(), token);
  const { state, reveal, hide } = useReveal(token);

  return (
    <main className="page">
      <FestiveDecorations />
      <Snowfall />

      <div className="content-shell">
        {state.status === 'closed' && (
          <GiftBoxCard
            loading={false}
            stockingTheme={stockingTheme}
            onReveal={reveal}
          />
        )}

        {state.status === 'loading' && (
          <GiftBoxCard
            loading={true}
            slowServer={state.slowServer}
            wasHidden={state.wasHidden}
            stockingTheme={stockingTheme}
            onReveal={reveal}
          />
        )}

        {state.status === 'hidden' && (
          <GiftBoxCard
            loading={false}
            wasHidden={true}
            stockingTheme={stockingTheme}
            onReveal={reveal}
          />
        )}

        {state.status === 'revealed' && (
          <RevealedCard data={state.data} onHide={hide} />
        )}

        {state.status === 'error' && (
          <ErrorCard error={state.error} onRetry={reveal} />
        )}

        <footer className="footer">
          <span>NoPeek - Secret Santa · Sorteio 100% Seguro.</span>
        </footer>
      </div>
    </main>
  );
}

export default App;
