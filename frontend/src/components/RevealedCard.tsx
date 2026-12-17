import { EyeOff, Gift, Sparkles, Tag } from 'lucide-react';
import type { RevelacaoResponse } from '../types/reveal';
import { CardSnowCap } from './CardSnowCap';

interface RevealedCardProps {
  data: RevelacaoResponse;
  onHide: () => void;
}

export function RevealedCard({ data, onHide }: RevealedCardProps) {
  return (
    <section className="card card-revealed card-enter" aria-live="polite">
      <CardSnowCap />
      <div className="sparkles-burst" aria-hidden="true">
        {Array.from({ length: 12 }, (_, index) => (
          <span key={index} className={`burst-particle burst-${index}`} />
        ))}
      </div>

      <div className="badge badge-gold">
        <Sparkles size={14} aria-hidden="true" />
        <span>{data.nomeEvento}</span>
      </div>

      <p className="greeting">Olá, {data.participante}!</p>
      <p className="reveal-label">Seu amigo secreto é:</p>

      <div className="secret-name-frame">
        <Gift size={22} className="secret-name-icon" aria-hidden="true" />
        <h1 className="secret-name">{data.amigoSecreto}</h1>
      </div>

      {data.valorSugerido && (
        <div className="budget-pill">
          <Tag size={15} aria-hidden="true" />
          <span>Valor sugerido: <strong>{data.valorSugerido}</strong></span>
        </div>
      )}

      <p className="card-footnote">
        Guarde bem esse segredo! Nenhum dado deste sorteio fica salvo em servidores.
      </p>

      <button type="button" className="btn-secondary" onClick={onHide}>
        <EyeOff size={17} aria-hidden="true" />
        <span>Esconder resultado</span>
      </button>
    </section>
  );
}
