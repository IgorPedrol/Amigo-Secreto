import { Eye, Gift, Loader2 } from 'lucide-react';
import { CardSnowCap } from './CardSnowCap';
import { ChristmasStocking, type StockingThemeId } from './ChristmasStocking';

interface GiftBoxCardProps {
  loading: boolean;
  slowServer?: boolean;
  wasHidden?: boolean;
  stockingTheme: StockingThemeId;
  onReveal: () => void;
}

export function GiftBoxCard({
  loading,
  slowServer = false,
  wasHidden = false,
  stockingTheme,
  onReveal,
}: GiftBoxCardProps) {
  return (
    <section className="card card-enter" aria-live="polite">
      <CardSnowCap />
      <div className="badge">
        <span>Amigo Secreto de Natal</span>
      </div>

      <button
        type="button"
        className={`gift-trigger ${loading ? 'is-opening' : ''}`}
        onClick={onReveal}
        disabled={loading}
        aria-label="Vasculhar meia de Natal do amigo secreto"
      >
        <div className="gift-glow" aria-hidden="true" />
        <ChristmasStocking theme={stockingTheme} isRummaging={loading} />
      </button>

      <h1 className="card-title">
        {wasHidden ? 'Amigo Escondido' : 'Hora da Revelação!'}
      </h1>

      <p className="card-subtitle">
        {wasHidden
          ? 'Toque na meia quando estiver em um lugar seguro para ver novamente.'
          : 'Toque na meia de Natal ou no botão abaixo para descobrir quem você tirou neste sorteio.'}
      </p>

      <div className="privacy-notice">
        <Eye size={16} aria-hidden="true" />
        <span>Olhe ao redor antes de abrir para evitar spoilers!</span>
      </div>

      <button
        type="button"
        className="btn-primary"
        onClick={onReveal}
        disabled={loading}
      >
        {loading ? (
          <>
            <Loader2 size={18} className="spin" aria-hidden="true" />
            <span>{slowServer ? 'Acordando servidor natalino...' : 'Vasculhando a meia...'}</span>
          </>
        ) : (
          <>
            <Gift size={18} aria-hidden="true" />
            <span>{wasHidden ? 'Mostrar novamente' : 'Revelar amigo secreto'}</span>
          </>
        )}
      </button>
    </section>
  );
}
