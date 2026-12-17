import { AlertCircle, Clock, RefreshCw, ShieldAlert } from 'lucide-react';
import type { RevealError } from '../types/reveal';
import { CardSnowCap } from './CardSnowCap';

interface ErrorCardProps {
  error: RevealError;
  onRetry: () => void;
}

export function ErrorCard({ error, onRetry }: ErrorCardProps) {
  const Icon =
    error.code === 'EXPIRED_TOKEN'
      ? Clock
      : error.code === 'INVALID_TOKEN'
        ? ShieldAlert
        : AlertCircle;

  return (
    <section className="card card-enter" role="alert">
      <CardSnowCap />
      <div className="error-icon-wrap" aria-hidden="true">
        <Icon size={28} />
      </div>

      <h1 className="card-title">{error.title}</h1>
      <p className="card-subtitle">{error.message}</p>

      {error.canRetry && (
        <button type="button" className="btn-primary" onClick={onRetry}>
          <RefreshCw size={18} aria-hidden="true" />
          <span>Tentar novamente</span>
        </button>
      )}
    </section>
  );
}
