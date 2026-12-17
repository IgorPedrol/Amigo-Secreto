import { useMemo } from 'react';

interface Snowflake {
  id: number;
  leftPercent: number;
  sizePx: number;
  durationSec: number;
  delaySec: number;
  opacity: number;
}

export function Snowfall() {
  const flakes = useMemo<Snowflake[]>(() => {
    return Array.from({ length: 28 }, (_, index) => ({
      id: index,
      leftPercent: (index * 37) % 100,
      sizePx: 3 + (index % 5),
      durationSec: 10 + (index % 9) * 1.4,
      delaySec: -((index * 1.3) % 12),
      opacity: 0.25 + (index % 4) * 0.14,
    }));
  }, []);

  return (
    <div className="snowfall" aria-hidden="true">
      {flakes.map((flake) => (
        <span
          key={flake.id}
          className="snowflake"
          style={{
            left: `${flake.leftPercent}%`,
            width: `${flake.sizePx}px`,
            height: `${flake.sizePx}px`,
            opacity: flake.opacity,
            animationDuration: `${flake.durationSec}s`,
            animationDelay: `${flake.delaySec}s`,
          }}
        />
      ))}
    </div>
  );
}
