function CornerWreath({ side }: { side: 'left' | 'right' }) {
  return (
    <svg
      className={`festive-wreath festive-wreath-${side}`}
      viewBox="0 0 180 180"
      fill="none"
      aria-hidden="true"
    >
      {/* Pine needles outer ring */}
      <circle cx="90" cy="90" r="62" stroke="#386641" strokeWidth="26" strokeDasharray="14 6" />
      <circle cx="90" cy="90" r="56" stroke="#6a994e" strokeWidth="18" strokeDasharray="10 8" />
      <circle cx="90" cy="90" r="48" stroke="#284c30" strokeWidth="10" />

      {/* Sage & cream garland ribbon */}
      <circle
        cx="90"
        cy="90"
        r="58"
        stroke="#a7c957"
        strokeWidth="3"
        strokeDasharray="18 22"
        strokeLinecap="round"
      />

      {/* Holly berries */}
      <circle cx="48" cy="52" r="5" fill="#da2c38" />
      <circle cx="56" cy="46" r="4.5" fill="#ea4652" />
      <circle cx="132" cy="52" r="5" fill="#da2c38" />
      <circle cx="124" cy="46" r="4.5" fill="#ea4652" />
      <circle cx="42" cy="116" r="5" fill="#da2c38" />
      <circle cx="138" cy="116" r="5" fill="#da2c38" />
      <circle cx="90" cy="34" r="5.5" fill="#f2e8cf" />
      <circle cx="34" cy="84" r="4.5" fill="#f2e8cf" />
      <circle cx="146" cy="84" r="4.5" fill="#f2e8cf" />

      {/* Festive red bow at bottom */}
      <path d="M90 140 L68 164 L78 168 L90 148 L102 168 L112 164 Z" fill="#b8222d" />
      <ellipse cx="74" cy="142" rx="16" ry="10" transform="rotate(-18 74 142)" fill="#da2c38" />
      <ellipse cx="106" cy="142" rx="16" ry="10" transform="rotate(18 106 142)" fill="#da2c38" />
      <circle cx="90" cy="142" r="7" fill="#a81d27" />
      <circle cx="90" cy="142" r="3" fill="#f2e8cf" />
    </svg>
  );
}

function GingerbreadCookie({ className }: { className: string }) {
  return (
    <svg className={className} viewBox="0 0 110 130" fill="none" aria-hidden="true">
      {/* Cookie body */}
      <circle cx="55" cy="28" r="18" fill="#b86b35" stroke="#8a4b1f" strokeWidth="2.5" />
      <rect x="35" y="44" width="40" height="44" rx="14" fill="#b86b35" stroke="#8a4b1f" strokeWidth="2.5" />
      {/* Arms */}
      <rect x="12" y="48" width="28" height="14" rx="7" transform="rotate(-14 12 48)" fill="#b86b35" stroke="#8a4b1f" strokeWidth="2.5" />
      <rect x="70" y="42" width="28" height="14" rx="7" transform="rotate(14 70 42)" fill="#b86b35" stroke="#8a4b1f" strokeWidth="2.5" />
      {/* Legs */}
      <rect x="35" y="80" width="16" height="34" rx="8" transform="rotate(8 35 80)" fill="#b86b35" stroke="#8a4b1f" strokeWidth="2.5" />
      <rect x="59" y="82" width="16" height="34" rx="8" transform="rotate(-8 59 82)" fill="#b86b35" stroke="#8a4b1f" strokeWidth="2.5" />

      {/* White icing details */}
      <circle cx="49" cy="25" r="2.6" fill="#faf6ee" />
      <circle cx="61" cy="25" r="2.6" fill="#faf6ee" />
      <path d="M48 33 Q55 39 62 33" stroke="#faf6ee" strokeWidth="2.5" strokeLinecap="round" />

      {/* Bow tie */}
      <path d="M46 47 L55 51 L46 55 Z" fill="#d63443" />
      <path d="M64 47 L55 51 L64 55 Z" fill="#d63443" />
      <circle cx="55" cy="51" r="2.5" fill="#f5db9f" />

      {/* Gumdrop buttons */}
      <circle cx="55" cy="63" r="3.6" fill="#2a9d68" />
      <circle cx="55" cy="75" r="3.6" fill="#d63443" />

      {/* Icing cuffs */}
      <path d="M18 52 Q21 57 24 53" stroke="#faf6ee" strokeWidth="2.2" strokeLinecap="round" />
      <path d="M86 52 Q89 57 92 53" stroke="#faf6ee" strokeWidth="2.2" strokeLinecap="round" />
      <path d="M36 104 Q41 108 46 104" stroke="#faf6ee" strokeWidth="2.2" strokeLinecap="round" />
      <path d="M64 104 Q69 108 74 104" stroke="#faf6ee" strokeWidth="2.2" strokeLinecap="round" />
    </svg>
  );
}

const LIGHT_COLORS = ['bulb-gold', 'bulb-red', 'bulb-green', 'bulb-warm'];

export function FestiveDecorations() {
  return (
    <div className="festive-decorations" aria-hidden="true">
      {/* Pisca-pisca no topo */}
      <div className="string-lights">
        <svg className="string-wire" viewBox="0 0 1200 70" preserveAspectRatio="none">
          <path
            d="M0 10 Q150 58 300 18 T600 22 T900 18 T1200 10"
            stroke="rgba(230, 193, 122, 0.35)"
            strokeWidth="2.5"
            fill="none"
          />
        </svg>
        <div className="string-bulbs">
          {Array.from({ length: 16 }, (_, index) => {
            const colorClass = LIGHT_COLORS[index % LIGHT_COLORS.length];
            const drop = Math.sin((index / 15) * Math.PI * 4) * 10 + 14;
            return (
              <span
                key={index}
                className={`light-bulb ${colorClass}`}
                style={{
                  marginTop: `${drop}px`,
                  animationDelay: `${(index % 4) * 0.45}s`,
                }}
              />
            );
          })}
        </div>
      </div>

      {/* Guirlandas nos cantos superiores */}
      <CornerWreath side="left" />
      <CornerWreath side="right" />

      {/* Biscoitos Gingerbread ao redor do container */}
      <GingerbreadCookie className="gingerbread gingerbread-left-mid" />
      <GingerbreadCookie className="gingerbread gingerbread-right-mid" />
      <GingerbreadCookie className="gingerbread gingerbread-left-bottom" />
      <GingerbreadCookie className="gingerbread gingerbread-right-bottom" />
    </div>
  );
}
